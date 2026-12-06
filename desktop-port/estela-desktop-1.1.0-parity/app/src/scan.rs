//! Filesystem scanning plus a small, dependency-free tag reader.
//!
//! The original app gets its metadata from `MediaStore`; on the desktop we read
//! the files directly. Supported tags: ID3v2/v1 (mp3), Vorbis comments (flac,
//! ogg), `ilst` atoms (m4a/mp4) and a RIFF header walk (wav). Anything we can't
//! parse falls back to the file name, matching `MediaScanner`'s behaviour.

use std::fs;
use std::io::{Read, Seek, SeekFrom};
use std::path::{Path, PathBuf};

use crate::model::Track;

const AUDIO_EXTS: &[&str] = &[
    "mp3", "flac", "wav", "wave", "ogg", "oga", "opus", "m4a", "mp4", "aac", "wma", "aiff", "aif",
    "m4b", "alac",
];

pub fn is_audio(path: &Path) -> bool {
    path.extension()
        .and_then(|e| e.to_str())
        .map(|e| AUDIO_EXTS.contains(&e.to_ascii_lowercase().as_str()))
        .unwrap_or(false)
}

pub fn default_root() -> Option<PathBuf> {
    let home = std::env::var("USERPROFILE").ok()?;
    for name in ["Music", "Música"] {
        let p = Path::new(&home).join(name);
        if p.is_dir() {
            return Some(p);
        }
    }
    Some(Path::new(&home).to_path_buf())
}

fn fnv1a(s: &str) -> u64 {
    let mut h: u64 = 0xcbf2_9ce4_8422_2325;
    for b in s.as_bytes() {
        h ^= *b as u64;
        h = h.wrapping_mul(0x1000_0000_01b3);
    }
    h
}

fn clean(s: &str) -> String {
    let s = s.trim().trim_end_matches('\0').trim();
    if s.is_empty() {
        "Desconocido".into()
    } else {
        s.to_string()
    }
}

/// Walk `root`, returning tracks for every audio file not in a disabled folder.
pub fn scan(root: &Path, disabled: &[String]) -> Vec<Track> {
    let mut out = Vec::new();
    walk(root, root, disabled, &mut out, 0);
    out.sort_by(|a, b| a.title.to_lowercase().cmp(&b.title.to_lowercase()));
    out
}

fn walk(root: &Path, dir: &Path, disabled: &[String], out: &mut Vec<Track>, depth: u32) {
    if depth > 12 {
        return;
    }
    let entries = match fs::read_dir(dir) {
        Ok(e) => e,
        Err(_) => return,
    };
    for entry in entries.flatten() {
        let path = entry.path();
        if path.is_dir() {
            let name = path
                .file_name()
                .and_then(|n| n.to_str())
                .unwrap_or("")
                .to_string();
            if name.starts_with('.') || disabled.iter().any(|d| d == &name) {
                continue;
            }
            walk(root, &path, disabled, out, depth + 1);
        } else if is_audio(&path) {
            if let Some(t) = read_track(root, &path) {
                out.push(t);
            }
        }
    }
}

fn read_track(root: &Path, path: &Path) -> Option<Track> {
    let meta = fs::metadata(path).ok()?;
    let size = meta.len();
    let id = format!("{:016x}", fnv1a(&path.to_string_lossy()));
    let ext = path
        .extension()
        .and_then(|e| e.to_str())
        .unwrap_or("audio")
        .to_ascii_uppercase();
    let stem = path
        .file_stem()
        .and_then(|s| s.to_str())
        .unwrap_or("Sin título")
        .to_string();
    let folder = path
        .parent()
        .and_then(|p| p.file_name())
        .and_then(|n| n.to_str())
        .unwrap_or("Música")
        .to_string();
    let folder = if path.parent() == Some(root) { "Música".into() } else { folder };

    let mut title = stem.clone();
    let mut artist = "Álbum desconocido".to_string();
    let mut album = folder.clone();
    let mut year = 0i32;
    let mut duration_ms = 0u64;

    let tags = read_tags(path).unwrap_or_default();
    if let Some(t) = tags.title {
        title = t;
    }
    if let Some(a) = tags.artist {
        artist = a;
    }
    if let Some(a) = tags.album {
        album = a;
    }
    if let Some(y) = tags.year {
        year = y;
    }
    if let Some(d) = tags.duration_ms {
        duration_ms = d;
    }

    let album_id = format!("al_{:016x}", fnv1a(&format!("{artist}|{album}")));
    let date_added = meta
        .modified()
        .ok()
        .and_then(|m| m.duration_since(std::time::UNIX_EPOCH).ok())
        .map(|d| d.as_millis() as u64)
        .unwrap_or(0);

    Some(Track {
        id,
        title: clean(&title),
        artist: clean(&artist),
        album: clean(&album),
        album_id,
        folder: clean(&folder),
        path: path.to_string_lossy().to_string(),
        size,
        duration_ms,
        year,
        date_added,
        ext,
    })
}

