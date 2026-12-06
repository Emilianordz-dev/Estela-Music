//! Screen content: Inicio, Buscar, Biblioteca, Favoritas, Carpetas, Listas,
//! Estadísticas, Ajustes and the collection (album / artist / playlist) view.

use egui::{Color32, RichText, Rounding, Sense};

use crate::app::{large_time, mmss, Action, App, Collection, Screen, SortKey};
use crate::model::Track;
use crate::motion;
use crate::palette;
use crate::theme;

/// `EQ_PRESETS` from the original `ui/sheets/Sheets.kt` (five bands, 0..100).
const EQ_PRESETS: &[(&str, [u8; 5])] = &[
    ("Plano", [50, 50, 50, 50, 50]),
    ("Cálido", [72, 64, 52, 44, 40]),
    ("Voz", [34, 46, 72, 68, 48]),
    ("Brillante", [40, 46, 54, 70, 82]),
    ("Fiesta", [82, 62, 42, 62, 76]),
];

pub fn render(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    if !app.selected.is_empty() {
        selection_bar(app, ui, actions);
    }
    match app.screen.clone() {
        Screen::Home => home(app, ui, actions),
        Screen::Search => search(app, ui, actions),
        Screen::Library => library(app, ui, actions),
        Screen::Favorites => favorites(app, ui, actions),
        Screen::Folders => folders(app, ui, actions),
        Screen::Playlists => playlists(app, ui, actions),
        Screen::Stats => stats(app, ui, actions),
        Screen::Settings => settings(app, ui),
        Screen::Collection(c) => collection(app, ui, actions, c),
    }
}

fn selection_bar(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    egui::Frame::none()
        .fill(theme::SUP2)
        .rounding(Rounding::same(10.0))
        .inner_margin(egui::Margin::symmetric(12.0, 8.0))
        .show(ui, |ui| {
            ui.horizontal(|ui| {
                ui.label(RichText::new(format!("{} seleccionadas", app.selected.len())).strong());
                if ui.button("Reproducir").clicked() {
                    let ids: Vec<String> = app.selected.iter().cloned().collect();
                    actions.push(Action::PlayFrom(ids, 0));
                }
                if ui.button("Añadir a la fila").clicked() {
                    for id in app.selected.clone() {
                        actions.push(Action::AddQueue(id, false));
                    }
                }
                if ui.button("Eliminar").clicked() {
                    actions.push(Action::DeleteSelected);
                }
                if ui.button("Cancelar selección").clicked() {
                    actions.push(Action::ClearSelection);
                }
            });
        });
    ui.add_space(8.0);
}

fn header(ui: &mut egui::Ui, title: &str, subtitle: Option<&str>) {
    ui.label(RichText::new(title).size(28.0).strong().color(theme::LUZ_VIVA));
    if let Some(s) = subtitle {
        ui.label(RichText::new(s).size(13.0).color(theme::TEXTO2));
    }
    ui.add_space(8.0);
}

// --------------------------------------------------------------------- home

