//! Generative cover art.
//!
//! `paleta_para` reproduces `EstelaData.paletaPara`: the cover colour is derived
//! from `String.hashCode()` of the album (or artist) name, reduced into the
//! 0..360 hue circle, then three HSV swatches are produced and a fixed surface
//! colour is appended. The drawing itself is original to this port.

use egui::{Color32, Painter, Pos2, Rect, Rounding};

use crate::model::java_hash;

/// hue shift / saturation / value triples taken from the bytecode.
const TONO_A: (f32, f32, f32) = (0.0, 0.52, 0.72); // defaults
const TONO_B: (f32, f32, f32) = (38.0, 0.62, 0.78);
const TONO_C: (f32, f32, f32) = (300.0, 0.45, 0.64);
const TONO_D: &str = "#2b1c38";

pub fn hsv(h: f32, s: f32, v: f32) -> Color32 {
    let h = ((h % 360.0) + 360.0) % 360.0;
    let c = v * s;
    let x = c * (1.0 - ((h / 60.0) % 2.0 - 1.0).abs());
    let m = v - c;
    let (r, g, b) = match (h / 60.0) as u32 {
        0 => (c, x, 0.0),
        1 => (x, c, 0.0),
        2 => (0.0, c, x),
        3 => (0.0, x, c),
        4 => (x, 0.0, c),
        _ => (c, 0.0, x),
    };
    Color32::from_rgb(
        ((r + m) * 255.0).round() as u8,
        ((g + m) * 255.0).round() as u8,
        ((b + m) * 255.0).round() as u8,
    )
}

pub fn hue_of(name: &str) -> f32 {
    let h = java_hash(name) as i64;
    let unsigned = (h & 0xffff_ffff) as u64;
    (unsigned as f32) % 360.0
}

/// Returns the four `#rrggbb` strings the original stores on `Artista.pal` and
/// `Album.tinte`.
pub fn paleta_para(name: &str) -> [String; 4] {
    let hue = hue_of(name);
    [
        hex(tono(hue, TONO_A)),
        hex(tono(hue, TONO_B)),
        hex(tono(hue, TONO_C)),
        TONO_D.to_string(),
    ]
}

fn tono(hue: f32, spec: (f32, f32, f32)) -> Color32 {
    hsv(hue + spec.0, spec.1, spec.2)
}

pub fn hex(c: Color32) -> String {
    format!("#{:02x}{:02x}{:02x}", c.r(), c.g(), c.b())
}

pub fn from_hex(s: &str) -> Color32 {
    let s = s.trim_start_matches('#');
    if s.len() >= 6 {
        let r = u8::from_str_radix(&s[0..2], 16).unwrap_or(0x8f);
        let g = u8::from_str_radix(&s[2..4], 16).unwrap_or(0x5f);
        let b = u8::from_str_radix(&s[4..6], 16).unwrap_or(0xe8);
        Color32::from_rgb(r, g, b)
    } else {
        crate::theme::TINTE_FAV
    }
}

pub fn colors(name: &str) -> [Color32; 4] {
    let p = paleta_para(name);
    [from_hex(&p[0]), from_hex(&p[1]), from_hex(&p[2]), from_hex(&p[3])]
}

// ------------------------------------------------------------------ drawing

fn gradient(painter: &Painter, rect: Rect, c0: Color32, c1: Color32, diagonal: bool) {
    let mut mesh = egui::epaint::Mesh::default();
    let (a, b) = if diagonal {
        (c0, c1)
    } else {
        (c0, c1)
    };
    let uv = Pos2::ZERO;
    mesh.vertices.push(egui::epaint::Vertex { pos: rect.left_top(), uv, color: a });
    mesh.vertices.push(egui::epaint::Vertex { pos: rect.right_top(), uv, color: if diagonal { a } else { b } });
    mesh.vertices.push(egui::epaint::Vertex { pos: rect.right_bottom(), uv, color: b });
    mesh.vertices.push(egui::epaint::Vertex { pos: rect.left_bottom(), uv, color: if diagonal { b } else { a } });
    mesh.indices.extend_from_slice(&[0, 1, 2, 0, 2, 3]);
    painter.add(egui::Shape::mesh(mesh));
}

fn rng(seed: u64, i: u64) -> f32 {
    let mut x = seed.wrapping_add(i.wrapping_mul(0x9E37_79B9_7F4A_7C15));
    x ^= x >> 30;
    x = x.wrapping_mul(0xBF58_476D_1CE4_E5B9);
    x ^= x >> 27;
    x = x.wrapping_mul(0x94D0_49BB_1331_11EB);
    x ^= x >> 31;
    (x & 0xffff) as f32 / 65535.0
}

/// Abstract cover used for albums without embedded artwork.
pub fn draw_cover(painter: &Painter, rect: Rect, name: &str, rounding: Rounding) {
    let pal = colors(name);
    let seed = (java_hash(name) as i64 as u64) | 1;
    painter.rect_filled(rect, rounding, pal[3]);
    let clip = painter.with_clip_rect(rect);
    gradient(&clip, rect, pal[0], pal[1].gamma_multiply(0.8), true);
    for i in 0..5 {
        let cx = rect.left() + rng(seed, i * 3) * rect.width();
        let cy = rect.top() + rng(seed, i * 3 + 1) * rect.height();
        let r = (0.10 + rng(seed, i * 3 + 2) * 0.34) * rect.width();
        let col = if i % 2 == 0 { pal[2] } else { pal[0] };
        clip.circle_filled(Pos2::new(cx, cy), r, col.gamma_multiply(0.55));
    }
    let sweep = rect.width() * 0.9;
    gradient(
        &clip,
        Rect::from_min_size(rect.left_top(), egui::vec2(sweep, rect.height())),
        Color32::TRANSPARENT,
        crate::theme::FONDO.gamma_multiply(0.55),
        false,
    );
    painter.rect_stroke(rect, rounding, egui::Stroke::new(1.0_f32, crate::theme::LINEA));
}

/// A hand-drawn stand-in for the app's "LightOrbit" player visual: concentric
/// rings that pulse with the current playback position.
pub fn draw_light_orbit(painter: &Painter, rect: Rect, name: &str, phase: f32, energy: f32) {
    let pal = colors(name);
    let center = rect.center();
    let base = rect.width().min(rect.height()) * 0.5;
    painter.rect_filled(rect, Rounding::ZERO, crate::theme::FONDO);
    let clip = painter.with_clip_rect(rect);
    gradient(
        &clip,
        rect,
        pal[3].gamma_multiply(1.1),
        crate::theme::FONDO,
        false,
    );
    let rings = 7;
    for i in 0..rings {
        let t = i as f32 / rings as f32;
        let r = base * (0.30 + t * 0.72) * (1.0 + 0.05 * (phase * 2.0 + i as f32).sin() * energy);
        let col = if i % 2 == 0 { pal[0] } else { pal[1] };
        let alpha = (1.0 - t) * (0.55 + 0.45 * energy);
        clip.circle_stroke(
            center,
            r,
            egui::Stroke::new(1.6_f32, col.gamma_multiply(alpha.clamp(0.0, 1.0))),
        );
    }
    // orbiting dot
    let ang = phase * std::f32::consts::TAU;
    let orbit = base * 0.82;
    let dot = Pos2::new(center.x + ang.cos() * orbit, center.y + ang.sin() * orbit * 0.92);
    clip.circle_filled(dot, 6.0 * (0.7 + energy), crate::theme::LUZ_VIVA);
}
