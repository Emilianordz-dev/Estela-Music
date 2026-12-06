//! Exact animation constants from `com.estela.music.ui.components.Motion.kt`.
//!
//! Every number here was read from the shipped DEX (see `MECHANICS.md` §12)
//! and from the original Kotlin sources beside the APK. DEX instruction offsets
//! are recorded in the doc comments; the values themselves are used verbatim.
//!
//! Compose's `tween(ms)` is linear in the animated value, so the desktop port
//! reproduces it with a piecewise-linear interpolation driven by `ctx.input().time`.

use egui::{pos2, vec2, Color32, RichText, Sense, Vec2};

// LikeHeart — MotionKt$LikeHeart$1$1.invokeSuspend (119 insns)
// 1.45 @0060, tween(140)=0x8c @0067, 0.9 @0083, tween(110)=0x6e @008a,
// tween(150)=0x96 @00aa.
pub const LIKE_PEAK: f32 = 1.45;
pub const LIKE_DIP: f32 = 0.9;
pub const LIKE_T1_S: f32 = 0.140;
pub const LIKE_T2_S: f32 = 0.110;
pub const LIKE_T3_S: f32 = 0.150;

// SparkBurst — MotionKt$SparkBurst$1$1.invokeSuspend (51 insns, 520=0x208 @003a)
// and MotionKt$SparkBurst$... draw lambda (30 dp @000b, 0.7 @0047).
pub const SPARK_S: f32 = 0.520;
pub const SPARK_COUNT: usize = 8;
pub const SPARK_RADIUS_DP: f32 = 30.0;
pub const SPARK_PARTICLE_DP: f32 = 3.0;
pub const SPARK_SHRINK: f32 = 0.7;

// AnimatedSwitch — MotionKt.AnimatedSwitch-vZAX7A0 (565 insns)
// 21 dp @0142, spring damping .5 @0153, stiffness 600 @0155, color tween 220
// (0xdc) @0181, 46 dp @01cf, 28 dp @01d8, thumb 22 dp @03ae.
pub const SWITCH_W: f32 = 46.0;
pub const SWITCH_H: f32 = 28.0;
pub const SWITCH_ON_X: f32 = 21.0;
pub const SWITCH_OFF_X: f32 = 3.0;
pub const SWITCH_THUMB: f32 = 22.0;
pub const SWITCH_DAMPING: f32 = 0.5;
pub const SWITCH_STIFFNESS: f32 = 600.0;
pub const SWITCH_COLOR_S: f32 = 0.220;

// PlayPauseIcon — MotionKt.PlayPauseIcon-N8B1yIo (177 insns) plus lambda 32/31
// fadeIn(180)=0xb4 @0005, fadeOut(140)=0x8c @0016; nested invokeSuspend:
// 1.16 @0025, tween(170)=0xaa @002c, 1.0 @0049, tween(130)=0x82 @004f,
// tween(320)=0x140 @0071. Start scale .4 and rotation -70 are Motion.kt:203-204.
pub const PLAY_FADE_IN_S: f32 = 0.180;
pub const PLAY_FADE_OUT_S: f32 = 0.140;
pub const PLAY_SCALE_START: f32 = 0.4;
pub const PLAY_SCALE_PEAK: f32 = 1.16;
pub const PLAY_SCALE_1_S: f32 = 0.170;
pub const PLAY_SCALE_2_S: f32 = 0.130;
pub const PLAY_ROT_START: f32 = -70.0;
pub const PLAY_ROT_S: f32 = 0.320;

// WelcomeScreen/LightOrbit — verified from source and DEX (MECHANICS.md §11).
pub const SCAN_TICK_S: f64 = 0.080;
pub const SCAN_FINAL_PAUSE_S: f64 = 0.650;
pub const SCAN_PHASE_S: f32 = 2.200;
pub const SCAN_PULSE_S: f32 = 1.800;
pub const ORBIT_PERIOD_S: f32 = 6.000;