#[derive(Default)]
struct Tags {
    title: Option<String>,
    artist: Option<String>,
    album: Option<String>,
    year: Option<i32>,
    duration_ms: Option<u64>,
}

fn read_tags(path: &Path) -> Option<Tags> {
    let ext = path
        .extension()
        .and_then(|e| e.to_str())
        .unwrap_or("")
        .to_ascii_lowercase();
    match ext.as_str() {
        "mp3" => read_mp3(path),
        "flac" => read_flac(path),
        "ogg" | "oga" | "opus" => read_ogg(path),
        "m4a" | "mp4" | "m4b" | "aac" | "alac" => read_mp4(path),
        "wav" | "wave" | "aiff" | "aif" => read_wav(path),
        _ => None,
    }
}

fn read_head(path: &Path, n: usize) -> Option<Vec<u8>> {
    let mut f = fs::File::open(path).ok()?;
    let mut buf = vec![0u8; n];
    let read = f.read(&mut buf).ok()?;
    buf.truncate(read);
    Some(buf)
}

// ---------------------------------------------------------------- mp3 / ID3

fn read_mp3(path: &Path) -> Option<Tags> {
    let mut tags = Tags::default();
    let data = read_head(path, 512 * 1024)?;
    let mut audio_start = 0usize;

    if data.len() > 10 && &data[0..3] == b"ID3" {
        let ver = data[3];
        let size = synchsafe(&data[6..10]) as usize;
        audio_start = 10 + size;
        let body_end = (10 + size).min(data.len());
        parse_id3v2(&data[10..body_end], ver, &mut tags);
    }

    // ID3v1 trailer.
    if let Ok(mut f) = fs::File::open(path) {
        if let Ok(len) = f.metadata().map(|m| m.len()) {
            if len > 128 {
                let _ = f.seek(SeekFrom::End(-128));
                let mut tail = [0u8; 128];
                if f.read_exact(&mut tail).is_ok() && &tail[0..3] == b"TAG" {
                    if tags.title.is_none() {
                        let t = latin1(&tail[3..33]);
                        if !t.is_empty() {
                            tags.title = Some(t);
                        }
                    }
                    if tags.artist.is_none() {
                        let a = latin1(&tail[33..63]);
                        if !a.is_empty() {
                            tags.artist = Some(a);
                        }
                    }
                    if tags.album.is_none() {
                        let a = latin1(&tail[63..93]);
                        if !a.is_empty() {
                            tags.album = Some(a);
                        }
                    }
                    if tags.year.is_none() {
                        let y = latin1(&tail[93..97]);
                        if let Ok(y) = y.trim().parse::<i32>() {
                            tags.year = Some(y);
                        }
                    }
                }
            }
        }
    }

    if let Some(size) = std::fs::metadata(path).ok().map(|m| m.len()) {
        let audio_bytes = size.saturating_sub(audio_start as u64);
        if let Some(bitrate) = mp3_bitrate(&data, audio_start) {
            tags.duration_ms = Some(audio_bytes * 8 / bitrate.max(1) as u64);
        }
    }
    Some(tags)
}

