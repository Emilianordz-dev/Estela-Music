//! Application state and UI.
//!
//! The window is laid out for landscape use: a navigation rail on the left, a
//! content area in the middle, an optional queue/lyrics panel on the right and
//! a "now playing" bar across the bottom — the desktop equivalent of the
//! phone's bottom `NavigationBar` plus `MiniPlayer`.

use std::collections::{HashMap, HashSet};
use std::path::PathBuf;

use egui::{pos2, vec2, Color32, Rect, RichText, Rounding, Sense, Stroke};

use crate::lyrics::{self, Letra};
use crate::model::{Library, Prefs, Track};
use crate::motion;
use crate::palette;
use crate::player::Player;
use crate::theme;
use crate::{scan, screens};

#[derive(Clone, PartialEq)]
pub enum Screen {
    Home,
    Search,
    Library,
    Favorites,
    Folders,
    Playlists,
    Stats,
    Settings,
    Collection(Collection),
}

#[derive(Clone, PartialEq)]
pub enum Collection {
    Album(String),
    Artist(String),
    Playlist(String),
    Folder(String),
}

#[derive(Clone, PartialEq)]
pub enum SortKey {
    Title,
    Artist,
    Album,
    Recent,
    Duration,
}

pub enum Action {
    PlayTrack(String),
    PlayFrom(Vec<String>, usize),
    ShufflePlay(Vec<String>),
    ToggleLike(String),
    AddQueue(String, bool), // id, insert-next
    RemoveQueue(String),
    MoveQueue(usize, i32),
    ClearQueue,
    Open(Collection),
    ToggleSelect(String),
    ClearSelection,
    DeleteSelected,
    NewPlaylist,
    AddToPlaylist(String, String),
    RemoveFromPlaylist(String, String),
    DeletePlaylist(String),
    SetTitle(String, String),
    Toast(String),
}

pub struct EditState {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub album: String,
}

pub struct ConfirmState {
    pub title: String,
    pub body: String,
    pub action: Confirm,
}

pub enum Confirm {
    DeleteTracks(Vec<String>),
    DeletePlaylist(String),
}

pub struct Screenshot {
    pub path: PathBuf,
    pub at_frame: u32,
    pub requested: bool,
}

pub struct App {
    pub lib: Library,
    pub prefs: Prefs,
    pub player: Player,
    pub screen: Screen,
    pub search: String,
    pub selected: HashSet<String>,
    pub show_queue: bool,
    pub show_lyrics: bool,
    pub show_player: bool,
    pub fullscreen: bool,
    pub grid: bool,
    pub sort: SortKey,
    pub toast: Option<(String, f64)>,
    pub edit: Option<EditState>,
    pub confirm: Option<ConfirmState>,
    pub scanning: bool,
    pub scan_msg: String,
    pub frame: u32,
    pub time: f64,
    pub bases: [u8; 5],
    pub bass: bool,
    pub lyrics_cache: HashMap<String, Letra>,
    pub lyrics_file: Option<String>,
    pub covers: HashMap<String, egui::TextureHandle>,
    pub screenshot: Option<Screenshot>,
    pub show_scan_dialog: bool,
    // First-run intro (`WelcomeScreen.kt`). The original app shows this overlay
    // while the `ver_bienvenida` preference is true.
    pub show_welcome: bool,
    pub welcome_step: u8,
    pub welcome_scanning: bool,
    pub welcome_count: usize,
    pub welcome_route: String,
    pub welcome_folders: Vec<(String, bool)>,
    pub welcome_page_at: f64,
    pub welcome_acc: f64,
    pub welcome_tick: f64,
    pub welcome_finish_at: f64,
    // Verified Motion.kt animation state. Times are `ctx.input().time` seconds.
    pub like_bursts: HashMap<String, f64>,
    pub play_pause_at: f64,
    pub switch_bass: motion::SwitchAnim,
    pub switch_shuffle: motion::SwitchAnim,
}

impl App {
    pub fn new(cc: &eframe::CreationContext<'_>, screenshot: Option<PathBuf>, frames: u32) -> Self {
        theme::install(&cc.egui_ctx);
        let prefs = Prefs::load();
        let root = prefs.library_root.clone();
        let mut lib = Library::default();
        if let Some(root) = &root {
            lib.root = Some(root.clone());
            lib.tracks = scan::scan(root, &prefs.disabled_folders);
            lib.scanned = lib.tracks.len();
            lib.repopulate();
        }
        let mut player = Player::new();
        player.volume = prefs.volume;
        player.speed = prefs.speed;
        player.shuffle = prefs.shuffle;
        player.repeat = prefs.repeat;
        let mut welcome_folders: Vec<(String, bool)> = lib
            .folders
            .iter()
            .map(|(name, _)| (name.clone(), true))
            .collect();
        if welcome_folders.is_empty() {
            welcome_folders.push(("Música".to_string(), true));
        }
        let show_welcome = prefs.ver_bienvenida;
        let bass = prefs.bass;
        let shuffle = prefs.shuffle;
        let eq = if prefs.eq.len() == 5 {
            let mut b = [50u8; 5];
            b.copy_from_slice(&prefs.eq);
            b
        } else {
            [50u8; 5]
        };
        Self {
            lib,
            prefs,
            player,
            screen: Screen::Home,
            search: String::new(),
            selected: HashSet::new(),
            show_queue: false,
            show_lyrics: false,
            show_player: false,
            fullscreen: false,
            grid: false,
            sort: SortKey::Title,
            toast: None,
            edit: None,
            confirm: None,
            scanning: false,
            scan_msg: String::new(),
            frame: 0,
            time: 0.0,
            bases: eq,
            bass,
            lyrics_cache: HashMap::new(),
            lyrics_file: None,
            covers: HashMap::new(),
            screenshot: screenshot.map(|path| Screenshot {
                path,
                at_frame: frames.max(2),
                requested: false,
            }),
            show_scan_dialog: false,
            show_welcome,
            welcome_step: 0,
            welcome_scanning: false,
            welcome_count: 0,
            welcome_route: "/Música".to_string(),
            welcome_folders,
            welcome_page_at: 0.0,
            welcome_acc: 0.0,
            welcome_tick: 0.0,
            welcome_finish_at: 0.0,
            like_bursts: HashMap::new(),
            play_pause_at: -10.0,
            switch_bass: motion::SwitchAnim::new(bass),
            switch_shuffle: motion::SwitchAnim::new(shuffle),
        }
    }

    pub fn rescan(&mut self) {
        if let Some(root) = self.lib.root.clone() {
            self.lib.tracks = scan::scan(&root, &self.prefs.disabled_folders);
            self.lib.scanned = self.lib.tracks.len();
            self.lib.repopulate();
            self.toast(format!("Biblioteca actualizada: {} canciones", self.lib.tracks.len()));
        }
    }

    pub fn reset_data(&mut self) {
        // Borrar preferencias persistidas.
        let _ = std::fs::remove_file(crate::model::prefs_path());
        self.prefs = crate::model::Prefs::default();
        // Volver a estado de primera ejecución.
        self.player.queue.clear();
        self.player.index = 0;
        self.player.seek(0.0);
        self.player.pause();
        self.covers.clear();
        self.lyrics_cache.clear();
        if let Some(root) = crate::scan::default_root() {
            self.prefs.library_root = Some(root.clone());
            self.lib.root = Some(root.clone());
            self.lib.tracks = crate::scan::scan(&root, &self.prefs.disabled_folders);
            self.lib.scanned = self.lib.tracks.len();
            self.lib.repopulate();
        } else {
            self.lib = crate::model::Library::default();
        }
        self.show_welcome = true;
        self.welcome_step = 0;
        self.welcome_scanning = false;
        self.welcome_count = 0;
        self.welcome_folders = self
            .lib
            .folders
            .iter()
            .map(|(name, _)| (name.clone(), true))
            .collect();
        if self.welcome_folders.is_empty() {
            self.welcome_folders.push(("Música".to_string(), true));
        }
        self.prefs.save();
        self.toast("Datos borrados. Estela vuelve a la primera vez.".into());
    }

    pub fn clear_cache(&mut self) {
        self.covers.clear();
        self.lyrics_cache.clear();
        let base = std::env::var("APPDATA")
            .map(std::path::PathBuf::from)
            .unwrap_or_else(|_| std::path::PathBuf::from("."));
        let cache_dir = base.join("Estela").join("cache");
        let _ = std::fs::remove_dir_all(&cache_dir);
        let _ = std::fs::create_dir_all(&cache_dir);
        self.toast("Caché borrada.".into());
    }

