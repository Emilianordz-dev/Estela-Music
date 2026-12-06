use std::path::PathBuf;
fn main() {
    let root = PathBuf::from(r"C:\Users\aidhy\Music");
    let tracks = estela::scan::scan(&root, &[]);
    println!("tracks: {}", tracks.len());
    for t in tracks.iter().take(5) {
        println!("{} | dur_ms={} | ext={}", t.title, t.duration_ms, t.ext);
    }
}