fn parse_id3v2(data: &[u8], ver: u8, tags: &mut Tags) {
    let mut i = 0usize;
    while i + 10 <= data.len() {
        let id = &data[i..i + 4];
        if id[0] == 0 {
            break;
        }
        let size = if ver >= 4 {
            synchsafe(&data[i + 4..i + 8]) as usize
        } else {
            u32::from_be_bytes([data[i + 4], data[i + 5], data[i + 6], data[i + 7]]) as usize
        };
        let start = i + 10;
        let end = (start + size).min(data.len());
        if start >= data.len() {
            break;
        }
        let frame = &data[start..end];
        let text = id3_text(frame);
        match id {
            b"TIT2" => tags.title = tags.title.take().or(text),
            b"TPE1" => tags.artist = tags.artist.take().or(text),
            b"TALB" => tags.album = tags.album.take().or(text),
            b"TYER" | b"TDRC" => {
                if let Some(t) = text {
                    let digits: String = t.chars().take(4).filter(|c| c.is_ascii_digit()).collect();
                    if let Ok(y) = digits.parse::<i32>() {
                        tags.year = Some(y);
                    }
                }
            }
            _ => {}
        }
        if size == 0 {
            break;
        }
        i = end;
    }
}

fn id3_text(frame: &[u8]) -> Option<String> {
    if frame.is_empty() {
        return None;
    }
    let enc = frame[0];
    let body = &frame[1..];
    let s = match enc {
        0 => latin1(body),
        1 => utf16(body, true),
        2 => utf16(body, false),
        _ => String::from_utf8_lossy(body).to_string(),
    };
    let s = s.trim_matches('\0').trim().to_string();
    if s.is_empty() {
        None
    } else {
        Some(s)
    }
}

fn synchsafe(b: &[u8]) -> u32 {
    ((b[0] as u32 & 0x7f) << 21)
        | ((b[1] as u32 & 0x7f) << 14)
        | ((b[2] as u32 & 0x7f) << 7)
        | (b[3] as u32 & 0x7f)
}

fn latin1(b: &[u8]) -> String {
    let end = b.iter().position(|&c| c == 0).unwrap_or(b.len());
    b[..end].iter().map(|&c| c as char).collect::<String>().trim().to_string()
}

fn utf16(b: &[u8], bom: bool) -> String {
    let mut bytes = b;
    let mut le = true;
    if bom && bytes.len() >= 2 {
        if bytes[0] == 0xFF && bytes[1] == 0xFE {
            le = true;
            bytes = &bytes[2..];
        } else if bytes[0] == 0xFE && bytes[1] == 0xFF {
            le = false;
            bytes = &bytes[2..];
        }
    } else if !bom {
        le = false;
    }
    let units: Vec<u16> = bytes
        .chunks_exact(2)
        .map(|c| {
            if le {
                u16::from_le_bytes([c[0], c[1]])
            } else {
                u16::from_be_bytes([c[0], c[1]])
            }
        })
        .take_while(|&u| u != 0)
        .collect();
    String::from_utf16_lossy(&units).trim().to_string()
}

fn mp3_bitrate(data: &[u8], start: usize) -> Option<u32> {
    const RATES: [u32; 16] = [
        0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0,
    ];
    let mut i = start;
    while i + 4 < data.len() {
        if data[i] == 0xFF && (data[i + 1] & 0xE0) == 0xE0 {
            let idx = ((data[i + 2] >> 4) & 0x0F) as usize;
            let br = RATES[idx] * 1000;
            if br > 0 {
                return Some(br);
            }
        }
        i += 1;
    }
    None
}

// --------------------------------------------------------------------- flac

