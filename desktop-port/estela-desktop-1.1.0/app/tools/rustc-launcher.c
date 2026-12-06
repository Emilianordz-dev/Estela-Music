/*
 * rustc-launcher — a thin rustc wrapper for the Windows GNU target.
 *
 * Why this exists: crates that use `raw-dylib` imports (windows-sys and its
 * friends) make rustc call `dlltool.exe`, and dlltool in turn runs the
 * assembler `as.exe`. rustup ships dlltool inside the toolchain's
 * `self-contained` folder but not `as`, and it does not put that folder on
 * PATH. Cargo's `[env]` cannot override PATH for the rustc process, and a .cmd
 * wrapper hits cmd.exe's 8191-character command line limit on large crates. So
 * this launcher puts a full MinGW-w64 `bin` directory (which has dlltool, as,
 * ld and gcc together) on PATH and then runs the real rustc.
 *
 * Argument handling matters. Re-quoting the parsed argv through the C runtime
 * mangles arguments such as `--check-cfg "cfg(feature, values(...))"`, so this
 * launcher never re-quotes: it reads the exact command line Cargo produced,
 * drops the launcher and rustc tokens, and replays the untouched remainder with
 * the real rustc as the program. rustc therefore sees byte-identical arguments.
 *
 * Compiled once with MinGW-w64 gcc and committed as an .exe; the normal
 * `cargo build` only runs it.
 *
 * Usage (as Cargo's rustc-wrapper):  rustc-launcher <rustc.exe> [rustc args...]
 */
#include <windows.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <wchar.h>

#define BUF 4096

static const wchar_t *skip_space(const wchar_t *p)
{
    while (*p == L' ' || *p == L'\t') {
        p++;
    }
    return p;
}

/* Advance past one command-line token, honouring double quotes and the
   backslash-escaped quotes Windows uses. Returns the position after it. */
static const wchar_t *skip_token(const wchar_t *p)
{
    if (*p == L'"') {
        p++;
        while (*p != L'\0') {
            if (*p == L'\\') {
                p++;
                if (*p != L'\0') {
                    p++;
                }
                continue;
            }
            if (*p == L'"') {
                return p + 1;
            }
            p++;
        }
        return p;
    }
    while (*p != L'\0' && *p != L' ' && *p != L'\t') {
        p++;
    }
    return p;
}

static int has_file(const wchar_t *dir, const wchar_t *name)
{
    if (dir == NULL || dir[0] == L'\0') {
        return 0;
    }
    wchar_t path[BUF];
    _snwprintf(path, BUF, L"%ls\\%ls", dir, name);
    DWORD attrs = GetFileAttributesW(path);
    return attrs != INVALID_FILE_ATTRIBUTES && !(attrs & FILE_ATTRIBUTE_DIRECTORY);
}

/* Pick a MinGW bin directory that contains both dlltool and as. The env var
   lets the machine override the guess; the literals cover the two toolchains
   installed on this machine. Returns 1 and fills `out` when one is found. */
static int pick_tool_dir(wchar_t *out)
{
    const wchar_t *candidates[3];
    wchar_t local[BUF];
    DWORD n = GetEnvironmentVariableW(L"ESTELA_MINGW_BIN", local, BUF);
    candidates[0] = (n > 0 && n < BUF) ? local : NULL;
    candidates[1] = L"C:\\Users\\aidhy\\mingw64\\mingw64\\bin";
    candidates[2] = L"C:\\msys64\\mingw64\\bin";

    for (int i = 0; i < 3; i++) {
        if (has_file(candidates[i], L"dlltool.exe") && has_file(candidates[i], L"as.exe")) {
            wcsncpy(out, candidates[i], BUF - 1);
            out[BUF - 1] = L'\0';
            return 1;
        }
    }
    return 0;
}

int wmain(int argc, wchar_t **argv)
{
    if (argc < 2) {
        fwprintf(stderr, L"rustc-launcher: expected the real rustc path as the first argument\n");
        return 2;
    }

    /* Fallback: the toolchain's own self-contained folder (has dlltool). */
    wchar_t toolchain[BUF];
    wcsncpy(toolchain, argv[1], BUF - 1);
    toolchain[BUF - 1] = L'\0';
    wchar_t *last = wcsrchr(toolchain, L'\\');
    if (last != NULL) {
        *last = L'\0'; /* drop "rustc.exe", leaving <toolchain>\bin */
    }
    wchar_t selfc[BUF];
    _snwprintf(selfc, BUF, L"%ls\\..\\lib\\rustlib\\x86_64-pc-windows-gnu\\bin\\self-contained", toolchain);

    wchar_t tools[BUF];
    const wchar_t *extra = selfc;
    if (pick_tool_dir(tools)) {
        extra = tools;
    }

    DWORD needed = GetEnvironmentVariableW(L"PATH", NULL, 0);
    wchar_t *old_path = (wchar_t *)malloc((needed + 1) * sizeof(wchar_t));
    if (old_path == NULL) {
        return 3;
    }
    if (needed > 0) {
        GetEnvironmentVariableW(L"PATH", old_path, needed);
    } else {
        old_path[0] = L'\0';
    }

    size_t total = wcslen(extra) + 1 + wcslen(old_path) + 1;
    wchar_t *new_path = (wchar_t *)malloc(total * sizeof(wchar_t));
    if (new_path == NULL) {
        free(old_path);
        return 3;
    }
    _snwprintf(new_path, total, L"%ls;%ls", extra, old_path);
    SetEnvironmentVariableW(L"PATH", new_path);
    free(new_path);
    free(old_path);

    /* Replay Cargo's own command line. Token 0 is this launcher, token 1 is the
       real rustc; everything after token 1 is forwarded verbatim. */
    const wchar_t *rest = GetCommandLineW();
    rest = skip_space(rest);
    rest = skip_token(rest);   /* past the launcher path */
    rest = skip_space(rest);
    rest = skip_token(rest);   /* past the rustc path */
    if (*rest == L' ') {
        rest++;
    }

    size_t cmd_len = wcslen(argv[1]) + wcslen(rest) + 8;
    wchar_t *cmd = (wchar_t *)malloc(cmd_len * sizeof(wchar_t));
    if (cmd == NULL) {
        return 3;
    }
    _snwprintf(cmd, cmd_len, L"\"%ls\" %ls", argv[1], rest);

    STARTUPINFOW si;
    PROCESS_INFORMATION pi;
    ZeroMemory(&si, sizeof(si));
    si.cb = sizeof(si);
    ZeroMemory(&pi, sizeof(pi));

    BOOL ok = CreateProcessW(argv[1], cmd, NULL, NULL, TRUE, 0, NULL, NULL, &si, &pi);
    free(cmd);
    if (!ok) {
        fwprintf(stderr, L"rustc-launcher: could not run %ls (error %lu)\n", argv[1], GetLastError());
        return 127;
    }

    WaitForSingleObject(pi.hProcess, INFINITE);
    DWORD code = 127;
    GetExitCodeProcess(pi.hProcess, &code);
    CloseHandle(pi.hProcess);
    CloseHandle(pi.hThread);
    return (int)code;
}