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
    println!("channels: {:?}", track.codec_params.channels);
    println!("sample_rate: {:?}", track.codec_params.sample_rate);
}