fn read_flac(path: &Path) -> Option<Tags> {
    let mut tags = Tags::default();
    let mut f = fs::File::open(path).ok()?;
    let mut magic = [0u8; 4];
    f.read_exact(&mut magic).ok()?;
    if &magic != b"fLaC" {
        return None;
    }
    loop {
        let mut hdr = [0u8; 4];
        if f.read_exact(&mut hdr).is_err() {
            break;
        }
        let last = hdr[0] & 0x80 != 0;
        let kind = hdr[0] & 0x7f;
        let len = ((hdr[1] as usize) << 16) | ((hdr[2] as usize) << 8) | hdr[3] as usize;
        let mut body = vec![0u8; len];
        if f.read_exact(&mut body).is_err() {
            break;
        }
        match kind {
            0 => {
                // STREAMINFO
                if body.len() >= 18 {
                    let sample_rate = ((body[10] as u64) << 12)
                        | ((body[11] as u64) << 4)
                        | ((body[12] as u64) >> 4);
                    let total = (((body[13] as u64) & 0x0F) << 32)
                        | ((body[14] as u64) << 24)
                        | ((body[15] as u64) << 16)
                        | ((body[16] as u64) << 8)
                        | body[17] as u64;
                    if sample_rate > 0 {
                        tags.duration_ms = Some(total * 1000 / sample_rate);
                    }
                }
            }
            4 => parse_vorbis(&body, &mut tags),
            _ => {}
        }
        if last {
            break;
        }
    }
    Some(tags)
}

fn parse_vorbis(body: &[u8], tags: &mut Tags) {
    if body.len() < 8 {
        return;
    }
    let vlen = u32::from_le_bytes([body[0], body[1], body[2], body[3]]) as usize;
    let mut i = 4 + vlen;
    if i + 4 > body.len() {
        return;
    }
    let count = u32::from_le_bytes([body[i], body[i + 1], body[i + 2], body[i + 3]]) as usize;
    i += 4;
    for _ in 0..count {
        if i + 4 > body.len() {
            break;
        }
        let len = u32::from_le_bytes([body[i], body[i + 1], body[i + 2], body[i + 3]]) as usize;
        i += 4;
        if i + len > body.len() {
            break;
        }
        let s = String::from_utf8_lossy(&body[i..i + len]).to_string();
        i += len;
        if let Some((k, v)) = s.split_once('=') {
            apply_vorbis_tag(k, v, tags);
        }
    }
}

fn apply_vorbis_tag(k: &str, v: &str, tags: &mut Tags) {
    let v = v.trim();
    if v.is_empty() {
        return;
    }
    match k.to_ascii_uppercase().as_str() {
        "TITLE" => tags.title = Some(v.to_string()),
        "ARTIST" => tags.artist = Some(v.to_string()),
        "ALBUM" => tags.album = Some(v.to_string()),
        "DATE" => {
            let y: String = v.chars().take(4).filter(|c| c.is_ascii_digit()).collect();
            if let Ok(y) = y.parse() {
                tags.year = Some(y);
            }
        }
        _ => {}
    }
}

// ---------------------------------------------------------------------- ogg

fn read_ogg(path: &Path) -> Option<Tags> {
    let mut tags = Tags::default();
    let data = read_head(path, 256 * 1024)?;
    // Vorbis comment packets start with "vorbis" (3) then a vendor string.
    if let Some(pos) = find(&data, b"\x03vorbis") {
        let body = &data[pos + 7..];
        parse_vorbis(body, &mut tags);
    }
    Some(tags)
}

fn find(hay: &[u8], needle: &[u8]) -> Option<usize> {
    hay.windows(needle.len()).position(|w| w == needle)
}

// ------------------------------------------------------------ embedded cover

/// Best-effort extraction of embedded cover art. Handles ID3v2 `APIC`, FLAC
/// `PICTURE` blocks and the MP4 `covr` atom; everything else falls through to a
/// signature scan over the first two megabytes so a JPEG/PNG payload is still
/// picked up when its container is unusual.
pub fn embedded_cover(path: &Path) -> Option<Vec<u8>> {
    let ext = path
        .extension()
        .and_then(|e| e.to_str())
        .unwrap_or("")
        .to_ascii_lowercase();
    match ext.as_str() {
        "mp3" => id3_cover(path),
        "flac" => flac_cover(path),
        "m4a" | "mp4" | "m4b" | "alac" | "aac" => mp4_cover(path),
        _ => scan_signature(path),
    }
}

