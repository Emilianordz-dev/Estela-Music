//! LRC / SRT lyric parsing and sidecar matching.
//!
//! Ports `com.estela.music.data.LyricsParser` and
//! `com.estela.music.data.LyricsMatcher`. Every formula and threshold below was
//! read out of the DEX bytecode (see `MECHANICS.md` for the offsets), so nothing
//! here is guessed: the noise-token list, the normalising regexes, the four
//! similarity metrics, the `Notas.total` weights and the `esCandidato` rule are
//! all the original values.

use std::collections::HashSet;

use crate::model::{java_hash, Track};

#[derive(Clone, Debug, Default)]
pub struct Letra {
    pub lineas: Vec<String>,
    pub tiempos: Vec<f64>,
    /// `[ti:...]`, `[ar:...]`, `[al:...]` metadata used by the matcher.
    pub titulo: Option<String>,
    pub artista: Option<String>,
    pub album: Option<String>,
    /// `[length:mm:ss]`, in milliseconds.
    pub duracion_ms: Option<u64>,
}

impl Letra {
    pub fn vacia(&self) -> bool {
        self.lineas.is_empty()
    }
    pub fn sincronizada(&self) -> bool {
        self.tiempos.iter().any(|t| *t >= 0.0)
    }
    /// Index of the line highlighted at `t` seconds, or -1 before the first tag.
    pub fn indice_en(&self, t: f64) -> i32 {
        if self.tiempos.is_empty() {
            return -1;
        }
        let mut idx = -1i32;
        for (i, &tt) in self.tiempos.iter().enumerate() {
            if tt >= 0.0 && tt <= t + 0.0001 {
                idx = i as i32;
            } else if tt > t + 0.0001 {
                break;
            }
        }
        idx
    }
    pub fn segundos_de(&self, i: usize) -> Option<f64> {
        self.tiempos.get(i).copied().filter(|t| *t >= 0.0)
    }
}

fn a_segundos(mm: &str, ss: &str, frac: Option<&str>) -> f64 {
    let m: f64 = mm.parse().unwrap_or(0.0);
    let s: f64 = ss.parse().unwrap_or(0.0);
    let fr = match frac {
        None => 0.0,
        Some(f) => {
            let v: f64 = f.parse().unwrap_or(0.0);
            match f.len() {
                1 => v / 10.0,
                2 => v / 100.0,
                _ => v / 1000.0,
            }
        }
    };
    m * 60.0 + s + fr
}

/// `LyricsParser.aSegundos` — `[mm:ss]`, `[mm:ss.xx]` and `[mm:ss:xx]`.
fn parse_tag_time(inner: &str) -> Option<f64> {
    let inner = inner.trim();
    let mut parts = inner.split(':');
    let mm = parts.next()?;
    let ss = parts.next()?;
    if mm.is_empty() || !mm.chars().all(|c| c.is_ascii_digit()) {
        return None;
    }
    let (ss, frac) = match parts.next() {
        Some(f) => (ss, Some(f)),
        None => match ss.split_once(['.', ',']) {
            Some((a, b)) => (a, Some(b)),
            None => (ss, None),
        },
    };
    if ss.is_empty() || !ss.chars().all(|c| c.is_ascii_digit()) {
        return None;
    }
    Some(a_segundos(mm, ss, frac))
}

/// Tags `LyricsParser` treats as metadata (TAG_META).
fn meta_value(line: &str) -> Option<(&'static str, &str)> {
    let l = line.trim();
    if !l.starts_with('[') {
        return None;
    }
    let inner = &l[1..];
    let close = inner.find(']')?;
    let (key, val) = inner[..close].split_once(':')?;
    let val = val.trim();
    let key = match key.trim().to_ascii_lowercase().as_str() {
        "ti" => "ti",
        "ar" => "ar",
        "al" => "al",
        "length" => "length",
        "offset" => "offset",
        _ => return None,
    };
    Some((key, val))
}