fn home(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    header(ui, "Tu biblioteca", Some("Los archivos de tu biblioteca, ordenados y a un toque. Sin cuentas."));
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        // Hero card (paridad con la app original)
        let total = app.lib.tracks.len();
        let mins: u64 = app.lib.tracks.iter().map(|t| t.duration_ms / 60000).sum();
        egui::Frame::none()
            .fill(theme::SUP)
            .rounding(Rounding::same(16.0))
            .inner_margin(egui::Margin::same(16.0))
            .show(ui, |ui| {
                ui.label(RichText::new(format!("{}", total)).size(32.0).strong().color(theme::LUZ_VIVA));
                ui.label(RichText::new(format!("canciones en tu biblioteca, {} min de música", mins)).size(12.0).color(theme::TEXTO2));
                ui.add_space(8.0);
                ui.horizontal(|ui| {
                    if ui.add(egui::Button::new(RichText::new("Mezclar todo").size(13.0).color(theme::SOBRE_LUZ)).fill(theme::LUZ)).clicked() {
                        let ids = app.visible_ids();
                        if !ids.is_empty() {
                            actions.push(Action::ShufflePlay(ids));
                        }
                    }
                    if ui.button(RichText::new("Escanear").size(13.0)).clicked() {
                        app.rescan();
                    }
                });
            });
        ui.add_space(12.0);
        ui.horizontal_wrapped(|ui| {
            let recent: Vec<String> = app
                .prefs
                .recientes
                .iter()
                .filter(|i| app.lib.track(i).is_some())
                .take(9)
                .cloned()
                .collect();
            let favs: Vec<String> = app.prefs.liked.clone();
            let all = app.visible_ids();
            quick_card(ui, "Recientes", "Lo último que escuchaste", "\u{23F1}", actions, if recent.is_empty() { None } else { Some(Action::PlayFrom(recent.clone(), 0)) });
            quick_card(ui, "Favoritas", "Todo lo que marcaste con corazón", "\u{2665}", actions, if favs.is_empty() { None } else { Some(Action::PlayFrom(favs.clone(), 0)) });
            quick_card(ui, "Aleatorio", "Mezcla de tu música", "\u{1F500}", actions, if all.is_empty() { None } else { Some(Action::ShufflePlay(all.clone())) });
            quick_card(ui, "Reproducir todo", "canciones en tu biblioteca", "\u{25B6}", actions, if all.is_empty() { None } else { Some(Action::PlayFrom(all.clone(), 0)) });
        });

        ui.add_space(16.0);
        section_title(ui, "Añadidas hace poco");
        let mut recent_tracks: Vec<Track> = app.lib.tracks.clone();
        recent_tracks.sort_by_key(|t| std::cmp::Reverse(t.date_added));
        recent_tracks.truncate(6);
        ui.horizontal_wrapped(|ui| {
            for t in &recent_tracks {
                let id = t.id.clone();
                let (album, title, artist) = (t.album.clone(), t.title.clone(), t.artist.clone());
                if cover_card(ui, &album, &title, &artist, 132.0).clicked() {
                    actions.push(Action::PlayTrack(id));
                }
            }
        });

        ui.add_space(16.0);
        section_title(ui, "Las que más suenan");
        let mut top: Vec<(String, u64)> = app.prefs.plays.iter().map(|(k, v)| (k.clone(), *v)).collect();
        top.sort_by_key(|(_, v)| std::cmp::Reverse(*v));
        let top: Vec<String> = top.into_iter().take(5).map(|(k, _)| k).filter(|k| app.lib.track(k).is_some()).collect();
        if top.is_empty() {
            empty_hint(ui, "Aún no tienes favoritas", "Toca el corazón en cualquier canción.");
        } else {
            for (i, id) in top.iter().enumerate() {
                track_row(app, ui, Some(i + 1), id, actions, None);
            }
        }

        ui.add_space(16.0);
        section_title(ui, "Álbumes");
        let albums = app.lib.albums.clone();
        ui.horizontal_wrapped(|ui| {
            for a in albums.iter().take(12) {
                let sub = format!("{} canciones", a.track_ids.len());
                if cover_card(ui, &a.title, &a.title, &sub, 148.0).clicked() {
                    actions.push(Action::Open(Collection::Album(a.id.clone())));
                }
            }
        });

        ui.add_space(16.0);
        section_title(ui, "Artistas");
        let artists = app.lib.artists.clone();
        ui.horizontal_wrapped(|ui| {
            for a in artists.iter().take(12) {
                let sub = format!("{} canciones", a.track_ids.len());
                if circle_card(ui, &a.name, &sub, 116.0).clicked() {
                    actions.push(Action::Open(Collection::Artist(a.id.clone())));
                }
            }
        });

        ui.add_space(16.0);
        section_title(ui, "Listas");
        let lists = app.lib.playlists.clone();
        ui.horizontal_wrapped(|ui| {
            for l in lists.iter().take(10) {
                let tint = palette::from_hex(&l.tint);
                if list_card(ui, &l.title, &l.desc, tint, 168.0).clicked() {
                    actions.push(Action::Open(Collection::Playlist(l.id.clone())));
                }
            }
        });
        ui.add_space(20.0);
    });
}

fn section_title(ui: &mut egui::Ui, text: &str) {
    ui.horizontal(|ui| {
        ui.label(RichText::new(text).size(18.0).strong().color(theme::TEXTO));
        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
            ui.label(RichText::new("Ver todo").size(12.0).color(theme::LUZ));
        });
    });
    ui.add_space(4.0);
}

fn quick_card(ui: &mut egui::Ui, title: &str, subtitle: &str, icon: &str, actions: &mut Vec<Action>, play: Option<Action>) {
    let size = egui::vec2(232.0, 74.0);
    let (rect, resp) = ui.allocate_exact_size(size, Sense::click());
    {
        let p = ui.painter();
        p.rect_filled(rect, Rounding::same(12.0), theme::SUP);
        p.rect_stroke(rect, Rounding::same(12.0), egui::Stroke::new(1.0_f32, theme::LINEA));
        p.text(rect.left_center() + egui::vec2(16.0, 0.0), egui::Align2::LEFT_CENTER, icon, egui::FontId::proportional(22.0), theme::LUZ);
        p.text(rect.left_center() + egui::vec2(52.0, -10.0), egui::Align2::LEFT_CENTER, title, egui::FontId::proportional(15.0), theme::TEXTO);
        p.text(rect.left_center() + egui::vec2(52.0, 10.0), egui::Align2::LEFT_CENTER, subtitle, egui::FontId::proportional(11.0), theme::TEXTO2);
    }
    if resp.clicked() {
        if let Some(a) = play {
            actions.push(a);
        }
    }
}