fn id3_cover(path: &Path) -> Option<Vec<u8>> {
    let f = fs::File::open(path).ok()?;
    let mut buf = Vec::new();
    f.take(3 * 1024 * 1024).read_to_end(&mut buf).ok()?;
    if buf.len() < 10 || &buf[0..3] != b"ID3" {
        return scan_signature(path);
    }
    let ver = buf[3];
    let size = synchsafe(&buf[6..10]) as usize;
    let body = &buf[10..(10 + size).min(buf.len())];
    let mut i = 0usize;
    while i + 10 <= body.len() {
        let id = &body[i..i + 4];
        if id[0] == 0 {
            break;
        }
        let fsize = if ver >= 4 {
            synchsafe(&body[i + 4..i + 8]) as usize
        } else {
            u32::from_be_bytes([body[i + 4], body[i + 5], body[i + 6], body[i + 7]]) as usize
        };
        let start = i + 10;
        let end = (start + fsize).min(body.len());
        if id == b"APIC" && start < end {
            let frame = &body[start..end];
            if let Some(pic) = apic_payload(frame) {
                return Some(pic);
            }
        }
        if fsize == 0 {
            break;
        }
        i = end;
    }
    scan_signature(path)
}

fn apic_payload(frame: &[u8]) -> Option<Vec<u8>> {
    if frame.len() < 4 {
        return None;
    }
    let enc = frame[0];
    let mut p = 1usize;
    // mime, terminated by 0
    while p < frame.len() && frame[p] != 0 {
        p += 1;
    }
    p += 1;
    // picture type
    p += 1;
    // description, terminated by 0 (1 byte for latin1, 2 for utf16)
    if enc == 1 || enc == 2 {
        while p + 1 < frame.len() && !(frame[p] == 0 && frame[p + 1] == 0) {
            p += 2;
        }
        p += 2;
    } else {
        while p < frame.len() && frame[p] != 0 {
            p += 1;
        }
        p += 1;
    }
    if p >= frame.len() {
        return None;
    }
    Some(frame[p..].to_vec())
}

fn flac_cover(path: &Path) -> Option<Vec<u8>> {
    let mut f = fs::File::open(path).ok()?;
    let mut magic = [0u8; 4];
    f.read_exact(&mut magic).ok()?;
    if &magic != b"fLaC" {
        return scan_signature(path);
    }
    loop {
        let mut hdr = [0u8; 4];
        if f.read_exact(&mut hdr).is_err() {
            break;
        }
        let last = hdr[0] & 0x80 != 0;
        let kind = hdr[0] & 0x7f;
        let len = ((hdr[1] as usize) << 16) | ((hdr[2] as usize) << 8) | hdr[3] as usize;
        let mut body = vec![0u8; len];
        if f.read_exact(&mut body).is_err() {
            break;
        }
        if kind == 6 {
            // PICTURE: u32 type, u32 mime len, mime, u32 desc len, desc,
            // u32 w/h/depth/colors, u32 data len, data
            let mut i = 4usize;
            if i + 4 > body.len() {
                return None;
            }
            let mlen = u32::from_be_bytes([body[i], body[i + 1], body[i + 2], body[i + 3]]) as usize;
            i += 4 + mlen;
            if i + 4 > body.len() {
                return None;
            }
            let dlen = u32::from_be_bytes([body[i], body[i + 1], body[i + 2], body[i + 3]]) as usize;
            i += 4 + dlen + 16;
            if i + 4 > body.len() {
                return None;
            }
            let ilen = u32::from_be_bytes([body[i], body[i + 1], body[i + 2], body[i + 3]]) as usize;
            i += 4;
            if i + ilen <= body.len() {
                return Some(body[i..i + ilen].to_vec());
            }
        }
        if last {
            break;
        }
    }
    scan_signature(path)
}

fn mp4_cover(path: &Path) -> Option<Vec<u8>> {
    let data = read_head(path, 4 * 1024 * 1024)?;
    let pos = find(&data, b"covr")?;
    let i = pos + 4;
    if i + 8 > data.len() {
        return scan_signature(path);
    }
    let size = u32::from_be_bytes([data[i], data[i + 1], data[i + 2], data[i + 3]]) as usize;
    // skip "data" + 4 bytes of type/flags
    let start = i + 12.min(size);
    if start < data.len() {
        let end = (i + size).min(data.len()).max(start);
        return Some(data[start..end].to_vec());
    }
    scan_signature(path)
}