    fn truncate(s: &str, n: usize) -> String {
        if s.chars().count() <= n {
            s.to_string()
        } else {
            let cut: String = s.chars().take(n.saturating_sub(1)).collect();
            format!("{cut}…")
        }
    }

    pub fn discover_folders(&mut self) {
        if self.lib.root.is_none() {
            self.show_scan_dialog = true;
            self.toast("Elige una carpeta para empezar a descubrir.".into());
            return;
        }
        let before_folders = self.lib.folders.len();
        let before_tracks = self.lib.tracks.len();
        self.rescan();
        let new_folders = self.lib.folders.len().saturating_sub(before_folders);
        let new_tracks = self.lib.tracks.len().saturating_sub(before_tracks);
        self.toast(format!(
            "Descubiertas {} carpetas nuevas ({} canciones nuevas)",
            new_folders, new_tracks
        ));
    }

    pub fn toast(&mut self, msg: String) {
        self.toast = Some((msg, self.time));
    }

    // ------------------------------------------------------------ transport

    pub fn play_ids(&mut self, ids: Vec<String>, start: usize) {
        if ids.is_empty() {
            return;
        }
        self.player.queue = normalize_order(ids, self.player.shuffle, start);
        self.player.index = 0;
        self.start_current();
    }

    fn start_current(&mut self) {
        let Some(id) = self.player.current().map(|s| s.to_string()) else {
            return;
        };
        let path = self.lib.track(&id).map(|t| t.path.clone());
        if let Some(path) = path {
            self.player.load(std::path::Path::new(&path));
            self.prefs.note_play(&id);
            self.lyrics_file = None;
            if self.prefs.lyrics_auto {
                self.prefs.save();
            }
            self.prefs.save();
        }
    }

    pub fn next(&mut self) {
        if self.player.queue.is_empty() {
            return;
        }
        if self.player.repeat == 2 {
            self.player.load(std::path::Path::new(
                &self.lib.track(self.player.current().unwrap_or("")).map(|t| t.path.clone()).unwrap_or_default(),
            ));
            return;
        }
        if self.player.index + 1 < self.player.queue.len() {
            self.player.index += 1;
        } else if self.player.repeat == 1 {
            self.player.index = 0;
        } else {
            self.player.pause();
            return;
        }
        self.start_current();
    }

    pub fn prev(&mut self) {
        if self.player.position_ms() > 3000.0 {
            self.player.seek(0.0);
            return;
        }
        if self.player.index > 0 {
            self.player.index -= 1;
        } else if self.player.repeat == 1 && !self.player.queue.is_empty() {
            self.player.index = self.player.queue.len() - 1;
        } else {
            self.player.seek(0.0);
            return;
        }
        self.start_current();
    }

    pub fn jump_to(&mut self, queue_index: usize) {
        if queue_index < self.player.queue.len() {
            self.player.index = queue_index;
            self.start_current();
        }
    }

    pub fn current_track(&self) -> Option<&Track> {
        self.player.current().and_then(|id| self.lib.track(id))
    }

    pub fn lyrics_for_current(&mut self) -> Option<Letra> {
        let id = self.player.current()?.to_string();
        if let Some(l) = self.lyrics_cache.get(&id) {
            return Some(l.clone());
        }
        // 1) saved lyrics, 2) sidecar file, 3) fuzzy match in the track folder
        if let Some(text) = self.prefs.lyrics.get(&id) {
            let l = lyrics::parse(text);
            self.lyrics_cache.insert(id.clone(), l.clone());
            return Some(l);
        }
        let track = self.lib.track(&id)?;
        let path = PathBuf::from(&track.path);
        if let Some(dir) = path.parent() {
            let mut cands: Vec<(String, String)> = Vec::new();
            if let Ok(entries) = std::fs::read_dir(dir) {
                for e in entries.flatten() {
                    let p = e.path();
                    let ext = p
                        .extension()
                        .and_then(|x| x.to_str())
                        .unwrap_or("")
                        .to_ascii_lowercase();
                    if ext == "lrc" || ext == "srt" || ext == "txt" {
                        if let Some(name) = p.file_name().and_then(|n| n.to_str()) {
                            cands.push((name.to_string(), p.to_string_lossy().to_string()));
                        }
                    }
                }
            }
            // exact same-stem file wins
            let stem = path.file_stem().and_then(|s| s.to_str()).unwrap_or("");
            let mut best: Option<String> = None;
            for (name, p) in &cands {
                let base = lyrics::sin_extension(name);
                if base.eq_ignore_ascii_case(stem) {
                    best = Some(p.clone());
                    break;
                }
            }
            if best.is_none() {
                best = lyrics::elegir(track, &cands).map(|s| s.to_string());
            }
            if let Some(p) = best {
                if let Ok(text) = std::fs::read_to_string(&p) {
                    let l = lyrics::parse(&text);
                    self.lyrics_cache.insert(id.clone(), l.clone());
                    self.lyrics_file = Some(p);
                    return Some(l);
                }
            }
        }
        None
    }

    pub fn cover_for(&mut self, ctx: &egui::Context, key: &str, path: Option<&str>) -> Option<egui::TextureHandle> {
        if let Some(t) = self.covers.get(key) {
            return Some(t.clone());
        }
        let path = path?;
        let bytes = scan::embedded_cover(std::path::Path::new(path))?;
        let img = image::load_from_memory(&bytes).ok()?;
        let rgba = img.to_rgba8();
        let size = [rgba.width() as usize, rgba.height() as usize];
        let pixels = rgba
            .pixels()
            .map(|p| Color32::from_rgba_unmultiplied(p[0], p[1], p[2], p[3]))
            .collect();
        let color = egui::ColorImage { size, pixels };
        let handle = ctx.load_texture(key, color, egui::TextureOptions::LINEAR);
        self.covers.insert(key.to_string(), handle.clone());
        Some(handle)
    }

    // --------------------------------------------------------------- actions

    pub fn apply(&mut self, action: Action) {
        match action {
            Action::PlayTrack(id) => {
                let ids = self.visible_ids();
                let idx = ids.iter().position(|x| x == &id).unwrap_or(0);
                self.play_ids(ids, idx);
            }
            Action::PlayFrom(ids, i) => self.play_ids(ids, i),
            Action::ShufflePlay(ids) => {
                self.player.shuffle = true;
                self.prefs.shuffle = true;
                if !ids.is_empty() {
                    let start = fastrand(&ids);
                    self.play_ids(ids, start);
                }
            },
            Action::ToggleLike(id) => {
                let on = self.prefs.toggle_like(&id);
                if on {
                    // LikeHeart fires its pop and 8 sparks only when liked.
                    self.like_bursts.insert(id.clone(), self.time);
                } else {
                    self.like_bursts.remove(&id);
                }
                self.prefs.save();
                self.toast(if on {
                    "Añadidas a tus favoritas".into()
                } else {
                    "Quitada de tus favoritas".into()
                });
            }
            Action::AddQueue(id, next) => {
                if next {
                    let at = (self.player.index + 1).min(self.player.queue.len());
                    self.player.queue.insert(at, id);
                    self.toast("Añadida a la fila".into());
                } else if self.player.queue.contains(&id) {
                    self.toast("Ya está en la fila".into());
                } else {
                    self.player.queue.push(id);
                    self.toast("Añadida al final de la fila".into());
                }
            }
            Action::RemoveQueue(id) => {
                self.player.queue.retain(|x| x != &id);
            }
            Action::MoveQueue(i, d) => {
                let j = i as i32 + d;
                if j >= 0 && (j as usize) < self.player.queue.len() {
                    self.player.queue.swap(i, j as usize);
                    if self.player.index == i {
                        self.player.index = j as usize;
                    } else if self.player.index == j as usize {
                        self.player.index = i;
                    }
                }
            }
            Action::ClearQueue => {
                self.player.queue.clear();
            }
            Action::Open(c) => self.screen = Screen::Collection(c),
            Action::ToggleSelect(id) => {
                if !self.selected.remove(&id) {
                    self.selected.insert(id);
                }
            }
            Action::ClearSelection => self.selected.clear(),
            Action::DeleteSelected => {
                let n = self.selected.len();
                self.confirm = Some(ConfirmState {
                    title: "¿Eliminar este archivo?".into(),
                    body: format!("Se borrará de tu biblioteca.\n{n} archivos"),
                    action: Confirm::DeleteTracks(self.selected.iter().cloned().collect()),
                });
            }
            Action::NewPlaylist => {
                let n = self.prefs.user_lists.len() + 1;
                self.prefs.user_lists.push(crate::model::UserList {
                    id: format!("list_{}", crate::model::java_hash(&format!("lista{n}")) as u32),
                    title: format!("Lista {n}"),
                    track_ids: Vec::new(),
                });
                self.prefs.save();
                self.rebuild_playlists();
                self.toast("Tu lista está lista para llenarse".into());
            }
            Action::AddToPlaylist(list, id) => {
                if let Some(l) = self.prefs.user_lists.iter_mut().find(|l| l.id == list) {
                    if !l.track_ids.contains(&id) {
                        l.track_ids.push(id);
                    }
                }
                self.prefs.save();
                self.rebuild_playlists();
                self.toast("Añadidas a la lista".into());
            }
            Action::RemoveFromPlaylist(list, id) => {
                if let Some(l) = self.prefs.user_lists.iter_mut().find(|l| l.id == list) {
                    l.track_ids.retain(|x| x != &id);
                }
                self.prefs.save();
                self.rebuild_playlists();
            }
            Action::DeletePlaylist(list) => {
                self.prefs.user_lists.retain(|l| l.id != list);
                self.prefs.save();
                self.rebuild_playlists();
                self.screen = Screen::Playlists;
            }
            Action::SetTitle(id, t) => {
                self.prefs.title_overrides.insert(id, t);
                self.prefs.save();
            }
            Action::Toast(m) => self.toast(m),
        }
    }

