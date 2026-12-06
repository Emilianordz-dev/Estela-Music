; Inno Setup script for Estela
; Compile with ISCC.exe

[Setup]
AppName=Estela
AppVersion=1.1
AppPublisher=Estela
DefaultDirName={commonpf}\Estela
DefaultGroupName=Estela
OutputBaseFilename=EstelaSetup
Compression=lzma
SolidCompression=yes
SetupIconFile=estela.ico
WizardImageFile=estela.png
WizardSmallImageFile=estela.png
UninstallDisplayIcon={app}\estela.ico

[Files]
Source: "..\app\target\release\estela.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "estela.ico"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\Estela"; Filename: "{app}\estela.exe"; IconFilename: "{app}\estela.ico"
Name: "{commondesktop}\Estela"; Filename: "{app}\estela.exe"; IconFilename: "{app}\estela.ico"; Tasks: desktopicon

[Tasks]
Name: "desktopicon"; Description: "Crear acceso directo en el escritorio"; GroupDescription: "Accesos directos:"

[Run]
Filename: "{app}\estela.exe"; Description: "Ejecutar Estela"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
Type: filesandordirs; Name: "{userappdata}\Estela"
Type: filesandordirs; Name: "{localappdata}\Estela"