fn empty_hint(ui: &mut egui::Ui, title: &str, sub: &str) {
    ui.add_space(6.0);
    ui.label(RichText::new(title).size(15.0).color(theme::TEXTO));
    ui.label(RichText::new(sub).size(12.0).color(theme::TEXTO2));
    ui.add_space(6.0);
}

fn cover_card(ui: &mut egui::Ui, seed: &str, title: &str, sub: &str, size: f32) -> egui::Response {
    let (rect, resp) = ui.allocate_exact_size(egui::vec2(size + 16.0, size + 38.0), Sense::click());
    let p = ui.painter();
    let art = egui::Rect::from_min_size(rect.min, egui::vec2(size, size));
    palette::draw_cover(p, art, seed, theme::card_rounding());
    p.text(egui::pos2(rect.left() + 2.0, art.bottom() + 4.0), egui::Align2::LEFT_TOP, truncate(title, 22), egui::FontId::proportional(13.0), theme::TEXTO);
    p.text(egui::pos2(rect.left() + 2.0, art.bottom() + 20.0), egui::Align2::LEFT_TOP, truncate(sub, 26), egui::FontId::proportional(11.0), theme::TEXTO2);
    ui.add_space(6.0);
    resp
}

fn circle_card(ui: &mut egui::Ui, name: &str, sub: &str, size: f32) -> egui::Response {
    let (rect, resp) = ui.allocate_exact_size(egui::vec2(size + 16.0, size + 34.0), Sense::click());
    {
        let p = ui.painter();
        let pal = palette::colors(name);
        let art = egui::Rect::from_min_size(rect.min, egui::vec2(size, size));
        p.circle_filled(art.center(), size * 0.5, pal[3]);
        p.circle_stroke(art.center(), size * 0.5, egui::Stroke::new(1.0_f32, theme::LINEA));
        p.circle_filled(art.center(), size * 0.34, pal[1].gamma_multiply(0.85));
        p.circle_filled(art.center() + egui::vec2(size * 0.1, -size * 0.08), size * 0.16, pal[0]);
        p.text(egui::pos2(rect.left() + 2.0, art.bottom() + 4.0), egui::Align2::LEFT_TOP, truncate(name, 20), egui::FontId::proportional(13.0), theme::TEXTO);
        p.text(egui::pos2(rect.left() + 2.0, art.bottom() + 19.0), egui::Align2::LEFT_TOP, truncate(sub, 24), egui::FontId::proportional(11.0), theme::TEXTO2);
    }
    ui.add_space(6.0);
    resp
}

fn list_card(ui: &mut egui::Ui, title: &str, sub: &str, tint: Color32, w: f32) -> egui::Response {
    let (rect, resp) = ui.allocate_exact_size(egui::vec2(w, 92.0), Sense::click());
    {
        let p = ui.painter();
        p.rect_filled(rect, Rounding::same(12.0), tint.gamma_multiply(0.6));
        p.rect_stroke(rect, Rounding::same(12.0), egui::Stroke::new(1.0_f32, theme::LINEA));
        p.text(rect.left_top() + egui::vec2(12.0, 12.0), egui::Align2::LEFT_TOP, truncate(title, 22), egui::FontId::proportional(15.0), theme::LUZ_VIVA);
        p.text(rect.left_top() + egui::vec2(12.0, 34.0), egui::Align2::LEFT_TOP, truncate(sub, 28), egui::FontId::proportional(11.0), theme::TEXTO);
    }
    ui.add_space(6.0);
    resp
}

// ------------------------------------------------------------------- library

fn library(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    ui.horizontal(|ui| {
        ui.vertical(|ui| {
            header(ui, "Biblioteca", Some(&format!("{} canciones en tu biblioteca", app.lib.tracks.len())));
        });
        ui.with_layout(egui::Layout::right_to_left(egui::Align::Min), |ui| {
            if ui.button("Ver como cuadrícula").clicked() {
                app.grid = !app.grid;
            }
            if ui.button("Reproducir todo").clicked() {
                let ids = app.visible_ids();
                if !ids.is_empty() {
                    actions.push(Action::PlayFrom(ids, 0));
                }
            }
        });
    });
    ui.horizontal(|ui| {
        for (key, label) in [
            (SortKey::Title, "Título"),
            (SortKey::Artist, "Artista"),
            (SortKey::Album, "Álbum"),
            (SortKey::Recent, "Recientes"),
            (SortKey::Duration, "Duración"),
        ] {
            if ui.selectable_label(app.sort == key, label).clicked() {
                app.sort = key;
            }
        }
    });
    ui.separator();

    let ids = app.visible_ids();
    if ids.is_empty() {
        empty_hint(ui, "Sin canciones en la biblioteca", "Busca mi música para llenar tu biblioteca.");
        return;
    }
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        for (i, id) in ids.iter().enumerate() {
            track_row(app, ui, Some(i + 1), id, actions, None);
        }
    });
}

