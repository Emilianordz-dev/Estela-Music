//! Palette lifted from `com.estela.music.ui.theme.ColorKt` (see MECHANICS.md).
//!
//! The original app is dark-only ("Estela siempre se ve de noche"), so this
//! port keeps a single dark theme. Every constant below is the exact ARGB value
//! stored in the app's static initialiser.

use egui::{Color32, Rounding, Stroke};

pub const FONDO: Color32 = Color32::from_rgb(0x1d, 0x12, 0x28); // 0xff1d1228
pub const SUP: Color32 = Color32::from_rgb(0x2b, 0x1c, 0x38); // 0xff2b1c38
pub const SUP2: Color32 = Color32::from_rgb(0x3a, 0x27, 0x49); // 0xff3a2749
pub const TEXTO: Color32 = Color32::from_rgb(0xfb, 0xf4, 0xff); // 0xfffbf4ff
pub const TEXTO2: Color32 = Color32::from_rgb(0xbc, 0xaa, 0xca); // 0xffbcaaca
pub const LUZ: Color32 = Color32::from_rgb(0xcd, 0xb2, 0xff); // 0xffcdb2ff
pub const LUZ_VIVA: Color32 = Color32::from_rgb(0xef, 0xe5, 0xff); // 0xffefe5ff
pub const SOBRE_LUZ: Color32 = Color32::from_rgb(0x2a, 0x11, 0x46); // 0xff2a1146
pub const NAV: Color32 = Color32::from_rgb(0x24, 0x16, 0x2f); // 0xff24162f

/// 0x29d6beff -> rgba(214, 190, 255, 41).
///
/// `Color32` stores premultiplied channels, and the const constructor only
/// accepts premultiplied values, so the alpha is folded in here.
const fn premul(c: u8, a: u8) -> u8 {
    ((c as u32 * a as u32 + 127) / 255) as u8
}
pub const LINEA_ALPHA: u8 = 0x29;
pub const LINEA: Color32 = Color32::from_rgba_premultiplied(
    premul(0xd6, LINEA_ALPHA),
    premul(0xbe, LINEA_ALPHA),
    premul(0xff, LINEA_ALPHA),
    LINEA_ALPHA,
);

/// Default accent used by the "fav" list (Lista tinte).
pub const TINTE_FAV: Color32 = Color32::from_rgb(0x8f, 0x5f, 0xe8);
/// Default accent used for folder collections.
pub const TINTE_FOLDER: Color32 = Color32::from_rgb(0x35, 0x50, 0x7a);

pub fn stroke_line() -> Stroke {
    Stroke::new(1.0_f32, LINEA)
}

pub fn card_rounding() -> Rounding {
    Rounding::same(12.0)
}

/// Install the Estela look on a context.
pub fn install(ctx: &egui::Context) {
    let mut visuals = egui::Visuals::dark();
    visuals.panel_fill = FONDO;
    visuals.window_fill = SUP;
    visuals.extreme_bg_color = SUP2;
    visuals.faint_bg_color = SUP;
    visuals.override_text_color = Some(TEXTO);
    visuals.selection.bg_fill = LUZ.gamma_multiply(0.35);
    visuals.selection.stroke = Stroke::new(1.0_f32, LUZ_VIVA);
    visuals.widgets.noninteractive.bg_fill = FONDO;
    visuals.widgets.noninteractive.fg_stroke = Stroke::new(1.0_f32, TEXTO2);
    visuals.widgets.inactive.bg_fill = SUP2;
    visuals.widgets.inactive.weak_bg_fill = SUP;
    visuals.widgets.inactive.fg_stroke = Stroke::new(1.0_f32, TEXTO);
    visuals.widgets.hovered.bg_fill = SUP2.gamma_multiply(1.25);
    visuals.widgets.hovered.weak_bg_fill = SUP2;
    visuals.widgets.hovered.fg_stroke = Stroke::new(1.0_f32, LUZ_VIVA);
    visuals.widgets.active.bg_fill = LUZ.gamma_multiply(0.5);
    visuals.widgets.active.fg_stroke = Stroke::new(1.0_f32, LUZ_VIVA);
    visuals.window_rounding = Rounding::same(14.0);
    ctx.set_visuals(visuals);

    let mut style = (*ctx.style()).clone();
    style.spacing.item_spacing = egui::vec2(8.0, 8.0);
    style.spacing.button_padding = egui::vec2(10.0, 6.0);
    style.visuals.window_shadow = egui::epaint::Shadow::NONE;
    style.visuals.popup_shadow = egui::epaint::Shadow::NONE;
    ctx.set_style(style);
}

/// A translucent fill of a colour, used for hover/selected rows.
pub fn wash(c: Color32, a: u8) -> Color32 {
    Color32::from_rgba_unmultiplied(c.r(), c.g(), c.b(), a)
}