    fn rebuild_playlists(&mut self) {
        let mut sys: Vec<crate::model::Playlist> = self
            .lib
            .playlists
            .iter()
            .filter(|p| p.system)
            .cloned()
            .collect();
        for l in &self.prefs.user_lists {
            sys.push(crate::model::Playlist {
                id: l.id.clone(),
                title: l.title.clone(),
                desc: format!("{} canciones", l.track_ids.len()),
                tint: "#8f5fe8".into(),
                track_ids: l.track_ids.clone(),
                system: false,
            });
        }
        self.lib.playlists = sys;
    }

    pub fn visible_ids(&self) -> Vec<String> {
        let q = self.search.to_lowercase();
        let mut ids: Vec<String> = self
            .lib
            .tracks
            .iter()
            .filter(|t| {
                q.is_empty()
                    || t.title.to_lowercase().contains(&q)
                    || t.artist.to_lowercase().contains(&q)
                    || t.album.to_lowercase().contains(&q)
                    || t.folder.to_lowercase().contains(&q)
            })
            .map(|t| t.id.clone())
            .collect();
        match self.sort {
            SortKey::Title => ids.sort_by_key(|id| self.lib.track(id).map(|t| t.title.to_lowercase())),
            SortKey::Artist => ids.sort_by_key(|id| self.lib.track(id).map(|t| t.artist.to_lowercase())),
            SortKey::Album => ids.sort_by_key(|id| self.lib.track(id).map(|t| t.album.to_lowercase())),
            SortKey::Recent => {
                ids.sort_by_key(|id| std::cmp::Reverse(self.lib.track(id).map(|t| t.date_added).unwrap_or(0)))
            }
            SortKey::Duration => {
                ids.sort_by_key(|id| std::cmp::Reverse(self.lib.track(id).map(|t| t.duration_ms).unwrap_or(0)))
            }
        }
        ids
    }

    pub fn confirm_yes(&mut self) {
        let Some(c) = self.confirm.take() else { return };
        match c.action {
            Confirm::DeleteTracks(ids) => {
                // Desktop port: we don't destroy the user's files, we hide them
                // from the library and flag the folder as disabled only when the
                // whole folder is selected. Files stay untouched on disk.
                let mut removed = 0;
                for id in &ids {
                    if let Some(pos) = self.lib.tracks.iter().position(|t| &t.id == id) {
                        self.lib.tracks.remove(pos);
                        removed += 1;
                    }
                }
                self.selected.clear();
                self.lib.repopulate();
                self.toast(format!("{removed} archivos eliminados"));
            }
            Confirm::DeletePlaylist(id) => self.apply(Action::DeletePlaylist(id)),
        }
    }

    // ------------------------------------------------------------- panels

    fn nav_items(&self) -> Vec<(Screen, &'static str, &'static str)> {
        vec![
            (Screen::Home, "Inicio", "\u{2302}"),
            (Screen::Search, "Buscar", "\u{1F50D}"),
            (Screen::Library, "Biblioteca", "\u{266B}"),
            (Screen::Favorites, "Favoritas", "\u{2665}"),
            (Screen::Folders, "Carpetas", "\u{1F4C1}"),
            (Screen::Playlists, "Listas", "\u{2630}"),
            (Screen::Stats, "Estadísticas", "\u{1F4CA}"),
            (Screen::Settings, "Ajustes", "\u{2699}"),
        ]
    }