/// `LyricsParser.TAG_META` at the start of a line: `[key:value]`, key starting
/// with a letter. Used to drop metadata lines from the plain-text fallback.
fn is_meta_line(line: &str) -> bool {
    let t = line.trim_start();
    if !t.starts_with('[') {
        return false;
    }
    let inner = &t[1..];
    let Some(close) = inner.find(']') else {
        return false;
    };
    let inside = &inner[..close];
    let Some((k, _)) = inside.split_once(':') else {
        return false;
    };
    let k = k.trim();
    k.chars()
        .next()
        .map(|c| c.is_ascii_alphabetic())
        .unwrap_or(false)
}

/// `LyricsParser.TAG_PALABRA` (`<mm:ss.xx>`) — LRC A2 per-word timing tags are
/// stripped from the visible lyric text.
fn strip_word_tags(s: &str) -> String {
    let chars: Vec<char> = s.chars().collect();
    let mut out = String::with_capacity(s.len());
    let mut i = 0usize;
    while i < chars.len() {
        if chars[i] == '<' {
            if let Some(rel) = chars[i + 1..].iter().position(|c| *c == '>') {
                let inner: String = chars[i + 1..i + 1 + rel].iter().collect();
                let inner = inner.trim();
                let looks_like_time = inner.contains(':')
                    && inner
                        .chars()
                        .next()
                        .map(|c| c.is_ascii_digit())
                        .unwrap_or(false);
                if looks_like_time {
                    i += 1 + rel + 1;
                    continue;
                }
            }
        }
        out.push(chars[i]);
        i += 1;
    }
    out.trim().to_string()
}

/// Plain-text fallback: non-empty lines that are not comments or metadata.
fn plain_lines(text: &str) -> Vec<String> {
    text.lines()
        .map(|l| l.trim().trim_end_matches('\r').to_string())
        .filter(|l| !l.is_empty() && !l.starts_with('#') && !l.starts_with("//") && !is_meta_line(l))
        .collect()
}

fn time_tags(line: &str) -> (Vec<f64>, String) {
    let mut times = Vec::new();
    let bytes = line.as_bytes();
    let mut i = 0usize;
    let mut text_start = 0usize;
    while i < bytes.len() {
        if bytes[i] == b'[' {
            if let Some(close) = line[i..].find(']') {
                let inner = &line[i + 1..i + close];
                if let Some(t) = parse_tag_time(inner) {
                    times.push(t);
                    text_start = i + close + 1;
                    i += close + 1;
                    continue;
                }
            }
        }
        if !line[i..].starts_with('[') {
            break;
        }
        i += 1;
    }
    let text = line[text_start.min(line.len())..].trim().to_string();
    (times, text)
}

/// `LyricsParser.leerTexto`: try timed LRC, then SRT/STR, then plain text.
/// A BOM is removed first, exactly as the original does.
pub fn parse(text: &str) -> Letra {
    let text = text.strip_prefix('\u{FEFF}').unwrap_or(text);

    let lrc = parse_lrc(text);
    if !lrc.lineas.is_empty() {
        return lrc;
    }
    let srt = parse_srt(text);
    if !srt.lineas.is_empty() {
        return Letra {
            titulo: lrc.titulo,
            artista: lrc.artista,
            album: lrc.album,
            duracion_ms: lrc.duracion_ms,
            ..srt
        };
    }
    // Plain text keeps every non-comment, non-metadata line; the metadata that
    // `parse_lrc` read out of `[ti:]/[ar:]/[al:]/[length:]` is preserved.
    Letra {
        lineas: plain_lines(text),
        tiempos: Vec::new(),
        titulo: lrc.titulo,
        artista: lrc.artista,
        album: lrc.album,
        duracion_ms: lrc.duracion_ms,
    }
}