/// `(pct, alpha, width_dp, offset, bright)` for the five `OrbitBorder` strokes.
pub const ORBIT_STROKES: [(f32, f32, f32, f32, bool); 5] = [
    (0.34, 0.10, 1.6, 0.00, false),
    (0.22, 0.18, 1.6, 0.17, false),
    (0.12, 0.42, 1.8, 0.34, false),
    (0.05, 0.55, 5.0, 0.51, true),
    (0.03, 0.95, 1.9, 0.51, true),
];

fn lerp(a: f32, b: f32, t: f32) -> f32 {
    a + (b - a) * t.clamp(0.0, 1.0)
}

/// `LikeHeart`: 1 → 1.45 → .9 → 1 with the three original tween durations.
/// `age` is seconds since the heart was switched on.
pub fn like_scale(age: f64) -> f32 {
    if age < 0.0 {
        return 1.0;
    }
    let t = age as f32;
    if t >= LIKE_T1_S + LIKE_T2_S + LIKE_T3_S {
        return 1.0;
    }
    if t < LIKE_T1_S {
        lerp(1.0, LIKE_PEAK, t / LIKE_T1_S)
    } else if t < LIKE_T1_S + LIKE_T2_S {
        lerp(LIKE_PEAK, LIKE_DIP, (t - LIKE_T1_S) / LIKE_T2_S)
    } else {
        lerp(LIKE_DIP, 1.0, (t - LIKE_T1_S - LIKE_T2_S) / LIKE_T3_S)
    }
}

/// `SparkBurst` progress `p`; `None` means no visible particles.
pub fn spark_progress(age: f64) -> Option<f32> {
    if age < 0.0 || age >= SPARK_S as f64 {
        return None;
    }
    let p = (age as f32 / SPARK_S).clamp(0.0, 1.0);
    if p <= 0.0 || p >= 1.0 {
        None
    } else {
        Some(p)
    }
}

/// Analytic step response of `spring(dampingRatio = .5f, stiffness = 600f)`.
/// Used for the switch thumb; avoids an extra per-frame integrator while keeping
/// the exact Compose spring parameters.
pub fn spring_step(from: f32, to: f32, elapsed_s: f64) -> f32 {
    if elapsed_s <= 0.0 {
        return from;
    }
    if elapsed_s >= 1.5 {
        return to;
    }
    let t = elapsed_s as f32;
    let omega = SWITCH_STIFFNESS.sqrt();
    let zeta = SWITCH_DAMPING;
    let wd = omega * (1.0 - zeta * zeta).sqrt();
    let decay = (-zeta * omega * t).exp();
    let envelope = (wd * t).cos() + (zeta / (1.0 - zeta * zeta).sqrt()) * (wd * t).sin();
    to + (from - to) * decay * envelope
}

/// `(scale, rotation_degrees, alpha)` for `PlayPauseIcon`.
pub fn play_transform(age: f64, playing: bool) -> (f32, f32, f32) {
    let t = age.max(0.0) as f32;
    let scale = if t < PLAY_SCALE_1_S {
        lerp(PLAY_SCALE_START, PLAY_SCALE_PEAK, t / PLAY_SCALE_1_S)
    } else if t < PLAY_SCALE_1_S + PLAY_SCALE_2_S {
        lerp(
            PLAY_SCALE_PEAK,
            1.0,
            (t - PLAY_SCALE_1_S) / PLAY_SCALE_2_S,
        )
    } else {
        1.0
    };
    let rotation = if t < PLAY_ROT_S {
        lerp(PLAY_ROT_START, 0.0, t / PLAY_ROT_S)
    } else {
        0.0
    };
    let alpha = if t >= 1.0 {
        1.0
    } else if playing {
        (t / PLAY_FADE_IN_S).clamp(0.0, 1.0)
    } else {
        1.0 - (t / PLAY_FADE_OUT_S).clamp(0.0, 1.0)
    };
    (scale, rotation, alpha)
}