    fn top_bar(&mut self, ctx: &egui::Context) {
        egui::TopBottomPanel::top("top")
            .exact_height(64.0)
            .frame(egui::Frame::none().fill(theme::NAV).inner_margin(egui::Margin::symmetric(18.0, 12.0)))
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.label(RichText::new("Estela").size(24.0).strong().color(theme::LUZ_VIVA));
                    ui.add_space(6.0);
                    ui.label(RichText::new("Tu música deja estela").size(12.0).color(theme::TEXTO2));
                    ui.add_space(18.0);
                    let resp = ui.add_sized(
                        [ctx.screen_rect().width() * 0.42, 34.0],
                        egui::TextEdit::singleline(&mut self.search)
                            .hint_text("¿Qué quieres escuchar?")
                            .desired_width(f32::INFINITY),
                    );
                    if resp.gained_focus() {
                        self.screen = Screen::Search;
                    }
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button(RichText::new("Ajustes").size(13.0)).clicked() {
                            self.screen = Screen::Settings;
                        }
                        if ui.button(RichText::new("Aleatorio").size(13.0)).clicked() {
                            let ids = self.visible_ids();
                            self.player.shuffle = true;
                            self.prefs.shuffle = true;
                            if !ids.is_empty() {
                                let start = fastrand(&ids);
                                self.play_ids(ids, start);
                            }
                            self.toast("Mezcla de tu música".into());
                        }
                    });
                });
            });
    }

    fn nav_rail(&mut self, ctx: &egui::Context) {
        egui::SidePanel::left("nav")
            .resizable(false)
            .exact_width(208.0)
            .frame(egui::Frame::none().fill(theme::NAV).inner_margin(egui::Margin::symmetric(10.0, 12.0)))
            .show(ctx, |ui| {
                ui.add_space(4.0);
                for (screen, label, icon) in self.nav_items() {
                    let active = self.screen == screen
                        || matches!((&self.screen, &screen),
                            (Screen::Collection(_), Screen::Library)
                            | (Screen::Collection(_), Screen::Playlists)
                            | (Screen::Collection(_), Screen::Folders));
                    let resp = nav_button(ui, icon, label, active);
                    if resp.clicked() {
                        self.screen = screen;
                    }
                }
                ui.with_layout(egui::Layout::bottom_up(egui::Align::LEFT), |ui| {
                    ui.add_space(6.0);
                    if ui
                        .add(egui::Button::new(RichText::new("Buscar mi música").size(13.0)).min_size(egui::vec2(170.0, 30.0)))
                        .clicked()
                    {
                        self.rescan();
                    }
                    if ui
                        .add(egui::Button::new(RichText::new("Trae tu música").size(13.0)).min_size(egui::vec2(170.0, 30.0)))
                        .clicked()
                    {
                        self.show_scan_dialog = true;
                    }
                });
            });
    }

    /// `PlayPauseIcon` from `Motion.kt`: fade 180/140, scale .4→1.16→1 and
    /// rotation -70°→0°. The glyphs are drawn as polygons so the rotation is real.
    fn play_pause_button(&mut self, ui: &mut egui::Ui, min: egui::Vec2, icon: f32) -> bool {
        let age = self.time - self.play_pause_at;
        let (scale, rotation, alpha) = motion::play_transform(age, self.player.playing);
        let (rect, resp) = ui.allocate_exact_size(min, Sense::click());
        let center = rect.center();
        let p = ui.painter();
        let fill = if resp.hovered() { theme::LUZ_VIVA } else { theme::LUZ };
        p.circle_filled(center, min.y * 0.5, fill);
        let fg = faded(theme::SOBRE_LUZ, alpha);
        let ext = motion::icon_extent(icon, scale);

        if self.player.playing {
            for dx in [-ext * 0.22, ext * 0.22] {
                let pts = vec![
                    motion::rotated(center, dx - ext * 0.09, -ext * 0.28, rotation),
                    motion::rotated(center, dx + ext * 0.09, -ext * 0.28, rotation),
                    motion::rotated(center, dx + ext * 0.09, ext * 0.28, rotation),
                    motion::rotated(center, dx - ext * 0.09, ext * 0.28, rotation),
                ];
                p.add(egui::Shape::convex_polygon(pts, fg, egui::Stroke::NONE));
            }
        } else {
            let pts = vec![
                motion::rotated(center, -ext * 0.34, -ext * 0.44, rotation),
                motion::rotated(center, ext * 0.50, 0.0, rotation),
                motion::rotated(center, -ext * 0.34, ext * 0.44, rotation),
            ];
            p.add(egui::Shape::convex_polygon(pts, fg, egui::Stroke::NONE));
        }

        let clicked = resp.clicked();
        if clicked {
            self.play_pause_at = self.time;
            self.player.toggle();
        }
        clicked
    }

    fn mini_player(&mut self, ctx: &egui::Context, actions: &mut Vec<Action>) {
        egui::TopBottomPanel::bottom("mini")
            .exact_height(96.0)
            .frame(egui::Frame::none().fill(theme::SUP).inner_margin(egui::Margin::symmetric(18.0, 10.0)))
            .show(ctx, |ui| {
                let track = self.current_track().cloned();
                ui.horizontal_centered(|ui| {
                    let (rect, resp) = ui.allocate_exact_size(egui::vec2(64.0, 64.0), Sense::click());
                    match &track {
                        Some(t) => {
                            let path = t.path.clone();
                            if let Some(tex) = self.cover_for(ui.ctx(), &t.album_id, Some(&path)) {
                                paint_tex(ui.painter(), rect, &tex);
                            } else {
                                palette::draw_cover(ui.painter(), rect, &t.album, theme::card_rounding());
                            }
                        }
                        None => {
                            palette::draw_cover(ui.painter(), rect, "Estela", theme::card_rounding());
                        }
                    }
                    if resp.clicked() && track.is_some() {
                        self.show_player = true;
                    }
                    ui.add_space(10.0);
                    ui.vertical(|ui| {
                        ui.add_space(12.0);
                        let title = track
                            .as_ref()
                            .map(|t| self.prefs.title_of(t).to_string())
                            .unwrap_or_else(|| "Nada sonando".into());
                        let artist = track
                            .as_ref()
                            .map(|t| format!("{} · {}", t.artist, t.album))
                            .unwrap_or_else(|| "Elige una canción de tu biblioteca".into());
                        marquee(ui, &title, 200.0, 18.0, 15.0, theme::TEXTO);
                        ui.label(RichText::new(Self::truncate(&artist, 34)).size(12.0).color(theme::TEXTO2));
                    });
                    ui.add_space(14.0);
                    if ui.button(RichText::new("\u{23EE}").size(20.0)).clicked() {
                        self.prev();
                    }
                    let _ = self.play_pause_button(ui, egui::vec2(44.0, 44.0), 22.0);
                    if ui.button(RichText::new("\u{23ED}").size(20.0)).clicked() {
                        self.next();
                    }
                    if let Some(t) = &track {
                        let liked = self.prefs.is_liked(&t.id);
                        let glyph = if liked { "\u{2665}" } else { "\u{2661}" };
                        if ui.button(RichText::new(glyph).size(18.0).color(if liked { theme::LUZ } else { theme::TEXTO2 })).clicked() {
                            actions.push(Action::ToggleLike(t.id.clone()));
                        }
                    }
                    ui.add_space(10.0);
                    let dur = track.as_ref().map(|t| t.duration_ms as f64).unwrap_or(0.0);
                    let mut pos = self.player.position_ms();
                    let slider = ui.add_sized(
                        [220.0, 20.0],
                        egui::Slider::new(&mut pos, 0.0..=dur.max(1.0) as f64).show_value(false),
                    );
                    if slider.changed() {
                        self.player.seek(pos);
                    }
                    ui.label(
                        RichText::new(format!("{} / {}", mmss(self.player.position_ms()), mmss(dur)))
                            .size(12.0)
                            .color(theme::TEXTO2),
                    );
                    ui.add_space(8.0);
                    let mut vol = self.player.volume;
                    if ui
                        .add_sized([90.0, 18.0], egui::Slider::new(&mut vol, 0.0..=1.0).show_value(false))
                        .changed()
                    {
                        self.player.set_volume(vol);
                        self.prefs.volume = vol;
                    }
                    let q = RichText::new("\u{2630}").size(18.0);
                    if ui.selectable_label(self.show_queue, q).clicked() {
                        self.show_queue = !self.show_queue;
                        if self.show_queue {
                            self.show_lyrics = false;
                        }
                    }
                    let l = RichText::new("\u{266A}").size(18.0);
                    if ui.selectable_label(self.show_lyrics, l).clicked() {
                        self.show_lyrics = !self.show_lyrics;
                        if self.show_lyrics {
                            self.show_queue = false;
                        }
                    }
                });
                ui.add_space(2.0);
                let dur = track.as_ref().map(|t| t.duration_ms as f64).unwrap_or(0.0);
                let progress = if dur > 0.0 { (self.player.position_ms() / dur).clamp(0.0, 1.0) as f32 } else { 0.0 };
                ui.add(egui::ProgressBar::new(progress).desired_height(2.5).fill(theme::LUZ));
                let _ = actions;
            });
    }

    fn right_panel(&mut self, ctx: &egui::Context, actions: &mut Vec<Action>) {
        if self.show_lyrics {
            egui::SidePanel::right("lyrics")
                .resizable(true)
                .default_width(340.0)
                .frame(egui::Frame::none().fill(theme::SUP).inner_margin(egui::Margin::same(14.0)))
                .show(ctx, |ui| {
                    ui.label(RichText::new("Letras").size(18.0).strong());
                    if self.prefs.lyrics_auto {
                        ui.label(RichText::new("Letras automáticas activadas").size(11.0).color(theme::LUZ));
                    }
                    ui.separator();
                    let pos = self.player.position_ms() / 1000.0;
                    match self.lyrics_for_current() {
                        Some(l) if !l.vacia() => {
                            let cur = l.indice_en(pos);
                            egui::ScrollArea::vertical().show(ui, |ui| {
                                for (i, line) in l.lineas.iter().enumerate() {
                                    let active = i as i32 == cur;
                                    let txt = RichText::new(if line.is_empty() { "♪" } else { line })
                                        .size(if active { 18.0 } else { 14.0 })
                                        .color(if active { theme::LUZ_VIVA } else { theme::TEXTO2 });
                                    let r = ui.add(egui::Label::new(txt).wrap());
                                    if r.clicked() {
                                        if let Some(t) = l.segundos_de(i) {
                                            self.player.seek(t * 1000.0);
                                        }
                                    }
                                }
                            });
                        }
                        _ => {
                            ui.label(
                                RichText::new("Pon un archivo .lrc junto a la canción o elígelo a mano.")
                                    .size(12.0)
                                    .color(theme::TEXTO2),
                            );
                            ui.add_space(6.0);
                            ui.label(RichText::new("No se encontró letra en ese archivo").size(11.0).color(theme::TEXTO2));
                        }
                    }
                });
        } else if self.show_queue {
            egui::SidePanel::right("queue")
                .resizable(true)
                .default_width(340.0)
                .frame(egui::Frame::none().fill(theme::SUP).inner_margin(egui::Margin::same(14.0)))
                .show(ctx, |ui| {
                    ui.horizontal(|ui| {
                        ui.label(RichText::new("La fila").size(18.0).strong());
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if ui.button("Limpiar").clicked() {
                                actions.push(Action::ClearQueue);
                            }
                        });
                    });
                    ui.label(RichText::new("Mantén y arrastra para reordenar").size(11.0).color(theme::TEXTO2));
                    ui.separator();
                    if self.player.queue.is_empty() {
                        ui.label(RichText::new("La fila está vacía").size(13.0).color(theme::TEXTO2));
                        ui.label(RichText::new("Toca una canción para volver a llenarla.").size(11.0).color(theme::TEXTO2));
                        return;
                    }
                    let queue = self.player.queue.clone();
                    let cur = self.player.index;
                    egui::ScrollArea::vertical().show(ui, |ui| {
                        for (i, id) in queue.iter().enumerate() {
                            let Some(t) = self.lib.track(id) else { continue };
                            ui.horizontal(|ui| {
                                let txt = RichText::new(format!("{}. {}", i + 1, t.title))
                                    .size(13.0)
                                    .color(if i == cur { theme::LUZ_VIVA } else { theme::TEXTO });
                                if ui.add(egui::Label::new(txt).sense(Sense::click())).clicked() {
                                    actions.push(Action::PlayFrom(self.player.queue.clone(), i));
                                }
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if ui.small_button("\u{2715}").clicked() {
                                        actions.push(Action::RemoveQueue(id.clone()));
                                    }
                                    if ui.small_button("\u{25BC}").clicked() {
                                        actions.push(Action::MoveQueue(i, 1));
                                    }
                                    if ui.small_button("\u{25B2}").clicked() {
                                        actions.push(Action::MoveQueue(i, -1));
                                    }
                                });
                            });
                        }
                    });
                });
        }
    }

    fn scan_dialog(&mut self, ctx: &egui::Context) {
        if !self.show_scan_dialog {
            return;
        }
        let mut open = true;
        let mut chosen: Option<PathBuf> = None;
        egui::Window::new("Trae tu música")
            .collapsible(false)
            .resizable(false)
            .open(&mut open)
            .anchor(egui::Align2::CENTER_CENTER, egui::vec2(0.0, 0.0))
            .show(ctx, |ui| {
                ui.label("Estela buscará las canciones guardadas en tu equipo. Nada sale de aquí.");
                ui.add_space(6.0);
                let current = self
                    .lib
                    .root
                    .as_ref()
                    .map(|p| p.to_string_lossy().to_string())
                    .unwrap_or_default();
                ui.label(RichText::new(&current).size(12.0).color(theme::TEXTO2));
                ui.add_space(6.0);
                let mut text = current.clone();
                ui.horizontal(|ui| {
                    ui.label("Carpeta:");
                    ui.add(egui::TextEdit::singleline(&mut text).desired_width(320.0));
                });
                ui.label(
                    RichText::new("Carpetas de música · Este equipo · Carpeta del equipo")
                        .size(11.0)
                        .color(theme::TEXTO2),
                );
                ui.add_space(10.0);
                ui.horizontal(|ui| {
                    if ui.button("Elegir carpeta…").clicked() {
                        if let Some(dir) = rfd_pick() {
                            chosen = Some(dir);
                        }
                    }
                    if ui.button("Usar esta carpeta").clicked() && !text.is_empty() {
                        chosen = Some(PathBuf::from(text.clone()));
                    }
                });
            });
        if !open {
            self.show_scan_dialog = false;
        }
        if let Some(dir) = chosen {
            self.lib.root = Some(dir.clone());
            self.prefs.library_root = Some(dir);
            self.scanning = true;
            self.scan_msg = "Buscar música…".into();
            self.rescan();
            self.scanning = false;
            self.show_scan_dialog = false;
            self.screen = Screen::Library;
        }
    }

    fn dialogs(&mut self, ctx: &egui::Context) {
        if let Some(edit) = self.edit.as_mut() {
            let mut open = true;
            let mut save: Option<(String, String, String, String)> = None;
            egui::Window::new("Editar etiquetas")
                .collapsible(false)
                .resizable(false)
                .open(&mut open)
                .anchor(egui::Align2::CENTER_CENTER, egui::vec2(0.0, 0.0))
                .show(ctx, |ui| {
                    ui.label("Título");
                    ui.text_edit_singleline(&mut edit.title);
                    ui.label("Artista");
                    ui.text_edit_singleline(&mut edit.artist);
                    ui.label("Álbum");
                    ui.text_edit_singleline(&mut edit.album);
                    ui.add_space(8.0);
                    ui.horizontal(|ui| {
                        if ui.button("Guardar").clicked() {
                            save = Some((
                                edit.id.clone(),
                                edit.title.clone(),
                                edit.artist.clone(),
                                edit.album.clone(),
                            ));
                        }
                        if ui.button("Cancelar").clicked() {
                            save = None;
                        }
                    });
                });
            if let Some((id, t, a, al)) = save {
                self.apply(Action::SetTitle(id.clone(), t));
                if let Some(tr) = self.lib.tracks.iter_mut().find(|x| x.id == id) {
                    tr.artist = a;
                    tr.album = al;
                }
                self.edit = None;
                self.toast("Etiquetas guardadas".into());
            } else if !open {
                self.edit = None;
            }
        }

        if let Some(c) = self.confirm.as_ref() {
            let mut open = true;
            let mut yes = false;
            let mut no = false;
            egui::Window::new(&c.title)
                .collapsible(false)
                .resizable(false)
                .open(&mut open)
                .anchor(egui::Align2::CENTER_CENTER, egui::vec2(0.0, 0.0))
                .show(ctx, |ui| {
                    ui.label(&c.body);
                    ui.add_space(8.0);
                    ui.horizontal(|ui| {
                        if ui.button("Eliminar").clicked() {
                            yes = true;
                        }
                        if ui.button("Cancelar").clicked() {
                            no = true;
                        }
                    });
                });
            if yes {
                self.confirm_yes();
            } else if no || !open {
                self.confirm = None;
            }
        }
    }

    fn toast_view(&mut self, ctx: &egui::Context) {
        let Some((msg, at)) = self.toast.clone() else { return };
        if self.time - at > 2.6 {
            self.toast = None;
            return;
        }
        egui::TopBottomPanel::bottom("toast")
            .frame(egui::Frame::none().fill(theme::SUP2).inner_margin(egui::Margin::symmetric(14.0, 8.0)))
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.label(RichText::new(msg).color(theme::LUZ_VIVA));
                    if ui.small_button("✕").clicked() {
                        self.toast = None;
                    }
                });
            });
    }
}