/// `LyricsParser.parsearLrc`: only *timed* lines become lyric rows. Untimed
/// lines are dropped (the plain-text fallback in `parse` covers whole files
/// without any timestamp), `[offset:]` shifts every mark and is clamped at 0.
fn parse_lrc(text: &str) -> Letra {
    let mut out = Letra::default();
    let mut pairs: Vec<(f64, String)> = Vec::new();
    let mut offset_ms = 0.0f64;
    for raw in text.lines() {
        let line = raw.trim_end_matches('\r');
        let t = line.trim();
        if t.is_empty() || t.starts_with('#') || t.starts_with("//") {
            continue;
        }
        if let Some((key, val)) = meta_value(t) {
            match key {
                "ti" => out.titulo = Some(val.to_string()),
                "ar" => out.artista = Some(val.to_string()),
                "al" => out.album = Some(val.to_string()),
                "length" => {
                    if let Some(sec) = parse_tag_time(val) {
                        out.duracion_ms = Some((sec * 1000.0) as u64);
                    }
                }
                "offset" => offset_ms = val.trim().parse::<f64>().unwrap_or(0.0),
                _ => {}
            }
            continue;
        }
        let (times, body) = time_tags(t);
        if times.is_empty() {
            continue;
        }
        let body = strip_word_tags(&body);
        if body.is_empty() {
            continue;
        }
        for tm in times {
            let adjusted = (tm - offset_ms / 1000.0).max(0.0);
            pairs.push((adjusted, body.clone()));
        }
    }
    if pairs.is_empty() {
        return out; // metadata only; caller falls through to SRT / plain text
    }
    pairs.sort_by(|a, b| a.0.partial_cmp(&b.0).unwrap_or(std::cmp::Ordering::Equal));
    out.tiempos = pairs.iter().map(|p| p.0).collect();
    out.lineas = pairs.into_iter().map(|p| p.1).collect();
    out
}

fn parse_srt(text: &str) -> Letra {
    let mut lineas = Vec::new();
    let mut tiempos = Vec::new();
    let mut lines = text.lines().peekable();
    while let Some(line) = lines.next() {
        if !line.contains("-->") {
            continue;
        }
        let start = line.split("-->").next().unwrap_or("").trim();
        tiempos.push(srt_time(start));
        let mut body = String::new();
        while let Some(next) = lines.peek() {
            if next.trim().is_empty() {
                break;
            }
            if !body.is_empty() {
                body.push(' ');
            }
            body.push_str(next.trim());
            lines.next();
        }
        lineas.push(body);
    }
    Letra {
        lineas,
        tiempos,
        ..Default::default()
    }
}

fn srt_time(s: &str) -> f64 {
    let s = s.replace(',', ".");
    let parts: Vec<&str> = s.split(':').collect();
    match parts.len() {
        3 => {
            let h: f64 = parts[0].trim().parse().unwrap_or(0.0);
            let m: f64 = parts[1].trim().parse().unwrap_or(0.0);
            let sec: f64 = parts[2].trim().parse().unwrap_or(0.0);
            h * 3600.0 + m * 60.0 + sec
        }
        2 => {
            let m: f64 = parts[0].trim().parse().unwrap_or(0.0);
            let sec: f64 = parts[1].trim().parse().unwrap_or(0.0);
            m * 60.0 + sec
        }
        _ => 0.0,
    }
}

// ------------------------------------------------------------------ matcher

/// `LyricsMatcher.RUIDO` — 53 entries, read from the set literal in `<clinit>`.
pub const RUIDO: &[&str] = &[
    "official", "oficial", "lyric", "lyrics", "letra", "letras", "lrc", "audio", "video", "vid",
    "music", "musica", "visualizer", "visualiser", "mv", "hd", "4k", "hq", "uhd", "remaster",
    "remastered", "remasterizado", "master", "masterizado", "full", "completo", "complete",
    "version", "sped", "slowed", "reverb", "nightcore", "instrumental", "karaoke", "cover", "live",
    "vivo", "acoustic", "acustico", "unplugged", "extended", "edit", "feat", "ft", "featuring",
    "prod", "produced", "remix", "bootleg", "demo", "take", "session", "radio",
];

