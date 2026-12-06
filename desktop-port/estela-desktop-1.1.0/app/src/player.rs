//! Playback engine.
//!
//! The Android app drives `androidx.media3` `ExoPlayer` through
//! `PlayerHolder`. On the desktop we use `rodio` when the optional `audio`
//! feature is enabled, and otherwise fall back to a transport clock that still
//! drives the UI, lyrics and the "now playing" progress bar.
//!
//! Feature flags / entry points that matter to the UI (play, pause, seek,
//! speed, shuffle, repeat, queue) mirror `PlayerHolder` and `EstelaAppKt`.

use std::path::Path;
use std::time::Instant;

#[cfg(feature = "audio")]
struct Backend {
    _stream: rodio::OutputStream,
    sink: rodio::Sink,
}

#[cfg(feature = "audio")]
impl Backend {
    /// Open the current default output device. Re-opening on every `load` lets
    /// the player follow device changes (e.g. Bluetooth headphones connected
    /// after the app started) instead of staying pinned to the device that was
    /// default at startup.
    fn open_default(volume: f32, speed: f32) -> Option<Self> {
        use std::io::Write;
        let (stream, handle) = rodio::OutputStream::try_default().ok()?;
        let sink = rodio::Sink::try_new(&handle).ok()?;
        sink.set_volume(volume.clamp(0.0, 1.0));
        sink.set_speed(speed.clamp(0.25, 3.0));
        Some(Self {
            _stream: stream,
            sink,
        })
    }
}

pub struct Player {
    #[cfg(feature = "audio")]
    backend: Option<Backend>,
    pub queue: Vec<String>,
    pub index: usize,
    pub playing: bool,
    pub speed: f32,
    pub volume: f32,
    pub shuffle: bool,
    pub repeat: u8, // 0 off, 1 all, 2 one
    pos_ms: f64,
    last: Instant,
    /// True when a real output device was opened (shown in Settings/Stats).
    pub audio_ready: bool,
}

impl Default for Player {
    fn default() -> Self {
        Self::new()
    }
}

impl Player {
    pub fn new() -> Self {
        #[cfg(feature = "audio")]
        let backend = Backend::open_default(0.9, 1.0);

        #[cfg(feature = "audio")]
        let audio_ready = backend.is_some();
        #[cfg(not(feature = "audio"))]
        let audio_ready = false;

        Self {
            #[cfg(feature = "audio")]
            backend,
            queue: Vec::new(),
            index: 0,
            playing: false,
            speed: 1.0,
            volume: 0.9,
            shuffle: false,
            repeat: 0,
            pos_ms: 0.0,
            last: Instant::now(),
            audio_ready,
        }
    }

    pub fn current(&self) -> Option<&str> {
        self.queue.get(self.index).map(|s| s.as_str())
    }

    /// Start (or restart) the track at the current queue index.
    pub fn load(&mut self, path: &Path) {
        #[cfg(not(feature = "audio"))]
        let _ = path;
        self.pos_ms = 0.0;
        self.last = Instant::now();
        #[cfg(feature = "audio")]
        {
            // Re-open the default output device on every load so Bluetooth (or
            // any device selected after the app started) is picked up.
            self.backend = Backend::open_default(self.volume, self.speed);
            let mut decoded_ok = false;
            if let Some(b) = &self.backend {
                b.sink.stop();
                let decoded_ok_inner = std::panic::catch_unwind(std::panic::AssertUnwindSafe(|| {
                    if let Some((channels, sample_rate, samples)) = decode_file(path) {
                        #[allow(unused_imports)]
                        use rodio::Source;
                        let src = rodio::buffer::SamplesBuffer::new(channels, sample_rate, samples);
                        b.sink.set_volume(self.volume);
                        b.sink.set_speed(self.speed);
                        b.sink.append(src);
                        b.sink.play();
                        true
                    } else {
                        false
                    }
                }));
                decoded_ok = decoded_ok_inner.unwrap_or(false);
            }
            if !decoded_ok {
                self.backend = None;
            }
        }
        #[cfg(feature = "audio")]
        {
            self.audio_ready = self.backend.is_some();
        }
        self.playing = true;
    }

    pub fn toggle(&mut self) {
        if self.playing {
            self.pause();
        } else {
            self.resume();
        }
    }

    pub fn pause(&mut self) {
        self.playing = false;
        #[cfg(feature = "audio")]
        if let Some(b) = &self.backend {
            b.sink.pause();
        }
    }

    pub fn resume(&mut self) {
        self.playing = true;
        self.last = Instant::now();
        #[cfg(feature = "audio")]
        if let Some(b) = &self.backend {
            b.sink.play();
        }
    }