fn favorites(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    header(ui, "Favoritas", Some("Todo lo que marcaste con corazón"));
    let ids: Vec<String> = app.prefs.liked.iter().filter(|i| app.lib.track(i).is_some()).cloned().collect();
    if ids.is_empty() {
        empty_hint(ui, "Aún no tienes favoritas", "Toca el corazón en cualquier canción.");
        return;
    }
    ui.horizontal(|ui| {
        if ui.button("Reproducir todo").clicked() {
            actions.push(Action::PlayFrom(ids.clone(), 0));
        }
        if ui.button("Aleatorio").clicked() {
            let mut s = ids.clone();
            s.reverse();
            actions.push(Action::PlayFrom(s, 0));
        }
    });
    ui.separator();
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        for (i, id) in ids.iter().enumerate() {
            track_row(app, ui, Some(i + 1), id, actions, None);
        }
    });
}

fn folders(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    header(ui, "Carpetas", Some("Elige al menos una carpeta para ver tu música."));
    let folders = app.lib.folders.clone();
    if folders.is_empty() {
        empty_hint(ui, "No hay nada en esta categoría", "Busca mi música para llenar tu biblioteca.");
        return;
    }
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        for (name, ids) in &folders {
            let mut on = !app.prefs.disabled_folders.iter().any(|d| d == name);
            egui::Frame::none()
                .fill(theme::SUP)
                .rounding(Rounding::same(10.0))
                .inner_margin(egui::Margin::symmetric(12.0, 10.0))
                .show(ui, |ui| {
                    ui.horizontal(|ui| {
                        ui.label(RichText::new(name).size(15.0).strong());
                        ui.label(RichText::new(format!("carpetas · {} canciones", ids.len())).size(11.0).color(theme::TEXTO2));
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if ui.checkbox(&mut on, "Carpetas activas").changed() {
                                if on {
                                    app.prefs.disabled_folders.retain(|d| d != name);
                                } else {
                                    app.prefs.disabled_folders.push(name.clone());
                                }
                                app.prefs.save();
                            }
                            if ui.button("Abrir").clicked() {
                                actions.push(Action::Open(Collection::Folder(name.clone())));
                            }
                        });
                    });
                });
            ui.add_space(6.0);
        }
    });
}

fn playlists(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    ui.horizontal(|ui| {
        ui.vertical(|ui| {
            header(ui, "Listas", Some("Une las canciones de un mismo disco"));
        });
        ui.with_layout(egui::Layout::right_to_left(egui::Align::Min), |ui| {
            if ui.button("Nueva lista").clicked() {
                actions.push(Action::NewPlaylist);
            }
        });
    });
    let lists = app.lib.playlists.clone();
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        ui.horizontal_wrapped(|ui| {
            for l in &lists {
                let tint = palette::from_hex(&l.tint);
                let sub = format!("{} canciones", l.track_ids.len());
                if list_card(ui, &l.title, &sub, tint, 200.0).clicked() {
                    actions.push(Action::Open(Collection::Playlist(l.id.clone())));
                }
            }
        });
    });
}

// -------------------------------------------------------------------- search

fn search(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    header(ui, "Buscar", Some("Encuentra por título, artista, álbum, carpeta o nombre de archivo"));
    ui.horizontal(|ui| {
        ui.add(egui::TextEdit::singleline(&mut app.search).hint_text("Título, artista, álbum, lista o carpeta").desired_width(420.0));
        if ui.button("Borrar búsqueda").clicked() {
            app.search.clear();
        }
    });
    ui.add_space(6.0);
    if app.search.trim().is_empty() {
        ui.label(RichText::new("Búsquedas recientes").size(14.0).color(theme::TEXTO2));
        let recents: Vec<String> = app.prefs.recientes.iter().take(8).cloned().collect();
        ui.horizontal_wrapped(|ui| {
            for id in recents {
                if let Some(t) = app.lib.track(&id) {
                    let title = t.title.clone();
                    if ui.button(title.clone()).clicked() {
                        app.search = title;
                    }
                }
            }
        });
        ui.add_space(8.0);
        ui.label(RichText::new("Buscar con la voz").size(12.0).color(theme::TEXTO2));
        return;
    }
    let ids = app.visible_ids();
    ui.label(RichText::new(format!("{} resultados", ids.len())).size(12.0).color(theme::TEXTO2));
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        for (i, id) in ids.iter().enumerate() {
            track_row(app, ui, Some(i + 1), id, actions, None);
        }
    });
}

// ---------------------------------------------------------------- collection