/// Linear colour tween for the switch rail/thumb (`tween(220)`).
pub fn mix_color(a: Color32, b: Color32, t: f32) -> Color32 {
    let t = t.clamp(0.0, 1.0);
    let av = a.to_array();
    let bv = b.to_array();
    let m = |i: usize| (av[i] as f32 + (bv[i] as f32 - av[i] as f32) * t).round() as u8;
    Color32::from_rgba_unmultiplied(m(0), m(1), m(2), m(3))
}

/// remembers the spring's `from`/`to` values and when the last toggle happened.
#[derive(Clone, Copy, Debug)]
pub struct SwitchAnim {
    pub from: f32,
    pub to: f32,
    pub at: f64,
}

impl SwitchAnim {
    pub fn new(on: bool) -> Self {
        let v = if on { 1.0 } else { 0.0 };
        Self { from: v, to: v, at: -10.0 }
    }

    /// Start a new step response toward `on` at time `now`.
    pub fn set(&mut self, on: bool, now: f64) {
        self.from = self.value(now);
        self.to = if on { 1.0 } else { 0.0 };
        self.at = now;
    }

    pub fn value(&self, now: f64) -> f32 {
        spring_step(self.from, self.to, now - self.at).clamp(0.0, 1.0)
    }

    /// Progress of the 220 ms colour tween.
    pub fn color_t(&self, now: f64) -> f32 {
        ((now - self.at) / SWITCH_COLOR_S as f64).clamp(0.0, 1.0) as f32
    }
}

/// The original `AnimatedSwitch`: 46×28 rail, 22 dp thumb, offsets 21/3 dp,
/// spring(.5, 600) and a 220 ms colour cross-fade. Returns `true` on click.
pub fn animated_switch(
    ui: &mut egui::Ui,
    label: &str,
    checked: bool,
    anim: &mut SwitchAnim,
    now: f64,
) -> bool {
    let mut clicked = false;
    ui.horizontal(|ui| {
        ui.label(RichText::new(label).size(14.0));
        let (rect, resp) = ui.allocate_exact_size(vec2(SWITCH_W, SWITCH_H), Sense::click());
        clicked = resp.clicked();

        let ct = anim.color_t(now);
        let rail = mix_color(
            if checked { crate::theme::LUZ } else { crate::theme::SUP2 },
            if checked { crate::theme::SUP2 } else { crate::theme::LUZ },
            ct,
        );
        let thumb_col = mix_color(
            if checked {
                crate::theme::SOBRE_LUZ
            } else {
                crate::theme::TEXTO2
            },
            if checked {
                crate::theme::TEXTO2
            } else {
                crate::theme::SOBRE_LUZ
            },
            ct,
        );

        let p = ui.painter();
        p.rect_filled(rect, egui::Rounding::same(SWITCH_H * 0.5), rail);
        let x = lerp(SWITCH_OFF_X, SWITCH_ON_X, anim.value(now));
        let thumb_center = pos2(rect.left() + x + SWITCH_THUMB * 0.5, rect.center().y);
        p.circle_filled(thumb_center, SWITCH_THUMB * 0.5, thumb_col);
    });
    clicked
}

/// Rotate a point around `center` by `degrees` (used by `PlayPauseIcon`).
pub fn rotated(center: egui::Pos2, dx: f32, dy: f32, degrees: f32) -> egui::Pos2 {
    let r = degrees.to_radians();
    let (c, s) = (r.cos(), r.sin());
    pos2(center.x + dx * c - dy * s, center.y + dx * s + dy * c)
}

/// Size helper for the play/pause glyph inside its circular button.
pub fn icon_extent(size: f32, scale: f32) -> f32 {
    size * scale
}

/// Unused marker to keep `Vec2` imported for callers that build button sizes.
#[allow(dead_code)]
pub fn button_size(side: f32) -> Vec2 {
    vec2(side, side)
}
