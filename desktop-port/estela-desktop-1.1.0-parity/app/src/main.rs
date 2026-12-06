//! Estela - native desktop build of the original music player `com.estela.music`.
//!
//! The window opens in landscape and always sits behind other windows so it can
//! be captured unattended. `--screenshot <file.png>` draws a few frames, writes
//! the framebuffer to disk and exits.

// The model and helper modules keep the original app's full surface (bitrate,
// megabytes, year, queue helpers, ...) even where the current screens only use
// part of it, so the port stays editable without re-deriving those shapes.
#![allow(dead_code)]
#![windows_subsystem = "windows"]

mod app;
mod lyrics;
mod motion;
mod model;
mod palette;
mod player;
mod scan;
mod screens;
mod theme;

use std::path::PathBuf;

fn parse_args() -> (Option<PathBuf>, u32) {
    let mut shot = None;
    let mut frames = 150u32;
    let mut args = std::env::args().skip(1);
    while let Some(a) = args.next() {
        match a.as_str() {
            "--screenshot" | "-s" => {
                if let Some(p) = args.next() {
                    shot = Some(PathBuf::from(p));
                }
            }
            "--frames" => {
                if let Some(n) = args.next() {
                    frames = n.parse().unwrap_or(frames);
                }
            }
            _ => {}
        }
    }
    (shot, frames)
}

fn main() -> eframe::Result<()> {
    let (shot, frames) = parse_args();

    let mut viewport = egui::ViewportBuilder::default()
        .with_inner_size([1280.0, 720.0])
        .with_min_inner_size([900.0, 520.0])
        .with_title("Estela");

    if shot.is_some() {
        // Run unattended: don't steal focus, and stay behind other windows.
        viewport = viewport
            .with_active(false)
            .with_window_level(egui::WindowLevel::AlwaysOnBottom);
    }

    let options = eframe::NativeOptions {
        viewport,
        ..Default::default()
    };

    let shot_for_app = shot.clone();
    let result = eframe::run_native(
        "Estela",
        options,
        Box::new(move |cc| Ok(Box::new(app::App::new(cc, shot_for_app.clone(), frames)))),
    );

    if let Some(p) = shot {
        eprintln!("Estela finished; screenshot target was {}", p.display());
    }
    result
}