fn collection(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>, c: Collection) {
    let (title, subtitle, seed, ids, playlist_ctx, tint) = match &c {
        Collection::Album(id) => {
            let a = app.lib.album(id).cloned().unwrap_or_default();
            let artist = app.lib.artist(&a.artist_key).map(|x| x.name.clone()).unwrap_or_else(|| "Álbum desconocido".into());
            let sub = format!("Álbum de {artist} · {} canciones", a.track_ids.len());
            (a.title.clone(), sub, a.title.clone(), a.track_ids.clone(), None, palette::from_hex(&a.tint))
        }
        Collection::Artist(id) => {
            let a = app.lib.artist(id).cloned().unwrap_or_default();
            let sub = format!("{} canciones", a.track_ids.len());
            let tint = palette::colors(&a.name)[1];
            (a.name.clone(), sub, a.name.clone(), a.track_ids.clone(), None, tint)
        }
        Collection::Playlist(id) => {
            let l = app.lib.playlist(id).cloned().unwrap_or_default();
            let ctx = if l.system { None } else { Some(l.id.clone()) };
            (l.title.clone(), l.desc.clone(), l.title.clone(), l.track_ids.clone(), ctx, palette::from_hex(&l.tint))
        }
        Collection::Folder(name) => {
            let ids = app.lib.folders.iter().find(|(f, _)| f == name).map(|(_, i)| i.clone()).unwrap_or_default();
            (name.clone(), format!("{} canciones", ids.len()), name.clone(), ids, None, theme::TINTE_FOLDER)
        }
    };

    egui::Frame::none()
        .fill(theme::SUP)
        .rounding(Rounding::same(14.0))
        .inner_margin(egui::Margin::same(16.0))
        .show(ui, |ui| {
            ui.horizontal(|ui| {
                let (rect, _) = ui.allocate_exact_size(egui::vec2(150.0, 150.0), Sense::hover());
                palette::draw_cover(ui.painter(), rect, &seed, theme::card_rounding());
                ui.add_space(16.0);
                ui.vertical(|ui| {
                    ui.add_space(10.0);
                    ui.label(RichText::new("Colección").size(12.0).color(tint));
                    ui.label(RichText::new(&title).size(30.0).strong().color(theme::LUZ_VIVA));
                    ui.label(RichText::new(&subtitle).size(13.0).color(theme::TEXTO2));
                    ui.add_space(12.0);
                    ui.horizontal(|ui| {
                        if ui.add(egui::Button::new(RichText::new("Reproducir todo").color(theme::SOBRE_LUZ)).fill(theme::LUZ)).clicked() && !ids.is_empty() {
                            actions.push(Action::PlayFrom(ids.clone(), 0));
                        }
                        if ui.button("Aleatorio").clicked() && !ids.is_empty() {
                            let mut s = ids.clone();
                            s.reverse();
                            actions.push(Action::PlayFrom(s, 0));
                        }
                        if ui.button("Añadir a la fila").clicked() {
                            for id in ids.iter() {
                                actions.push(Action::AddQueue(id.clone(), false));
                            }
                        }
                        if let Some(list) = &playlist_ctx {
                            if ui.button("Eliminar lista").clicked() {
                                actions.push(Action::DeletePlaylist(list.clone()));
                            }
                        }
                    });
                });
            });
        });
    ui.add_space(10.0);

    if ids.is_empty() {
        empty_hint(ui, "No hay nada en esta categoría", "Añade canciones a esta lista.");
        return;
    }
    let ctx = playlist_ctx.clone();
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        for (i, id) in ids.iter().enumerate() {
            track_row(app, ui, Some(i + 1), id, actions, ctx.as_deref());
        }
    });
}

// --------------------------------------------------------------- statistics

fn stats(app: &mut App, ui: &mut egui::Ui, actions: &mut Vec<Action>) {
    header(ui, "Estadísticas", Some("Reproducción"));
    let total: u64 = app.prefs.daily.values().sum();
    let sessions = app.prefs.plays.values().sum::<u64>();
    ui.horizontal_wrapped(|ui| {
        stat_card(ui, "Tiempo escuchado", &large_time(total));
        stat_card(ui, "Reproducciones", &format!("{sessions} en total"));
        stat_card(ui, "Canciones", &format!("{} canciones", app.lib.tracks.len()));
        stat_card(ui, "Álbumes", &format!("{} álbumes", app.lib.albums.len()));
    });
    ui.add_space(14.0);
    section_title(ui, "Las que más suenan");
    let mut top: Vec<(String, u64)> = app.prefs.plays.iter().map(|(k, v)| (k.clone(), *v)).collect();
    top.sort_by_key(|(_, v)| std::cmp::Reverse(*v));
    let top: Vec<(String, u64)> = top.into_iter().take(10).filter(|(k, _)| app.lib.track(k).is_some()).collect();
    if top.is_empty() {
        empty_hint(ui, "Sin datos todavía", "Reproduce algo para empezar a ver estadísticas.");
        return;
    }
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        for (i, (id, plays)) in top.iter().enumerate() {
            if app.lib.track(id).is_some() {
                track_row_extra(app, ui, Some(i + 1), id, actions, None, Some(format!("{plays}×")));
            }
        }
    });
}