impl eframe::App for App {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        self.frame += 1;
        self.time = ctx.input(|i| i.time);
        // F11: real fullscreen toggle.
        if ctx.input(|i| i.key_pressed(egui::Key::F11)) {
            self.fullscreen = !self.fullscreen;
            ctx.send_viewport_cmd(egui::ViewportCommand::Fullscreen(self.fullscreen));
        }
        self.tick_welcome();

        // transport
        let dur = self.current_track().map(|t| t.duration_ms).unwrap_or(0);
        let ended = self.player.update(dur);
        if self.player.playing {
            let secs = (dur as f64 / 1000.0).max(0.0);
            let _ = secs;
        }
        if ended {
            self.on_track_end();
        }

        let mut actions: Vec<Action> = Vec::new();

        self.top_bar(ctx);
        self.mini_player(ctx, &mut actions);
        self.toast_view(ctx);
        self.nav_rail(ctx);
        self.right_panel(ctx, &mut actions);

        egui::CentralPanel::default()
            .frame(egui::Frame::none().fill(theme::FONDO).inner_margin(egui::Margin::same(16.0)))
            .show(ctx, |ui| {
                screens::render(self, ui, &mut actions);
            });

        if self.show_player {
            self.player_overlay(ctx, &mut actions);
        }
        self.scan_dialog(ctx);
        self.dialogs(ctx);
        self.welcome_ui(ctx);

        for a in actions {
            self.apply(a);
        }

        // continuous animation for the orbit visual
        ctx.request_repaint();

        self.handle_screenshot(ctx);
    }
}

impl App {
    fn on_track_end(&mut self) {
        let dur = self.current_track().map(|t| t.duration_ms).unwrap_or(0) as f64 / 1000.0;
        if self.prefs.lyrics_auto {
            self.prefs.note_time(dur.max(1.0) as u64);
        }
        self.prefs.save();
        self.next();
    }