fn scan_signature(path: &Path) -> Option<Vec<u8>> {
    let data = read_head(path, 2 * 1024 * 1024)?;
    if let Some(p) = find(&data, &[0xFF, 0xD8, 0xFF]) {
        return Some(data[p..].to_vec());
    }
    if let Some(p) = find(&data, &[0x89, b'P', b'N', b'G']) {
        return Some(data[p..].to_vec());
    }
    if let Some(p) = find(&data, &[b'B', b'M']) {
        if p + 6 < data.len() {
            let size = u32::from_le_bytes([data[p + 2], data[p + 3], data[p + 4], data[p + 5]]) as usize;
            if size > 32 && p + size <= data.len() {
                return Some(data[p..p + size].to_vec());
            }
        }
    }
    None
}

// ----------------------------------------------------------------- mp4 / m4a

fn read_mp4(path: &Path) -> Option<Tags> {
    let mut tags = Tags::default();
    let data = read_head(path, 2 * 1024 * 1024)?;
    parse_atoms(&data, &mut tags);
    Some(tags)
}

fn parse_atoms(data: &[u8], tags: &mut Tags) {
    let mut i = 0usize;
    while i + 8 <= data.len() {
        let size = u32::from_be_bytes([data[i], data[i + 1], data[i + 2], data[i + 3]]) as usize;
        let name = &data[i + 4..i + 8];
        let (body_start, body_end) = (i + 8, if size == 0 { data.len() } else { (i + size).min(data.len()) });
        if body_start > body_end || body_end > data.len() {
            break;
        }
        let body = &data[body_start..body_end];
        match name {
            b"moov" | b"udta" | b"ilst" | b"trak" | b"mdia" => parse_atoms(body, tags),
            b"mvhd" => {
                if body.len() >= 20 {
                    let timescale = u32::from_be_bytes([body[12], body[13], body[14], body[15]]);
                    let duration = u32::from_be_bytes([body[16], body[17], body[18], body[19]]);
                    if timescale > 0 {
                        tags.duration_ms = Some(duration as u64 * 1000 / timescale as u64);
                    }
                }
            }
            b"\xA9nam" => tags.title = mp4_text(body),
            b"\xA9ART" => tags.artist = mp4_text(body),
            b"\xA9alb" => tags.album = mp4_text(body),
            b"\xA9day" => {
                if let Some(v) = mp4_text(body) {
                    let y: String = v.chars().take(4).filter(|c| c.is_ascii_digit()).collect();
                    if let Ok(y) = y.parse() {
                        tags.year = Some(y);
                    }
                }
            }
            _ => {}
        }
        if size < 8 {
            break;
        }
        i += size;
    }
}

fn mp4_text(body: &[u8]) -> Option<String> {
    // body contains a "data" atom; its payload starts 8 bytes in (size+type+flags).
    let pos = find(body, b"data")?;
    let start = pos + 8;
    if start >= body.len() {
        return None;
    }
    let s = String::from_utf8_lossy(&body[start..]).trim().to_string();
    if s.is_empty() {
        None
    } else {
        Some(s)
    }
}

// ---------------------------------------------------------------------- wav

fn read_wav(path: &Path) -> Option<Tags> {
    let mut tags = Tags::default();
    let data = read_head(path, 4096)?;
    if data.len() < 12 || &data[0..4] != b"RIFF" {
        return None;
    }
    let mut i = 12usize;
    let mut byte_rate = 0u32;
    while i + 8 <= data.len() {
        let id = &data[i..i + 4];
        let size = u32::from_le_bytes([data[i + 4], data[i + 5], data[i + 6], data[i + 7]]) as usize;
        if id == b"fmt " && i + 8 + 16 <= data.len() {
            byte_rate = u32::from_le_bytes([
                data[i + 16],
                data[i + 17],
                data[i + 18],
                data[i + 19],
            ]);
        }
        if id == b"data" && byte_rate > 0 {
            tags.duration_ms = Some(size as u64 * 1000 / byte_rate as u64);
        }
        i += 8 + size + (size & 1);
    }
    Some(tags)
}