fn stat_card(ui: &mut egui::Ui, label: &str, value: &str) {
    let (rect, _) = ui.allocate_exact_size(egui::vec2(230.0, 84.0), Sense::hover());
    let p = ui.painter();
    p.rect_filled(rect, Rounding::same(12.0), theme::SUP);
    p.rect_stroke(rect, Rounding::same(12.0), egui::Stroke::new(1.0_f32, theme::LINEA));
    p.text(rect.left_top() + egui::vec2(14.0, 14.0), egui::Align2::LEFT_TOP, label, egui::FontId::proportional(12.0), theme::TEXTO2);
    p.text(rect.left_top() + egui::vec2(14.0, 36.0), egui::Align2::LEFT_TOP, value, egui::FontId::proportional(20.0), theme::LUZ_VIVA);
}

// ----------------------------------------------------------------- settings

fn settings(app: &mut App, ui: &mut egui::Ui) {
    header(ui, "Ajustes", Some("Estela siempre se ve de noche; el tema claro llegará después"));
    egui::ScrollArea::vertical().auto_shrink([false, false]).show(ui, |ui| {
        setting(ui, "Letras automáticas", "Pon un archivo .lrc junto a la canción o elígelo a mano.", &mut app.prefs.lyrics_auto);
        setting(ui, "Reproducción sin cortes", "Seguir con el resto de tu música", &mut app.prefs.gapless);
        ui.separator();
        ui.label(RichText::new("Ecualizador").size(16.0).strong());
        ui.label(RichText::new("Valores de 0 a 100; en la app original se mapean al rango del dispositivo.").size(11.0).color(theme::TEXTO2));
        ui.horizontal(|ui| {
            // Presets from the original `EQ_PRESETS` (Sheets.kt).
            for (name, values) in EQ_PRESETS {
                if ui.small_button(*name).clicked() {
                    app.bases.copy_from_slice(values);
                    app.prefs.eq = app.bases.to_vec();
                    app.prefs.save();
                }
            }
        });
        ui.horizontal(|ui| {
            for i in 0..5 {
                ui.vertical(|ui| {
                    let mut v = app.bases[i] as f32;
                    if ui.add_sized([30.0, 120.0], egui::Slider::new(&mut v, 0.0..=100.0).vertical()).changed() {
                        app.bases[i] = v as u8;
                        app.prefs.eq = app.bases.to_vec();
                        app.prefs.save();
                    }
                    ui.label(RichText::new(["60 Hz", "230 Hz", "910 Hz", "4 kHz", "14 kHz"][i]).size(10.0).color(theme::TEXTO2));
                });
            }
            ui.separator();
            if motion::animated_switch(ui, "Refuerzo de graves", app.bass, &mut app.switch_bass, app.time) {
                app.bass = !app.bass;
                app.prefs.bass = app.bass;
                app.prefs.save();
            }
        });
        ui.separator();
        ui.label(RichText::new("Velocidad de reproducción").size(16.0).strong());
        // `SpeedSheet` (`ui/sheets/Sheets.kt`) offers exactly these five values.
        ui.horizontal(|ui| {
            for v in [0.75f32, 1.0, 1.25, 1.5, 2.0] {
                let selected = (app.player.speed - v).abs() < 0.001;
                let label = if v.fract() == 0.0 {
                    format!("{}×", v as i32)
                } else {
                    format!("{v}×")
                };
                if ui.selectable_label(selected, label).clicked() && !selected {
                    app.player.set_speed(v);
                    app.prefs.speed = v;
                    app.prefs.save();
                }
            }
        });
        ui.separator();
        ui.label(RichText::new("Biblioteca").size(16.0).strong());
        ui.label(
            RichText::new(format!("Carpetas de música · {}", app.lib.root.as_ref().map(|p| p.to_string_lossy().to_string()).unwrap_or_default()))
                .size(12.0)
                .color(theme::TEXTO2),
        );
        ui.horizontal(|ui| {
            if ui.button("Buscar mi música").clicked() {
                app.rescan();
            }
            if ui.button("Carpetas incluidas").clicked() {
                app.show_scan_dialog = true;
            }
        });
        ui.separator();
        ui.label(RichText::new("Mantenimiento").size(16.0).strong());
        ui.horizontal(|ui| {
            if ui.button("Borrar datos").clicked() {
                app.reset_data();
            }
            if ui.button("Borrar cache").clicked() {
                app.clear_cache();
            }
            if ui.button("Descubrir nuevas carpetas").clicked() {
                app.discover_folders();
            }
        });
        ui.label(RichText::new("Borrar datos deja Estela como la primera vez que la abriste.").size(11.0).color(theme::TEXTO2));
        ui.separator();
        ui.label(RichText::new("Portadas y datos leídos de tus archivos de audio").size(11.0).color(theme::TEXTO2));
        ui.label(RichText::new("Estela · Versión 1.1").size(11.0).color(theme::TEXTO2));
        if app.player.audio_ready {
            ui.label(RichText::new("Salida de audio lista").size(11.0).color(theme::LUZ));
        } else {
            ui.label(RichText::new("Sin dispositivo de audio: modo silencioso").size(11.0).color(theme::TEXTO2));
        }
    });
}

