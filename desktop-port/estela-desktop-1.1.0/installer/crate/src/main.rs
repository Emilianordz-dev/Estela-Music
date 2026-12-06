use std::fs;
use std::path::PathBuf;

// Binario principal embebido (debe existir antes de compilar este instalador).
const PAYLOAD: &[u8] = include_bytes!("../../../app/target/release/estela.exe");

fn main() {
    let install_dir = PathBuf::from(r"C:\Program Files\Estela");
    if let Err(e) = fs::create_dir_all(&install_dir) {
        eprintln!("No se pudo crear el directorio de instalacion: {e}");
        eprintln!("Ejecuta este instalador como administrador.");
        return;
    }
    if let Err(e) = fs::write(install_dir.join("estela.exe"), PAYLOAD) {
        eprintln!("No se pudo copiar el ejecutable: {e}");
        return;
    }
    let ps = format!(
        "$wsh=New-Object -ComObject WScript.Shell; $s=$wsh.CreateShortcut($env:APPDATA+'\\Microsoft\\Windows\\Start Menu\\Programs\\Estela.lnk'); $s.TargetPath='{}'; $s.WorkingDirectory='{}'; $s.Save()",
        install_dir.join("estela.exe").display(),
        install_dir.display()
    );
    let _ = std::process::Command::new("powershell")
        .args(["-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", &ps])
        .status();
    println!("Estela instalado en {}", install_dir.display());
}