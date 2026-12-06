//! Data model and on-disk preferences.
//!
//! Mirrors the shapes found in the original app (`com.estela.music.model.*`
//! and `com.estela.music.data.EstelaData`) but reduced to what a desktop
//! library needs. Grouping rules follow `EstelaData.poblar` (see MECHANICS.md).

use std::collections::HashMap;
use std::path::PathBuf;

use serde::{Deserialize, Serialize};

pub const SIN_CANCIONES: &str = "Sin canciones en la biblioteca";

/// Java `String.hashCode()`: 31-based over UTF-16 units, wrapping.
pub fn java_hash(s: &str) -> i32 {
    let mut h: i32 = 0;
    for u in s.encode_utf16() {
        h = h.wrapping_mul(31).wrapping_add(u as i32);
    }
    h
}

#[derive(Clone, Debug, Default)]
pub struct Track {
    pub id: String,
    pub title: String,
    pub artist: String,
    pub album: String,
    pub album_id: String,
    pub folder: String,
    pub path: String,
    pub size: u64,
    pub duration_ms: u64,
    pub year: i32,
    pub date_added: u64,
    pub ext: String,
}

impl Track {
    /// `"ar_" + artist.hashCode().toString().replace("-", "n")`
    pub fn artist_key(&self) -> String {
        format!("ar_{}", java_hash(&self.artist).to_string().replace('-', "n"))
    }
    pub fn kbps(&self) -> u32 {
        if self.duration_ms > 0 {
            (self.size.saturating_mul(8) / self.duration_ms) as u32
        } else {
            0
        }
    }
    pub fn mb(&self) -> f32 {
        ((self.size as f32) / 1_048_576.0).max(0.1)
    }
    pub fn secs(&self) -> u32 {
        ((self.duration_ms / 1000).max(1)) as u32
    }
}

#[derive(Clone, Debug, Default)]
pub struct Album {
    pub id: String,
    pub title: String,
    pub artist_key: String,
    pub year: i32,
    pub kind: String, // "abstracto" in the original
    pub tint: String,
    pub track_ids: Vec<String>,
}

#[derive(Clone, Debug, Default)]
pub struct Artist {
    pub id: String,
    pub name: String,
    pub track_ids: Vec<String>,
}

#[derive(Clone, Debug, Default, Serialize, Deserialize)]
pub struct UserList {
    pub id: String,
    pub title: String,
    #[serde(default)]
    pub track_ids: Vec<String>,
}

#[derive(Clone, Debug, Default)]
pub struct Playlist {
    pub id: String,
    pub title: String,
    pub desc: String,
    pub tint: String,
    pub track_ids: Vec<String>,
    /// Pseudo-playlists (favourites, folders) can't be deleted.
    pub system: bool,
}

#[derive(Default)]
pub struct Library {
    pub tracks: Vec<Track>,
    pub albums: Vec<Album>,
    pub artists: Vec<Artist>,
    pub folders: Vec<(String, Vec<String>)>, // folder name -> track ids
    pub playlists: Vec<Playlist>,
    pub root: Option<PathBuf>,
    pub scanned: usize,
}

impl Library {
    pub fn track(&self, id: &str) -> Option<&Track> {
        self.tracks.iter().find(|t| t.id == id)
    }
    pub fn album(&self, id: &str) -> Option<&Album> {
        self.albums.iter().find(|a| a.id == id)
    }
    pub fn artist(&self, id: &str) -> Option<&Artist> {
        self.artists.iter().find(|a| a.id == id)
    }
    pub fn playlist(&self, id: &str) -> Option<&Playlist> {
        self.playlists.iter().find(|p| p.id == id)
    }
    pub fn tracks_of(&self, ids: &[String]) -> Vec<&Track> {
        ids.iter().filter_map(|i| self.track(i)).collect()
    }