/// `Normalizer.Form.NFD` + `\p{Mn}+` removal, folded into a direct table for
/// the Latin range the app can encounter.
pub fn strip_accents(s: &str) -> String {
    s.chars()
        .map(|c| match c {
            'á' | 'à' | 'ä' | 'â' | 'ã' | 'å' | 'ā' | 'ă' | 'ą' => 'a',
            'é' | 'è' | 'ë' | 'ê' | 'ē' | 'ĕ' | 'ė' | 'ę' | 'ě' => 'e',
            'í' | 'ì' | 'ï' | 'î' | 'ī' | 'ĭ' | 'į' | 'ı' => 'i',
            'ó' | 'ò' | 'ö' | 'ô' | 'õ' | 'ō' | 'ŏ' | 'ő' => 'o',
            'ú' | 'ù' | 'ü' | 'û' | 'ū' | 'ŭ' | 'ů' | 'ű' | 'ų' => 'u',
            'ñ' | 'ń' | 'ň' => 'n',
            'ç' | 'ć' | 'č' => 'c',
            'ý' | 'ÿ' => 'y',
            'š' => 's',
            'ž' => 'z',
            'ł' => 'l',
            'đ' => 'd',
            'ř' => 'r',
            'ť' => 't',
            other => other,
        })
        .collect()
}

/// `LyricsMatcher.sinExtension`
pub fn sin_extension(name: &str) -> String {
    match name.rsplit_once('.') {
        Some((a, _)) => a.to_string(),
        None => name.to_string(),
    }
}

/// `LyricsMatcher.contieneRuido`
fn contiene_ruido(s: &str) -> bool {
    let t: String = strip_accents(&s.to_lowercase())
        .chars()
        .map(|c| if c.is_alphanumeric() { c } else { ' ' })
        .collect();
    let t = t.trim();
    if t.is_empty() {
        return true;
    }
    t.split(' ').any(|w| !w.is_empty() && RUIDO.contains(&w))
}

/// `LyricsMatcher.normalizar(entrada, conservarGrupos)`.
///
/// The boolean is what the bytecode's lambda calls: when *false* every
/// `[...]`/`(...)` group is dropped; when *true* a group is dropped only if it
/// contains a noise word, otherwise its text is kept.
pub fn normalizar(s: &str, conservar_grupos: bool) -> String {
    let mut t = strip_accents(s).to_lowercase();

    t = strip_numero_inicial(&t);
    t = strip_grupos(&t, conservar_grupos);

    // `[^\p{L}\p{N}]+` -> " "
    let mut cleaned = String::with_capacity(t.len());
    for c in t.chars() {
        if c.is_alphanumeric() {
            cleaned.push(c);
        } else {
            cleaned.push(' ');
        }
    }
    let t = cleaned.trim().to_string();
    if t.is_empty() {
        return String::new();
    }
    let words: Vec<&str> = t.split(' ').filter(|w| !w.is_empty()).collect();
    let kept: Vec<&str> = words
        .iter()
        .copied()
        .filter(|w| !RUIDO.contains(w))
        .collect();
    let chosen = if kept.is_empty() { &words } else { &kept };
    chosen.join(" ")
}

/// `^\s*\d{1,3}\s*[-._)]\s*`
fn strip_numero_inicial(s: &str) -> String {
    let t = s.trim_start();
    let digits: String = t.chars().take_while(|c| c.is_ascii_digit()).collect();
    if digits.is_empty() || digits.len() > 3 {
        return s.to_string();
    }
    let rest = &t[digits.len()..];
    let rest = rest.trim_start();
    if let Some(r) = rest.strip_prefix(['-', '.', '_', ')']) {
        r.trim_start().to_string()
    } else {
        s.to_string()
    }
}

/// `CORCHETES = [\[(]([^\)]*)[\])]` with the replacement lambda.
fn strip_grupos(s: &str, conservar_grupos: bool) -> String {
    let mut out = String::with_capacity(s.len());
    let chars: Vec<char> = s.chars().collect();
    let mut i = 0usize;
    while i < chars.len() {
        let c = chars[i];
        if c == '[' || c == '(' {
            let mut j = i + 1;
            while j < chars.len() && chars[j] != ')' {
                j += 1;
            }
            if j < chars.len() {
                let inner: String = chars[i + 1..j].iter().collect();
                let keep = conservar_grupos && !contiene_ruido(&inner);
                out.push(' ');
                if keep {
                    out.push_str(&inner);
                }
                i = j + 1;
                continue;
            }
        }
        out.push(c);
        i += 1;
    }
    out
}

fn tokens(s: &str) -> HashSet<String> {
    if s.is_empty() {
        return HashSet::new();
    }
    s.split(' ')
        .filter(|w| !w.trim().is_empty())
        .map(|w| w.to_string())
        .collect()
}