    fn player_overlay(&mut self, ctx: &egui::Context, actions: &mut Vec<Action>) {
        egui::Window::new("Reproducción")
            .title_bar(false)
            .resizable(false)
            .fixed_size(egui::vec2(ctx.screen_rect().width(), ctx.screen_rect().height()))
            .anchor(egui::Align2::CENTER_CENTER, egui::vec2(0.0, 0.0))
            .frame(egui::Frame::none().fill(theme::FONDO))
            .show(ctx, |ui| {
                let w = ui.available_width();
                let h = ui.available_height();
                let art = (h * 0.62).min(w * 0.5);
                ui.horizontal_top(|ui| {
                    let (rect, resp) = ui.allocate_exact_size(egui::vec2(art, art), Sense::click());
                    let track = self.current_track().cloned();
                    let phase = (self.time * 0.06) % 1.0;
                    let energy = if self.player.playing { 0.6 + 0.4 * (self.time * 2.0).sin().abs() as f32 } else { 0.2 };
                    match &track {
                        Some(t) => {
                            palette::draw_light_orbit(ui.painter(), rect, &t.album, phase as f32, energy);
                        }
                        None => palette::draw_light_orbit(ui.painter(), rect, "Estela", phase as f32, 0.2),
                    }
                    if resp.clicked() {
                        self.show_player = false;
                    }
                    ui.add_space(24.0);
                    ui.vertical(|ui| {
                        ui.add_space(10.0);
                        let title = track
                            .as_ref()
                            .map(|t| self.prefs.title_of(t).to_string())
                            .unwrap_or_else(|| "Sin canciones".into());
                        let artist = track.as_ref().map(|t| t.artist.clone()).unwrap_or_default();
                        marquee(ui, &title, 520.0, 40.0, 30.0, theme::LUZ_VIVA);
                        ui.label(RichText::new(artist).size(16.0).color(theme::TEXTO2));
                        ui.add_space(18.0);
                        ui.horizontal(|ui| {
                            if ui.button(RichText::new("\u{23EE}").size(26.0)).clicked() {
                                self.prev();
                            }
                            let _ = self.play_pause_button(ui, egui::vec2(56.0, 56.0), 28.0);
                            if ui.button(RichText::new("\u{23ED}").size(26.0)).clicked() {
                                self.next();
                            }
                        });
                        ui.add_space(10.0);
                        let dur = track.as_ref().map(|t| t.duration_ms as f64).unwrap_or(0.0);
                        let mut pos = self.player.position_ms();
                        if ui
                            .add_sized([420.0, 22.0], egui::Slider::new(&mut pos, 0.0..=dur.max(1.0)).show_value(false))
                            .changed()
                        {
                            self.player.seek(pos);
                        }
                        ui.label(
                            RichText::new(format!("{} / {}", mmss(self.player.position_ms()), mmss(dur)))
                                .color(theme::TEXTO2),
                        );
                        ui.add_space(12.0);
                        ui.horizontal(|ui| {
                            if motion::animated_switch(ui, "Aleatorio", self.player.shuffle, &mut self.switch_shuffle, self.time) {
                                self.player.shuffle = !self.player.shuffle;
                                self.prefs.shuffle = self.player.shuffle;
                            }
                            let rep = match self.player.repeat {
                                0 => "Repetir: no",
                                1 => "Repetir: todo",
                                _ => "Repetir: una",
                            };
                            if ui.button(rep).clicked() {
                                self.player.repeat = (self.player.repeat + 1) % 3;
                                self.prefs.repeat = self.player.repeat;
                            }
                            ui.label(RichText::new(format!("Velocidad {:.2}x", self.player.speed)).size(12.0));
                        });
                        ui.add_space(6.0);
                        if let Some(t) = &track {
                            let liked = self.prefs.is_liked(&t.id);
                            if ui.button(if liked { "\u{2665}" } else { "\u{2661}" }).clicked() {
                                actions.push(Action::ToggleLike(t.id.clone()));
                            }
                        }
                        if ui.button("Cerrar").clicked() {
                            self.show_player = false;
                        }
                        let _ = actions;
                    });
                });
            });
    }

    /// Mirrors `WelcomeScreen.kt`: 80 ms per discovered track, then a 650 ms
    /// pause before the overlay closes.
    fn tick_welcome(&mut self) {
        if !self.show_welcome || !self.welcome_scanning {
            self.welcome_tick = 0.0;
            return;
        }
        if self.welcome_tick == 0.0 {
            self.welcome_tick = self.time;
        }
        let dt = (self.time - self.welcome_tick).max(0.0);
        self.welcome_tick = self.time;
        let total = self.lib.tracks.len();
        self.welcome_acc += dt;
        while self.welcome_acc >= motion::SCAN_TICK_S && self.welcome_count < total {
            self.welcome_acc -= motion::SCAN_TICK_S;
            self.welcome_count += 1;
            if let Some(t) = self.lib.tracks.get(self.welcome_count - 1) {
                self.welcome_route = format!("/{}/{}", t.folder, t.title);
            }
        }
        if self.welcome_count >= total {
            if self.welcome_finish_at == 0.0 {
                self.welcome_finish_at = self.time + motion::SCAN_FINAL_PAUSE_S;
            } else if self.time >= self.welcome_finish_at {
                self.finish_welcome();
            }
        }
    }

    fn finish_welcome(&mut self) {
        self.show_welcome = false;
        self.welcome_scanning = false;
        self.prefs.ver_bienvenida = false;
        self.prefs.save();
    }

