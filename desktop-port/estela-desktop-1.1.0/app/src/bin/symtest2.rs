use std::fs::File;
use std::io::{Read, Seek, SeekFrom};
use symphonia::core::io::{MediaSource, MediaSourceStream};
use symphonia::core::probe::Hint;
struct NonSeekableFile(File);
impl Read for NonSeekableFile { fn read(&mut self, buf: &mut [u8]) -> std::io::Result<usize> { self.0.read(buf) } }
impl Seek for NonSeekableFile { fn seek(&mut self, _: SeekFrom) -> std::io::Result<u64> { Err(std::io::Error::new(std::io::ErrorKind::Unsupported, "no seek")) } }
impl MediaSource for NonSeekableFile { fn is_seekable(&self) -> bool { false } fn byte_len(&self) -> Option<u64> { None } }
fn main() {
    let file = File::open(r"C:\Users\aidhy\Music\Bowsette Song - (cover español) sin Mario(M4A_128K).m4a").unwrap();
    let mss = MediaSourceStream::new(Box::new(NonSeekableFile(file)), Default::default());
    let mut hint = Hint::new();
    hint.with_extension("m4a");
    match symphonia::default::get_probe().format(&hint, mss, &Default::default(), &Default::default()) {
        Ok(mut probed) => {
            let track = probed.format.default_track().unwrap();
            let track_id = track.id;
            let codec_params = track.codec_params.clone();
            let mut decoder = symphonia::default::get_codecs().make(&codec_params, &Default::default()).unwrap();
            let mut packets = 0;
            loop {
                let packet = match probed.format.next_packet() {
                    Ok(p) => p,
                    Err(e) => { println!("packet err: {e}"); break; }
                };
                if packet.track_id() != track_id { continue; }
                match decoder.decode(&packet) {
                    Ok(_) => { packets += 1; if packets >= 5 { println!("decoded {} packets ok (non-seekable)", packets); break; } }
                    Err(e) => { println!("decode err: {e}"); break; }
                }
            }
        }
        Err(e) => println!("probe error: {e}"),
    }
}