/// `LyricsMatcher.contencion` = |A∩B| / min(|A|,|B|) over token sets.
pub fn contencion(a: &str, b: &str) -> f64 {
    let ta = tokens(a);
    let tb = tokens(b);
    if ta.is_empty() || tb.is_empty() {
        return 0.0;
    }
    let inter = ta.intersection(&tb).count() as f64;
    let min = ta.len().min(tb.len()) as f64;
    if min == 0.0 {
        0.0
    } else {
        inter / min
    }
}

/// `LyricsMatcher.jaccard` = |A∩B| / |A∪B|; both empty counts as 1.
pub fn jaccard(a: &str, b: &str) -> f64 {
    let ta = tokens(a);
    let tb = tokens(b);
    if ta.is_empty() && tb.is_empty() {
        return 1.0;
    }
    let union = ta.union(&tb).count();
    if union == 0 {
        return 1.0;
    }
    ta.intersection(&tb).count() as f64 / union as f64
}

pub fn jaro(a: &str, b: &str) -> f64 {
    let a: Vec<char> = a.chars().collect();
    let b: Vec<char> = b.chars().collect();
    if a.is_empty() && b.is_empty() {
        return 1.0;
    }
    if a.is_empty() || b.is_empty() {
        return 0.0;
    }
    if a == b {
        return 1.0;
    }
    let max_dist = (a.len().max(b.len()) / 2).saturating_sub(1);
    let mut a_match = vec![false; a.len()];
    let mut b_match = vec![false; b.len()];
    let mut matches = 0usize;
    for (i, ca) in a.iter().enumerate() {
        let start = i.saturating_sub(max_dist);
        let end = (i + max_dist + 1).min(b.len());
        for j in start..end {
            if !b_match[j] && b[j] == *ca {
                a_match[i] = true;
                b_match[j] = true;
                matches += 1;
                break;
            }
        }
    }
    if matches == 0 {
        return 0.0;
    }
    let mut transpositions = 0usize;
    let mut k = 0usize;
    for i in 0..a.len() {
        if a_match[i] {
            while !b_match[k] {
                k += 1;
            }
            if a[i] != b[k] {
                transpositions += 1;
            }
            k += 1;
        }
    }
    let m = matches as f64;
    (m / a.len() as f64 + m / b.len() as f64 + (m - transpositions as f64 / 2.0) / m) / 3.0
}

/// `jaroWinkler`: boosts only when Jaro ≥ 0.7, prefix capped at 4, factor 0.1.
pub fn jaro_winkler(a: &str, b: &str) -> f64 {
    if a == b {
        return 1.0;
    }
    if a.is_empty() || b.is_empty() {
        return 0.0;
    }
    let j = jaro(a, b);
    if j < 0.7 {
        return j;
    }
    let limit = a.chars().count().min(b.chars().count()).min(4);
    let prefix = a
        .chars()
        .zip(b.chars())
        .take(limit)
        .take_while(|(x, y)| x == y)
        .count() as f64;
    j + prefix * 0.1 * (1.0 - j)
}

pub fn levenshtein(a: &str, b: &str) -> usize {
    let a: Vec<char> = a.chars().collect();
    let b: Vec<char> = b.chars().collect();
    let mut prev: Vec<usize> = (0..=b.len()).collect();
    let mut cur = vec![0usize; b.len() + 1];
    for i in 1..=a.len() {
        cur[0] = i;
        for j in 1..=b.len() {
            let cost = if a[i - 1] == b[j - 1] { 0 } else { 1 };
            cur[j] = (prev[j] + 1).min(cur[j - 1] + 1).min(prev[j - 1] + cost);
        }
        std::mem::swap(&mut prev, &mut cur);
    }
    prev[b.len()]
}

pub fn levenshtein_ratio(a: &str, b: &str) -> f64 {
    if a == b {
        return 1.0;
    }
    let max = a.chars().count().max(b.chars().count());
    if max == 0 {
        return 1.0;
    }
    1.0 - levenshtein(a, b) as f64 / max as f64
}