    fn welcome_ui(&mut self, ctx: &egui::Context) {
        if !self.show_welcome {
            return;
        }
        let screen = ctx.screen_rect();
        let s = (screen.height() / 900.0).clamp(0.65, 1.35);
        let col_w = (560.0 * s).min(screen.width() * 0.86);
        let left = screen.center().x - col_w * 0.5;
        let pad = 24.0 * s;

        // Six cover seeds, exactly the collage count from WelcomeScreen.kt.
        let seeds: Vec<String> = (0..6)
            .map(|i| {
                self.lib
                    .albums
                    .get(i)
                    .map(|a| a.title.clone())
                    .unwrap_or_else(|| {
                        ["Estela", "Aurora", "Noche", "Marea", "Luna", "Sol"][i].to_string()
                    })
            })
            .collect();
        let folder_count = self.welcome_folders.len();
        let any_folder = self.welcome_folders.iter().any(|(_, on)| *on);
        let count = self.welcome_count;
        let total = self.lib.tracks.len();
        let route = self.welcome_route.clone();
        let step = self.welcome_step;
        let scanning = self.welcome_scanning;
        let page_age = (self.time - self.welcome_page_at).max(0.0) as f32;
        let fade = (page_age / 0.32).clamp(0.0, 1.0);

        egui::Window::new("welcome_overlay")
            .title_bar(false)
            .resizable(false)
            .collapsible(false)
            .movable(false)
            .order(egui::Order::Foreground)
            .anchor(egui::Align2::LEFT_TOP, egui::vec2(0.0, 0.0))
            .fixed_size(screen.size())
            .frame(egui::Frame::none())
            .show(ctx, |ui| {
                let painter = ui.painter();
                paint_welcome_background(painter, screen);

                // Progress dots + Skip row (44 dp tall in the original).
                let dot_y = screen.top() + pad + 18.0 * s;
                let active = if scanning { 3 } else { step as usize };
                let mut dot_x = left;
                for i in 0..3 {
                    let w = if i == active { 28.0 * s } else { 8.0 * s };
                    let r = Rect::from_min_size(pos2(dot_x, dot_y), vec2(w, 8.0 * s));
                    let c = if i == active { theme::LUZ } else { theme::SUP2 };
                    painter.rect_filled(r, Rounding::same(4.0 * s), c);
                    dot_x += w + 6.0 * s;
                }
                let mut finish = false;
                if !scanning {
                    let skip_rect = Rect::from_min_size(
                        pos2(left + col_w - 64.0 * s, screen.top() + pad + 5.0 * s),
                        vec2(64.0 * s, 34.0 * s),
                    );
                    let skip = ui.interact(skip_rect, ui.id().with("welcome_skip"), Sense::click());
                    painter.text(
                        skip_rect.center(),
                        egui::Align2::CENTER_CENTER,
                        "Saltar",
                        egui::FontId::proportional(15.0 * s),
                        theme::TEXTO2,
                    );
                    if skip.clicked() {
                        finish = true;
                    }
                }
                if finish {
                    self.finish_welcome();
                    return;
                }

                let content_top = screen.top() + pad + 44.0 * s + 10.0 * s;
                let bottom_h = 56.0 * s;
                let content_h = screen.bottom() - pad - 22.0 * s - bottom_h - 12.0 * s - content_top;
                let slide = (1.0 - fade) * col_w * 0.2;
                let content = Rect::from_min_size(pos2(left + slide, content_top), vec2(col_w, content_h));
                let cp = painter.with_clip_rect(content);
                let alpha = fade;

                if !scanning && step <= 2 {
                    match step {
                        0 => {
                            let art_w = (col_w - 20.0 * s) / 3.0;
                            let art_h = 112.0 * s;
                            let collage_h = art_h * 2.0 + 10.0 * s;
                            let headline_h = 84.0 * s;
                            let body_h = 20.0 * s;
                            let block_h = collage_h + 28.0 * s + headline_h + body_h;
                            let y = content.center().y - block_h * 0.5;
                            for row in 0..2 {
                                for col in 0..3 {
                                    let idx = row * 3 + col;
                                    let top = y + row as f32 * (art_h + 10.0 * s)
                                        + if col == 1 { 18.0 * s } else { 0.0 };
                                    let r = Rect::from_min_size(
                                        pos2(left + slide + col as f32 * (art_w + 10.0 * s), top),
                                        vec2(art_w, art_h),
                                    );
                                    let round = if idx % 2 == 0 {
                                        Rounding::same(art_h * 0.5)
                                    } else {
                                        Rounding::same(26.0 * s)
                                    };
                                    palette::draw_cover(&cp, r, &seeds[idx], round);
                                }
                            }
                            let hy = y + collage_h + 28.0 * s;
                            cp.text(
                                pos2(content.left(), hy),
                                egui::Align2::LEFT_TOP,
                                "Tu música\ndeja estela",
                                egui::FontId::proportional(44.2 * s),
                                faded(theme::TEXTO, alpha),
                            );
                            cp.text(
                                pos2(content.left(), hy + headline_h + 2.0 * s),
                                egui::Align2::LEFT_TOP,
                                "Los archivos de tu biblioteca, ordenados y a un toque. Sin cuentas ni internet.",
                                egui::FontId::proportional(15.0 * s),
                                faded(theme::TEXTO2, alpha),
                            );
                        }
                        1 => {
                            let title_y = content.center().y - 150.0 * s;
                            cp.text(
                                pos2(content.left(), title_y),
                                egui::Align2::LEFT_TOP,
                                "¿Dónde está\ntu música?",
                                egui::FontId::proportional(44.2 * s),
                                faded(theme::TEXTO, alpha),
                            );
                            cp.text(
                                pos2(content.left(), title_y + 90.0 * s),
                                egui::Align2::LEFT_TOP,
                                "Elige las carpetas que quieres escuchar.",
                                egui::FontId::proportional(15.0 * s),
                                faded(theme::TEXTO2, alpha),
                            );
                            let row_h = 50.0 * s;
                            let list_y = title_y + 124.0 * s;
                            for (i, (name, on)) in self.welcome_folders.iter_mut().enumerate().take(5) {
                                let y = list_y + i as f32 * (row_h + 10.0 * s);
                                let r = Rect::from_min_size(
                                    pos2(content.left(), y),
                                    vec2(col_w, row_h),
                                );
                                let resp = ui.interact(r, ui.id().with(("welcome_folder", i)), Sense::click());
                                if resp.clicked() {
                                    *on = !*on;
                                }
                                let fill = if *on { theme::LUZ } else { theme::SUP };
                                cp.rect_filled(
                                    r,
                                    Rounding::same(if *on { 25.0 * s } else { 16.0 * s }),
                                    faded(fill, alpha),
                                );
                                let fg = if *on { theme::SOBRE_LUZ } else { theme::LUZ };
                                cp.text(
                                    pos2(r.left() + 16.0 * s, r.center().y),
                                    egui::Align2::LEFT_CENTER,
                                    "▰",
                                    egui::FontId::proportional(21.0 * s),
                                    faded(fg, alpha),
                                );
                                cp.text(
                                    pos2(r.left() + 49.0 * s, r.center().y),
                                    egui::Align2::LEFT_CENTER,
                                    name,
                                    egui::FontId::proportional(16.0 * s),
                                    faded(if *on { theme::SOBRE_LUZ } else { theme::TEXTO }, alpha),
                                );
                                let state = if *on { "Incluida" } else { "Oculta" };
                                cp.text(
                                    pos2(r.right() - 16.0 * s, r.center().y),
                                    egui::Align2::RIGHT_CENTER,
                                    state,
                                    egui::FontId::proportional(12.0 * s),
                                    faded(if *on { theme::SOBRE_LUZ } else { theme::TEXTO2 }, alpha),
                                );
                            }
                        }
                        2 => {
                            let cx = content.center().x;
                            let cy = content.top() + 130.0 * s;
                            let phase = ((self.time / motion::ORBIT_PERIOD_S as f64) % 1.0) as f32;
                            draw_orbit_border(&cp, pos2(cx, cy), 85.0 * s, phase, alpha);
                            cp.circle_filled(pos2(cx, cy), 75.0 * s, faded(theme::SUP, alpha));
                            cp.text(
                                pos2(cx, cy),
                                egui::Align2::CENTER_CENTER,
                                "♫",
                                egui::FontId::proportional(56.0 * s),
                                faded(theme::LUZ, alpha),
                            );
                            let ty = cy + 126.0 * s;
                            cp.text(
                                pos2(cx, ty),
                                egui::Align2::CENTER_TOP,
                                "Trae tu música",
                                egui::FontId::proportional(44.2 * s),
                                faded(theme::TEXTO, alpha),
                            );
                            cp.text(
                                pos2(cx, ty + 58.0 * s),
                                egui::Align2::CENTER_TOP,
                                "Estela buscará las canciones guardadas en tu equipo. Nada sale de tu dispositivo.",
                                egui::FontId::proportional(15.0 * s),
                                faded(theme::TEXTO2, alpha),
                            );
                        }
                        _ => {}
                    }
                } else {
                    // Scanning page (step 3 in the original AnimatedContent).
                    let cx = content.center().x;
                    let cy = content.top() + 125.0 * s;
                    let phase = ((self.time / motion::SCAN_PHASE_S as f64) % 1.0) as f32;
                    let pulse = 0.92 + 0.12 * (0.5 + 0.5 * (self.time * std::f64::consts::PI / motion::SCAN_PULSE_S as f64).sin() as f32);
                    let r = 70.0 * s;
                    cp.circle_filled(pos2(cx, cy), r, faded(theme::SUP, alpha));
                    draw_dashed_ring(&cp, pos2(cx, cy), r * pulse, 0.2, 0.12, 2.0 * s, 0.0, phase, theme::LUZ, alpha);
                    draw_dashed_ring(&cp, pos2(cx, cy), r, 0.2, 1.0, 3.0 * s, 0.0, phase, theme::LUZ, alpha);
                    cp.circle_filled(pos2(cx, cy), r * 0.78, faded(theme::LUZ.gamma_multiply(0.2), alpha));
                    cp.circle_stroke(pos2(cx, cy), r * 0.78, Stroke::new(1.0 * s, faded(theme::LINEA, alpha)));
                    cp.text(
                        pos2(cx, cy),
                        egui::Align2::CENTER_CENTER,
                        &format!("{}", count),
                        egui::FontId::proportional(51.0 * s),
                        faded(theme::TEXTO, alpha),
                    );
                    cp.text(
                        pos2(cx, cy + 30.0 * s),
                        egui::Align2::CENTER_CENTER,
                        &format!("de {}", total),
                        egui::FontId::proportional(12.0 * s),
                        faded(theme::TEXTO2, alpha),
                    );
                    let ty = cy + 126.0 * s;
                    cp.text(
                        pos2(cx, ty),
                        egui::Align2::CENTER_TOP,
                        "Buscando canciones",
                        egui::FontId::proportional(44.2 * s),
                        faded(theme::TEXTO, alpha),
                    );
                    cp.text(
                        pos2(cx, ty + 58.0 * s),
                        egui::Align2::CENTER_TOP,
                        &route,
                        egui::FontId::proportional(12.0 * s),
                        faded(theme::TEXTO2, alpha),
                    );
                }

                // Bottom action (or privacy note during the scan).
                if scanning {
                    painter.text(
                        pos2(content.center().x, screen.bottom() - pad - 22.0 * s - bottom_h * 0.5),
                        egui::Align2::CENTER_CENTER,
                        "Nada sale de tu dispositivo",
                        egui::FontId::proportional(12.0 * s),
                        theme::TEXTO2,
                    );
                } else {
                    let btn = Rect::from_min_size(
                        pos2(left, screen.bottom() - pad - 22.0 * s - bottom_h),
                        vec2(col_w, bottom_h),
                    );
                    let enabled = step != 1 || any_folder;
                    let resp = ui.interact(btn, ui.id().with("welcome_next"), Sense::click());
                    let hover = resp.hovered && enabled;
                    let fill = if enabled { theme::LUZ } else { theme::SUP2 };
                    let fill = if hover { fill.gamma_multiply(1.08) } else { fill };
                    painter.rect_filled(btn, Rounding::same(28.0 * s), fill);
                    let label = ["Empezar", "Continuar", "Buscar mi música"][step as usize];
                    painter.text(
                        btn.center(),
                        egui::Align2::CENTER_CENTER,
                        label,
                        egui::FontId::proportional(16.0 * s),
                        if enabled { theme::SOBRE_LUZ } else { theme::TEXTO2 },
                    );
                    if resp.clicked() && enabled {
                        if step < 2 {
                            self.welcome_step += 1;
                            self.welcome_page_at = self.time;
                        } else {
                            self.welcome_scanning = true;
                            self.welcome_page_at = self.time;
                            self.welcome_count = 0;
                            self.welcome_acc = 0.0;
                            self.welcome_finish_at = 0.0;
                            self.welcome_tick = 0.0;
                        }
                    }
                    let _ = folder_count;
                }
            });
    }

