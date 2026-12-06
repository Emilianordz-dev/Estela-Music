use std::path::Path;
use std::thread;
use std::time::Duration;
fn main() {
    let mut p = estela::player::Player::new();
    println!("audio_ready: {}", p.audio_ready);
    let path = Path::new(r"C:\Users\aidhy\Music\Bowsette Song - (cover español) sin Mario(M4A_128K).m4a");
    p.load(path);
    println!("playing after load: {}", p.playing);
    for i in 0..10 {
        thread::sleep(Duration::from_millis(200));
        let ended = p.update(118909);
        println!("tick {} pos_ms={:.0} ended={} sink_empty={}", i, p.position_ms(), ended, p.sink_empty());
    }
}