/// `LyricsMatcher.similitud` — the maximum of four metrics, with `contencion`
/// weighted by 0.97.
pub fn similitud(a: &str, b: &str) -> f64 {
    if a.is_empty() && b.is_empty() {
        return 1.0;
    }
    if a.is_empty() || b.is_empty() {
        return 0.0;
    }
    if a == b {
        return 1.0;
    }
    let lev = levenshtein_ratio(a, b);
    let jw = jaro_winkler(a, b);
    let cont = 0.97 * contencion(a, b);
    let jac = jaccard(a, b);
    lev.max(jw).max(cont).max(jac)
}

/// `LyricsMatcher.variantes` — the name with and without bracketed groups.
pub fn variantes(nombre: &str) -> Vec<String> {
    let base = sin_extension(nombre);
    let a = normalizar(&base, false);
    let b = normalizar(&base, true);
    let mut out: Vec<String> = Vec::new();
    if !a.is_empty() {
        out.push(a);
    }
    if !b.is_empty() && !out.contains(&b) {
        out.push(b);
    }
    if out.is_empty() {
        out.push(String::new());
    }
    out
}

/// `LyricsMatcher.similitudNombre` — best score across every variant pair.
pub fn similitud_nombre(a: &str, b: &str) -> f64 {
    let va = variantes(a);
    let vb = variantes(b);
    let mut best = 0.0f64;
    for x in &va {
        if x.is_empty() {
            continue;
        }
        for y in &vb {
            if y.is_empty() {
                continue;
            }
            let s = similitud(x, y);
            if s > best {
                best = s;
            }
            if best >= 1.0 {
                return 1.0;
            }
        }
    }
    best
}

// ------------------------------------------------------------------ scoring

/// `LyricsMatcher$Notas` with its verified `total` weights.
#[derive(Clone, Copy, Debug, Default)]
pub struct Notas {
    pub nombre: f64,
    pub titulo_meta: f64,
    pub meta: f64,
    pub dur: f64,
    pub carpeta: f64,
    pub fecha: f64,
}

impl Notas {
    /// `0.55*nombre + 0.12*meta + 0.12*dur + 0.09*carpeta + 0.12*fecha`
    pub fn total(&self) -> f64 {
        0.55 * self.nombre
            + 0.12 * self.meta
            + 0.12 * self.dur
            + 0.09 * self.carpeta
            + 0.12 * self.fecha
    }
}

/// `LyricsMatcher.esCandidato(n)`.
///
/// Decoded from `classes9.dex` `LyricsMatcher;->esCandidato(...)Z` (109 insns):
/// gates are `nombre>=0.82` @0004, `nombre>=0.62` @0016, `carpeta>=0.79` @0026,
/// `dur>=0.8` @0036, `meta>=0.75` @0046, `tituloMeta>=0.9` @0053,
/// `fecha>=0.85` @0063, `nombre>=0.97` @0074, `dur>=0.5` @0097,
/// `nombre>=0.45` @00a7, `nombre>=0.35` @00c0.
pub fn es_candidato(n: &Notas) -> bool {
    let nombre = n.nombre;
    nombre >= 0.97
        || (nombre >= 0.82 && (n.carpeta >= 0.79 || n.dur >= 0.80 || n.meta >= 0.75))
        || (nombre >= 0.62 && n.dur >= 0.80)
        || (nombre >= 0.62 && n.meta >= 0.75 && n.dur >= 0.5)
        || (n.carpeta >= 0.79 && n.fecha >= 0.85 && nombre >= 0.45)
        || (n.titulo_meta >= 0.90 && n.dur >= 0.80)
        || (n.dur >= 0.80 && n.meta >= 0.75 && nombre >= 0.35)
}

fn eq_ci(a: &str, b: &str) -> bool {
    a.to_lowercase() == b.to_lowercase()
}