fn setting(ui: &mut egui::Ui, title: &str, sub: &str, value: &mut bool) {
    ui.horizontal(|ui| {
        ui.vertical(|ui| {
            ui.label(RichText::new(title).size(14.0));
            if !sub.is_empty() {
                ui.label(RichText::new(sub).size(11.0).color(theme::TEXTO2));
            }
        });
        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
            ui.checkbox(value, "");
        });
    });
    ui.add_space(4.0);
}

// -------------------------------------------------------------- track rows

/// `LikeHeart` + `SparkBurst` from `Motion.kt`: 1→1.45→.9→1 and eight
/// particles on a 30 dp radius, shrinking to 30% over 520 ms.
fn like_button(app: &App, ui: &mut egui::Ui, center: egui::Pos2, id: &str, liked: bool) -> egui::Response {
    let rect = egui::Rect::from_center_size(center, egui::vec2(26.0, 26.0));
    let widget_id = ui.id().with((id, (center.x * 100.0) as i32, (center.y * 100.0) as i32, "♥"));
    let resp = ui.interact(rect, widget_id, Sense::click());
    let p = ui.painter();
    if resp.hovered() {
        p.rect_filled(rect, Rounding::same(6.0), theme::SUP2);
    }

    let age = app.like_bursts.get(id).map(|t| app.time - t).unwrap_or(f64::INFINITY);
    if liked {
        if let Some(progress) = motion::spark_progress(age) {
            let radius = motion::SPARK_RADIUS_DP * progress;
            let particle = motion::SPARK_PARTICLE_DP * (1.0 - motion::SPARK_SHRINK * progress);
            let a = (255.0 * (1.0 - progress).clamp(0.0, 1.0)) as u8;
            let spark = Color32::from_rgba_unmultiplied(theme::LUZ.r(), theme::LUZ.g(), theme::LUZ.b(), a);
            for i in 0..motion::SPARK_COUNT {
                let ang = i as f32 * (std::f32::consts::PI / 4.0);
                let at = egui::pos2(
                    center.x + ang.cos() * radius,
                    center.y + ang.sin() * radius,
                );
                p.circle_filled(at, particle, spark);
            }
        }
    }

    let scale = if liked { motion::like_scale(age) } else { 1.0 };
    p.text(
        center,
        egui::Align2::CENTER_CENTER,
        "♥",
        egui::FontId::proportional(14.0 * scale),
        if liked { theme::LUZ } else { theme::TEXTO2 },
    );
    resp
}

fn glyph_button(ui: &mut egui::Ui, center: egui::Pos2, salt: &str, glyph: &str, active: bool, color: Color32) -> egui::Response {
    let rect = egui::Rect::from_center_size(center, egui::vec2(26.0, 26.0));
    let id = ui.id().with((salt, (center.x * 100.0) as i32, (center.y * 100.0) as i32, glyph));
    let resp = ui.interact(rect, id, Sense::click());
    let p = ui.painter();
    if resp.hovered() {
        p.rect_filled(rect, Rounding::same(6.0), theme::SUP2);
    }
    p.text(rect.center(), egui::Align2::CENTER_CENTER, glyph, egui::FontId::proportional(14.0), if active { theme::LUZ } else { color });
    resp
}

fn track_row(app: &mut App, ui: &mut egui::Ui, index: Option<usize>, id: &str, actions: &mut Vec<Action>, playlist_ctx: Option<&str>) {
    track_row_extra(app, ui, index, id, actions, playlist_ctx, None);
}