    pub fn seek(&mut self, ms: f64) {
        self.pos_ms = ms.max(0.0);
        #[cfg(feature = "audio")]
        if let Some(b) = &self.backend {
            let _ = b
                .sink
                .try_seek(std::time::Duration::from_millis(ms.max(0.0) as u64));
        }
    }

    pub fn set_volume(&mut self, v: f32) {
        self.volume = v.clamp(0.0, 1.0);
        #[cfg(feature = "audio")]
        if let Some(b) = &self.backend {
            b.sink.set_volume(self.volume);
        }
    }

    /// `PlayerHolder.setSpeed` clamps to `0.25..3.0` (`classes9.dex`
    /// `setSpeed@000e` = `0x3e800000` 0.25, `@0010` = `0x40400000` 3.0). The
    /// UI only ever offers the five picker values, but the engine range is real.
    pub fn set_speed(&mut self, s: f32) {
        self.speed = s.clamp(0.25, 3.0);
        #[cfg(feature = "audio")]
        if let Some(b) = &self.backend {
            b.sink.set_speed(self.speed);
        }
    }

    pub fn position_ms(&self) -> f64 {
        self.pos_ms
    }

    #[cfg(feature = "audio")]
    pub fn sink_empty(&self) -> bool {
        self.backend.as_ref().map(|b| b.sink.empty()).unwrap_or(true)
    }
    #[cfg(not(feature = "audio"))]
    pub fn sink_empty(&self) -> bool {
        true
    }

    /// Advance the transport clock. Returns `true` when the current track
    /// finished and the caller should move on.
    pub fn update(&mut self, duration_ms: u64) -> bool {
        let now = Instant::now();
        let dt = (now - self.last).as_secs_f64() * 1000.0;
        self.last = now;
        if self.playing {
            self.pos_ms += dt * self.speed as f64;
        }
        if duration_ms > 0 && self.pos_ms >= duration_ms as f64 {
            self.pos_ms = duration_ms as f64;
            return true;
        }
        #[cfg(feature = "audio")]
        if self.playing {
            if let Some(b) = &self.backend {
                if b.sink.empty() && self.pos_ms > 500.0 {
                    return true;
                }
            }
        }
        false
    }
}

#[cfg(feature = "audio")]
fn decode_file(path: &std::path::Path) -> Option<(u16, u32, Vec<i16>)> {
    use std::io::{Read, Seek, SeekFrom};
    use symphonia::core::audio::SampleBuffer;
    use symphonia::core::io::{MediaSource, MediaSourceStream};
    use symphonia::core::probe::Hint;

    struct NonSeekable(std::fs::File);
    impl Read for NonSeekable {
        fn read(&mut self, buf: &mut [u8]) -> std::io::Result<usize> {
            self.0.read(buf)
        }
    }
    impl Seek for NonSeekable {
        fn seek(&mut self, _: SeekFrom) -> std::io::Result<u64> {
            Err(std::io::Error::new(std::io::ErrorKind::Unsupported, "no seek"))
        }
    }
    impl MediaSource for NonSeekable {
        fn is_seekable(&self) -> bool {
            false
        }
        fn byte_len(&self) -> Option<u64> {
            None
        }
    }

    let file = std::fs::File::open(path).ok()?;
    let mss = MediaSourceStream::new(Box::new(NonSeekable(file)), Default::default());
    let ext = path
        .extension()
        .and_then(|e| e.to_str())
        .unwrap_or("")
        .to_ascii_lowercase();
    let mut hint = Hint::new();
    if !ext.is_empty() {
        hint.with_extension(&ext);
    }
    let mut probed = symphonia::default::get_probe()
        .format(&hint, mss, &Default::default(), &Default::default())
        .ok()?;
    let track = probed.format.default_track()?;
    let track_id = track.id;
    let codec_params = track.codec_params.clone();
    let mut decoder = symphonia::default::get_codecs()
        .make(&codec_params, &Default::default())
        .ok()?;
    let channels = codec_params.channels.map(|c| c.count() as u16).unwrap_or(2);
    let sample_rate = codec_params.sample_rate.unwrap_or(44100);

    let mut samples: Vec<i16> = Vec::new();
    loop {
        let packet = match probed.format.next_packet() {
            Ok(p) => p,
            Err(_) => break,
        };
        if packet.track_id() != track_id {
            continue;
        }
        match decoder.decode(&packet) {
            Ok(decoded) => {
                let mut buf = SampleBuffer::<i16>::new(decoded.capacity() as u64, *decoded.spec());
                buf.copy_interleaved_ref(decoded);
                samples.extend_from_slice(buf.samples());
            }
            Err(_) => break,
        }
    }
    if samples.is_empty() {
        None
    } else {
        Some((channels, sample_rate, samples))
    }
}
