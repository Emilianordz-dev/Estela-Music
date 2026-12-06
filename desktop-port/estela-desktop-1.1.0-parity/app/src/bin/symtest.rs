use std::fs::File;
use symphonia::core::io::MediaSourceStream;
use symphonia::core::probe::Hint;
fn main() {
    let file = File::open(r"C:\Users\aidhy\Music\Bowsette Song - (cover español) sin Mario(M4A_128K).m4a").unwrap();
    let mss = MediaSourceStream::new(Box::new(file), Default::default());
    let mut hint = Hint::new();
    hint.with_extension("m4a");
    let probed = symphonia::default::get_probe().format(&hint, mss, &Default::default(), &Default::default()).unwrap();
    let track = probed.format.default_track().unwrap();
    let track_id = track.id;
    let codec_params = track.codec_params.clone();
    println!("track codec: {:?}", codec_params.codec);
    let mut decoder = symphonia::default::get_codecs().make(&codec_params, &Default::default()).unwrap();
    let mut format = probed.format;
    let mut packets = 0;
    loop {
        let packet = match format.next_packet() {
            Ok(p) => p,
            Err(e) => { println!("packet err: {e}"); break; }
        };
        if packet.track_id() != track_id { continue; }
        match decoder.decode(&packet) {
            Ok(_) => { packets += 1; if packets >= 5 { println!("decoded {} packets ok", packets); break; } }
            Err(e) => { println!("decode err: {e}"); break; }
        }
    }
}