fn track_row_extra(
    app: &mut App,
    ui: &mut egui::Ui,
    index: Option<usize>,
    id: &str,
    actions: &mut Vec<Action>,
    playlist_ctx: Option<&str>,
    right_label: Option<String>,
) {
    let Some(track) = app.lib.track(id).cloned() else { return };
    let playing = app.player.current() == Some(id);
    let liked = app.prefs.is_liked(id);
    let selected = app.selected.contains(id);
    let title = app.prefs.title_of(app.lib.track(id).unwrap()).to_string();

    let h = 64.0;
    let (rect, _) = ui.allocate_exact_size(egui::vec2(ui.available_width(), h), Sense::hover());
    let controls_w = 190.0f32;
    let hit = egui::Rect::from_min_max(rect.min, egui::pos2((rect.right() - controls_w).max(rect.left()), rect.bottom()));
    let row = ui.interact(hit, ui.id().with(("row", id)), Sense::click());
    let bg = if selected {
        theme::LUZ.gamma_multiply(0.20)
    } else if playing {
        theme::LUZ.gamma_multiply(0.12)
    } else if row.hovered() {
        theme::SUP
    } else {
        Color32::TRANSPARENT
    };
    {
        let p = ui.painter();
        p.rect_filled(rect, Rounding::same(8.0), bg);
        let cover = egui::Rect::from_min_size(rect.left_top() + egui::vec2(8.0, 10.0), egui::vec2(52.0, 52.0));
        palette::draw_cover(p, cover, &track.album, Rounding::same(14.0));
        p.text(
            rect.left_top() + egui::vec2(70.0, 12.0),
            egui::Align2::LEFT_TOP,
            truncate(&title, 58),
            egui::FontId::proportional(14.0),
            if playing { theme::LUZ_VIVA } else { theme::TEXTO },
        );
        p.text(
            rect.left_top() + egui::vec2(70.0, 32.0),
            egui::Align2::LEFT_TOP,
            truncate(&format!("{} · {} · {}", track.artist, track.album, track.ext), 68),
            egui::FontId::proportional(11.0),
            theme::TEXTO2,
        );
        if let Some(num) = index {
            p.text(
                egui::pos2(rect.right() - 6.0, rect.top() + 8.0),
                egui::Align2::RIGHT_TOP,
                format!("{num}"),
                egui::FontId::proportional(10.0),
                theme::TEXTO2,
            );
        }
    }

    // right-hand controls, laid out from the right edge inwards
    let cy = rect.center().y;
    let mut x = rect.right() - 16.0;
    if let Some(label) = right_label {
        ui.painter().text(egui::pos2(x, cy), egui::Align2::RIGHT_CENTER, label, egui::FontId::proportional(12.0), theme::TEXTO2);
        x -= 40.0;
    } else {
        ui.painter().text(egui::pos2(x, cy), egui::Align2::RIGHT_CENTER, mmss(track.duration_ms as f64), egui::FontId::proportional(12.0), theme::TEXTO2);
        x -= 44.0;
    }
    let more = glyph_button(ui, egui::pos2(x, cy), id, "\u{22EF}", false, theme::TEXTO2);
    x -= 28.0;
    let add = glyph_button(ui, egui::pos2(x, cy), id, "\u{2795}", false, theme::TEXTO);
    x -= 28.0;
    if let Some(list) = playlist_ctx {
        let rm = glyph_button(ui, egui::pos2(x, cy), id, "\u{2715}", false, theme::TEXTO2);
        if rm.clicked() {
            actions.push(Action::RemoveFromPlaylist(list.to_string(), id.to_string()));
        }
        x -= 28.0;
    }
    if playing && app.player.playing {
        let bar_w = 3.0_f32;
        let gap = 2.0_f32;
        let base_x = x - 18.0;
        for i in 0..4 {
            let h = 6.0 + 10.0 * ((app.time * 3.0 + i as f64 * 0.7).sin().abs() as f32);
            let bx = base_x + i as f32 * (bar_w + gap);
            let rect = egui::Rect::from_min_max(egui::pos2(bx, cy - h / 2.0), egui::pos2(bx + bar_w, cy + h / 2.0));
            ui.painter().rect_filled(rect, Rounding::same(1.5), theme::LUZ);
        }
        x -= 20.0;
    }
    let like = like_button(app, ui, egui::pos2(x, cy), id, liked);

    if like.clicked() {
        actions.push(Action::ToggleLike(id.to_string()));
    }
    if add.clicked() {
        actions.push(Action::AddQueue(id.to_string(), true));
    }
    if more.clicked() {
        actions.push(Action::AddQueue(id.to_string(), false));
    }
    if row.clicked() {
        if ui.input(|i| i.modifiers.ctrl) {
            actions.push(Action::ToggleSelect(id.to_string()));
        } else {
            actions.push(Action::PlayTrack(id.to_string()));
        }
    }
    if row.double_clicked() {
        actions.push(Action::PlayTrack(id.to_string()));
    }
}

fn truncate(s: &str, n: usize) -> String {
    if s.chars().count() <= n {
        s.to_string()
    } else {
        let cut: String = s.chars().take(n.saturating_sub(1)).collect();
        format!("{cut}…")
    }
}
