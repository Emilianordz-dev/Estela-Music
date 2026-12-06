use std::fs::File;
use std::io::BufReader;
fn main() {
    let (stream, handle) = rodio::OutputStream::try_default().unwrap();
    let sink = rodio::Sink::try_new(&handle).unwrap();
    let file = File::open(r"C:\Users\aidhy\Music\MEmu Music\test_song.mp3").unwrap();
    match rodio::Decoder::new(BufReader::new(file)) {
        Ok(src) => {
            println!("decoder ok");
            sink.append(src);
            sink.play();
            std::thread::sleep(std::time::Duration::from_secs(2));
            println!("sink empty after 2s: {}", sink.empty());
        }
        Err(e) => println!("decoder error: {e}"),
    }
    drop(sink);
    drop(stream);
}