    /// Rebuild albums / artists / folders / pseudo-playlists from `tracks`.
    pub fn repopulate(&mut self) {
        use std::collections::BTreeMap;

        let mut albums: Vec<Album> = Vec::new();
        let mut album_pos: HashMap<String, usize> = HashMap::new();
        let mut artists: Vec<Artist> = Vec::new();
        let mut artist_pos: HashMap<String, usize> = HashMap::new();
        let mut folders: BTreeMap<String, Vec<String>> = BTreeMap::new();

        for t in &self.tracks {
            let akey = t.artist_key();
            let aid = artist_pos.entry(akey.clone()).or_insert_with(|| {
                artists.push(Artist {
                    id: akey.clone(),
                    name: t.artist.clone(),
                    track_ids: Vec::new(),
                });
                artists.len() - 1
            });
            artists[*aid].track_ids.push(t.id.clone());

            let apos = album_pos.entry(t.album_id.clone()).or_insert_with(|| {
                let palette = crate::palette::paleta_para(&t.album);
                albums.push(Album {
                    id: t.album_id.clone(),
                    title: t.album.clone(),
                    artist_key: akey.clone(),
                    year: t.year.max(0),
                    kind: "abstracto".into(),
                    tint: palette[1].clone(),
                    track_ids: Vec::new(),
                });
                albums.len() - 1
            });
            albums[*apos].track_ids.push(t.id.clone());

            folders
                .entry(t.folder.clone())
                .or_default()
                .push(t.id.clone());
        }

        albums.sort_by(|a, b| a.title.to_lowercase().cmp(&b.title.to_lowercase()));
        artists.sort_by(|a, b| a.name.to_lowercase().cmp(&b.name.to_lowercase()));

        let mut playlists = vec![Playlist {
            id: "fav".into(),
            title: "Tus favoritas".into(),
            desc: "Todo lo que marcaste con corazón".into(),
            tint: "#8f5fe8".into(),
            track_ids: Vec::new(),
            system: true,
        }];
        for (folder, ids) in &folders {
            playlists.push(Playlist {
                id: format!("folder:{folder}"),
                title: folder.clone(),
                desc: format!("Canciones de {folder}"),
                tint: "#35507a".into(),
                track_ids: ids.clone(),
                system: true,
            });
        }

        self.albums = albums;
        self.artists = artists;
        self.folders = folders.into_iter().collect();
        self.playlists = playlists;
    }
}

pub fn prefs_path() -> PathBuf {
    let base = std::env::var("APPDATA")
        .map(PathBuf::from)
        .unwrap_or_else(|_| PathBuf::from("."));
    base.join("Estela").join("prefs.json")
}

#[derive(Serialize, Deserialize, Clone, Debug)]
#[serde(default)]
pub struct Prefs {
    pub liked: Vec<String>,
    pub disabled_folders: Vec<String>,
    pub plays: HashMap<String, u64>,
    pub daily: HashMap<String, u64>,
    pub recientes: Vec<String>,
    pub title_overrides: HashMap<String, String>,
    pub user_lists: Vec<UserList>,
    pub lyrics: HashMap<String, String>,
    pub volume: f32,
    pub speed: f32,
    pub bass: bool,
    pub gapless: bool,
    pub lyrics_auto: bool,
    pub shuffle: bool,
    pub repeat: u8, // 0 off, 1 all, 2 one
    pub eq: Vec<u8>,
    /// Clave original `ver_bienvenida`: the first-run intro overlay is shown while true.
    pub ver_bienvenida: bool,
    #[serde(skip)]
    pub library_root: Option<PathBuf>,
}

impl Default for Prefs {
    fn default() -> Self {
        Self {
            liked: Vec::new(),
            disabled_folders: Vec::new(),
            plays: HashMap::new(),
            daily: HashMap::new(),
            recientes: Vec::new(),
            title_overrides: HashMap::new(),
            user_lists: Vec::new(),
            lyrics: HashMap::new(),
            volume: 0.9,
            speed: 1.0,
            bass: false,
            gapless: true,
            lyrics_auto: true,
            shuffle: false,
            repeat: 0,
            eq: vec![50; 5],
            ver_bienvenida: true,
            library_root: None,
        }
    }
}

impl Prefs {
    pub fn load() -> Self {
        let mut p: Prefs = std::fs::read_to_string(prefs_path())
            .ok()
            .and_then(|t| serde_json::from_str(&t).ok())
            .unwrap_or_default();
        if let Some(root) = crate::scan::default_root() {
            p.library_root = Some(root);
        }
        p
    }

    pub fn save(&self) {
        let path = prefs_path();
        if let Some(dir) = path.parent() {
            let _ = std::fs::create_dir_all(dir);
        }
        if let Ok(text) = serde_json::to_string_pretty(self) {
            let _ = std::fs::write(path, text);
        }
    }

    pub fn is_liked(&self, id: &str) -> bool {
        self.liked.iter().any(|x| x == id)
    }

    pub fn toggle_like(&mut self, id: &str) -> bool {
        if let Some(pos) = self.liked.iter().position(|x| x == id) {
            self.liked.remove(pos);
            false
        } else {
            self.liked.push(id.to_string());
            true
        }
    }

    pub fn title_of<'a>(&'a self, t: &'a Track) -> &'a str {
        self.title_overrides
            .get(&t.id)
            .map(|s| s.as_str())
            .unwrap_or(&t.title)
    }

    pub fn note_play(&mut self, id: &str) {
        *self.plays.entry(id.to_string()).or_insert(0) += 1;
        self.recientes.retain(|x| x != id);
        self.recientes.insert(0, id.to_string());
        self.recientes.truncate(200);
    }

    pub fn note_time(&mut self, seconds: u64) {
        let key = today_key();
        *self.daily.entry(key).or_insert(0) += seconds;
    }
}

pub fn today_key() -> String {
    // Days since epoch as a plain number keeps this dependency-free.
    let secs = std::time::SystemTime::now()
        .duration_since(std::time::UNIX_EPOCH)
        .map(|d| d.as_secs())
        .unwrap_or(0);
    format!("d{}", secs / 86_400)
}