/// `LyricsMatcher.notas(pista, archivo)`.
///
/// `archivo` is the candidate `.lrc` (`base` without extension, its folder and
/// parent directory, the parsed `Letra` for embedded metadata, and its mtime).
pub fn notas(track: &Track, archivo_name: &str, archivo: &Letra, archivo_dir: &str, archivo_carpeta: &str, archivo_fecha_ms: u64) -> Notas {
    let base = sin_extension(archivo_name);
    let track_dir = std::path::Path::new(&track.path)
        .parent()
        .map(|p| p.to_string_lossy().to_string())
        .unwrap_or_default();
    let track_archivo = std::path::Path::new(&track.path)
        .file_name()
        .and_then(|n| n.to_str())
        .unwrap_or(&track.title)
        .to_string();
    let track_dur_seg = (track.duration_ms / 1000) as i64;

    let nombre = similitud_nombre(&base, &track_archivo)
        .max(similitud_nombre(&base, &track.title));

    let titulo_meta = archivo
        .titulo
        .as_ref()
        .map(|t| similitud_nombre(t, &track.title))
        .unwrap_or(0.0);

    let mut sum = 0.0;
    let mut weight = 0.0;
    if let Some(t) = &archivo.titulo {
        sum += similitud_nombre(t, &track.title);
        weight += 1.0;
    }
    if let Some(a) = &archivo.artista {
        sum += 0.6 * similitud_nombre(a, &track.artist);
        weight += 0.6;
    }
    if let Some(a) = &archivo.album {
        sum += 0.4 * similitud_nombre(a, &track.album);
        weight += 0.4;
    }
    let meta = if weight > 0.0 { sum / weight } else { 0.5 };

    let dur = match archivo.duracion_ms {
        Some(ms) if ms > 0 && track_dur_seg > 0 => {
            let d = (ms as f64 / 1000.0 - track_dur_seg as f64).abs();
            if d <= 2.0 {
                1.0
            } else if d >= 12.0 {
                0.0
            } else {
                1.0 - (d - 2.0) / 10.0
            }
        }
        _ => 0.5,
    };

    let carpeta = if !track_dir.is_empty() && eq_ci(archivo_dir, &track_dir) {
        1.0
    } else if !track.folder.is_empty() && eq_ci(archivo_carpeta, &track.folder) {
        0.8
    } else {
        0.3
    };

    let fecha = if track.date_added > 0 && archivo_fecha_ms > 0 {
        let diff = (archivo_fecha_ms as i64 - track.date_added as i64).unsigned_abs() as f64;
        let days = diff / 86_400_000.0;
        if days <= 0.5 {
            1.0
        } else if days >= 30.0 {
            0.0
        } else {
            1.0 - days / 30.0
        }
    } else {
        0.5
    };

    Notas {
        nombre,
        titulo_meta,
        meta,
        dur,
        carpeta,
        fecha,
    }
}

/// `LyricsMatcher.UNMBRAL` from `asignar`: a candidate must score at least this.
pub const UMBRAL_TOTAL: f64 = 0.55;

/// Rank candidate lyric files for `track` and return the best path.
pub fn elegir<'a>(track: &Track, candidatos: &'a [(String, String)]) -> Option<&'a str> {
    let mut best: Option<(&str, f64, f64)> = None;
    for (name, path) in candidatos {
        let text = match std::fs::read_to_string(path) {
            Ok(t) => t,
            Err(_) => continue,
        };
        let letra = parse(&text);
        let p = std::path::Path::new(path);
        let dir = p
            .parent()
            .map(|x| x.to_string_lossy().to_string())
            .unwrap_or_default();
        let carpeta = p
            .parent()
            .and_then(|x| x.file_name())
            .and_then(|x| x.to_str())
            .unwrap_or("")
            .to_string();
        let fecha = std::fs::metadata(p)
            .ok()
            .and_then(|m| m.modified().ok())
            .and_then(|m| m.duration_since(std::time::UNIX_EPOCH).ok())
            .map(|d| d.as_millis() as u64)
            .unwrap_or(0);
        let n = notas(track, name, &letra, &dir, &carpeta, fecha);
        let total = n.total();
        if total < UMBRAL_TOTAL || !es_candidato(&n) {
            continue;
        }
        let better = match best {
            None => true,
            Some((_, bt, bn)) => total > bt || (total == bt && n.nombre > bn),
        };
        if better {
            best = Some((path.as_str(), total, n.nombre));
        }
    }
    best.map(|(p, _, _)| p)
}

pub fn stable_id(s: &str) -> String {
    format!("{:08x}", java_hash(s) as u32)
}