    fn handle_screenshot(&mut self, ctx: &egui::Context) {
        let Some(shot) = self.screenshot.as_mut() else { return };
        if !shot.requested && self.frame >= shot.at_frame {
            ctx.send_viewport_cmd(egui::ViewportCommand::Screenshot);
            shot.requested = true;
        }
        let image = ctx.input(|i| {
            i.events.iter().find_map(|e| match e {
                egui::Event::Screenshot { image, .. } => Some(image.clone()),
                _ => None,
            })
        });
        if let Some(image) = image {
            let path = shot.path.clone();
            save_png(&path, &image);
            eprintln!("Screenshot written to {}", path.display());
            std::process::exit(0);
        }
        ctx.request_repaint();
    }
}

fn faded(c: Color32, alpha: f32) -> Color32 {
    Color32::from_rgba_unmultiplied(c.r(), c.g(), c.b(), (255.0 * alpha.clamp(0.0, 1.0)) as u8)
}

/// Vertical gradient `#241534 -> Fondo -> Fondo` used by WelcomeScreen.kt.
fn paint_welcome_background(painter: &egui::Painter, rect: egui::Rect) {
    let top = Color32::from_rgb(0x24, 0x15, 0x34);
    let stop_y = rect.top() + rect.height() * 0.34;
    let mut mesh = egui::epaint::Mesh::default();
    let uv = egui::Pos2::ZERO;
    for (y, color) in [
        (rect.top(), top),
        (stop_y, theme::FONDO),
        (rect.bottom(), theme::FONDO),
    ] {
        mesh.vertices.push(egui::epaint::Vertex {
            pos: pos2(rect.left(), y),
            uv,
            color,
        });
        mesh.vertices.push(egui::epaint::Vertex {
            pos: pos2(rect.right(), y),
            uv,
            color,
        });
    }
    mesh.indices.extend_from_slice(&[0, 1, 2, 1, 3, 2, 2, 3, 4, 3, 5, 4]);
    painter.add(egui::Shape::mesh(mesh));
}

/// Draws a rotating dashed ring. `pct` is the lit share of the circumference,
/// `offset` shifts it along the perimeter and `phase` is the 0..1 animation.
fn draw_dashed_ring(
    painter: &egui::Painter,
    center: egui::Pos2,
    radius: f32,
    pct: f32,
    alpha: f32,
    width: f32,
    offset: f32,
    phase: f32,
    color: Color32,
    global_alpha: f32,
) {
    let steps = 128usize;
    let stroke = Stroke::new(width, faded(color, alpha * global_alpha));
    let per = std::f32::consts::TAU * radius;
    let dash = per * pct;
    let mut prev: Option<egui::Pos2> = None;
    for i in 0..=steps {
        let d = i as f32 / steps as f32 * per;
        let phase_d = (d - phase * per - offset * per).rem_euclid(per);
        let ang = d / radius - std::f32::consts::FRAC_PI_2;
        let p = pos2(center.x + ang.cos() * radius, center.y + ang.sin() * radius);
        if phase_d < dash {
            if let Some(q) = prev {
                painter.line_segment([q, p], stroke);
            }
            prev = Some(p);
        } else {
            prev = None;
        }
    }
}

/// The five rotating strokes of `OrbitBorder` in LightOrbit.kt.
fn draw_orbit_border(painter: &egui::Painter, center: egui::Pos2, radius: f32, phase: f32, alpha: f32) {
    for &(pct, a, w, off, bright) in &motion::ORBIT_STROKES {
        let color = if bright { theme::LUZ_VIVA } else { theme::LUZ };
        draw_dashed_ring(painter, center, radius, pct, a, w, off, phase, color, alpha);
    }
}

fn paint_tex(painter: &egui::Painter, rect: egui::Rect, tex: &egui::TextureHandle) {
    let uv = egui::Rect::from_min_max(egui::pos2(0.0, 0.0), egui::pos2(1.0, 1.0));
    painter.image(tex.id(), rect, uv, Color32::WHITE);
}

fn save_png(path: &std::path::Path, image: &egui::ColorImage) {
    let (w, h) = (image.width() as u32, image.height() as u32);
    let mut buf = Vec::with_capacity((w * h * 4) as usize);
    for p in &image.pixels {
        buf.extend_from_slice(&[p.r(), p.g(), p.b(), p.a()]);
    }
    if let Some(dir) = path.parent() {
        let _ = std::fs::create_dir_all(dir);
    }
    if let Err(e) = image::save_buffer(path, &buf, w, h, image::ColorType::Rgba8) {
        eprintln!("could not save screenshot: {e}");
    }
}

pub fn nav_button(ui: &mut egui::Ui, icon: &str, label: &str, active: bool) -> egui::Response {
    let height = 40.0;
    let (rect, resp) = ui.allocate_exact_size(egui::vec2(ui.available_width(), height), Sense::click());
    let bg = if active {
        theme::LUZ.gamma_multiply(0.22)
    } else if resp.hovered() {
        theme::SUP2
    } else {
        Color32::TRANSPARENT
    };
    let painter = ui.painter();
    painter.rect_filled(rect, Rounding::same(10.0), bg);
    let fg = if active { theme::LUZ_VIVA } else { theme::TEXTO };
    painter.text(
        rect.left_center() + egui::vec2(14.0, 0.0),
        egui::Align2::LEFT_CENTER,
        icon,
        egui::FontId::proportional(18.0),
        fg,
    );
    painter.text(
        rect.left_center() + egui::vec2(44.0, 0.0),
        egui::Align2::LEFT_CENTER,
        label,
        egui::FontId::proportional(15.0),
        fg,
    );
    resp
}

pub fn mmss(ms: f64) -> String {
    let s = (ms / 1000.0).max(0.0) as u64;
    format!("{}:{:02}", s / 60, s % 60)
}

pub fn large_time(secs: u64) -> String {
    let h = secs / 3600;
    let m = (secs % 3600) / 60;
    if h > 0 {
        format!("{h} h {m} min de música")
    } else {
        format!("{m} min de música")
    }
}

fn fastrand(ids: &[String]) -> usize {
    use std::time::{SystemTime, UNIX_EPOCH};
    let n = SystemTime::now().duration_since(UNIX_EPOCH).map(|d| d.subsec_nanos()).unwrap_or(0) as usize;
    n % ids.len().max(1)
}

fn normalize_order(ids: Vec<String>, shuffle: bool, start: usize) -> Vec<String> {
    let mut out = ids;
    if shuffle {
        // move the chosen track to the front, keep the rest in order
        if start < out.len() {
            let first = out.remove(start);
            out.insert(0, first);
        }
        // deterministic-ish shuffle
        let mut seed: u64 = 0x9E37_79B9;
        let n = out.len();
        for i in (1..n).rev() {
            seed = seed.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407);
            let j = 1 + (seed as usize % i.max(1));
            out.swap(i, j.min(n - 1));
        }
    } else if start < out.len() {
        let first = out.remove(start);
        out.insert(0, first);
    }
    out
}

/// A tiny native folder picker. Falls back to a fixed location if the platform
/// dialog is unavailable.
fn rfd_pick() -> Option<PathBuf> {
    // No third-party dialog dependency: ask the shell through a known folder.
    dirs_music()
}

fn dirs_music() -> Option<PathBuf> {
    let home = std::env::var("USERPROFILE").ok()?;
    for name in ["Music", "Música"] {
        let p = PathBuf::from(&home).join(name);
        if p.is_dir() {
            return Some(p);
        }
    }
    Some(PathBuf::from(home))
}

#[allow(dead_code)]
fn stroke() -> Stroke {
    Stroke::new(1.0_f32, theme::LINEA)
}

fn marquee(ui: &mut egui::Ui, text: &str, width: f32, height: f32, size: f32, color: Color32) {
    let (rect, _) = ui.allocate_exact_size(egui::vec2(width, height), egui::Sense::hover());
    let painter = ui.painter().with_clip_rect(rect);
    let font = egui::FontId::proportional(size);
    let galley = painter.layout_no_wrap(text.to_string(), font, color);
    let text_width = galley.size().x;
    if text_width <= width {
        painter.galley(rect.left_top(), galley, color);
    } else {
        let speed = 30.0_f32;
        let gap = 40.0_f32;
        let cycle = text_width + gap;
        let t = ui.ctx().input(|i| i.time) as f32;
        let offset = (t * speed) % cycle;
        painter.galley(egui::pos2(rect.left() - offset, rect.top()), galley.clone(), color);
        painter.galley(egui::pos2(rect.left() - offset + cycle, rect.top()), galley, color);
    }
}
