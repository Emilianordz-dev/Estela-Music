fn main() {
    let ids: Vec<String> = (0..5).map(|i| format!("t{i}")).collect();
    let mut out = ids.clone();
    let shuffle = true;
    let start = 2usize;
    if shuffle {
        if start < out.len() { let first = out.remove(start); out.insert(0, first); }
        let mut seed: u64 = 0x9E37_79B9;
        let n = out.len();
        for i in (1..n).rev() {
            seed = seed.wrapping_mul(6364136223846793005).wrapping_add(1442695040888963407);
            let j = 1 + (seed as usize % i.max(1));
            out.swap(i, j.min(n - 1));
        }
    } else if start < out.len() {
        let first = out.remove(start); out.insert(0, first);
    }
    println!("{:?}", out);
}