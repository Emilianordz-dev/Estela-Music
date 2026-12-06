fn main() {
    use cpal::traits::{DeviceTrait, HostTrait};
    let host = cpal::default_host();
    if let Some(d) = host.default_output_device() {
        println!("Default output: {}", d.name().unwrap_or_default());
        if let Ok(cfg) = d.default_output_config() {
            println!("  sample_rate: {}", cfg.sample_rate().0);
            println!("  channels: {}", cfg.channels());
            println!("  format: {:?}", cfg.sample_format());
        }
    }
}