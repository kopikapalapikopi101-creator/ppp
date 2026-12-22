; BluePad Receiver - Per-User Inno Setup Installer Script (Windows 10/11 x64)
; Requires no administrator privileges (installs under %LocalAppData%\Programs\BluePadReceiver).

#ifndef AppVersion
  #define AppVersion "1.0.0"
#endif

#ifndef SourceDir
  #define SourceDir "..\..\dist\publish"
#endif

[Setup]
AppId={{B10E9AD0-5F3A-4C7E-9A88-00B10E9AD001}
AppName=BluePad Receiver
AppVersion={#AppVersion}
AppVerName=BluePad Receiver {#AppVersion}
AppPublisher=BluePad
DefaultDirName={localappdata}\Programs\BluePadReceiver
DefaultGroupName=BluePad Receiver
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputBaseFilename=BluePadReceiver-Setup
OutputDir=..\..\dist\release
SetupIconFile=..\BluePad.Receiver.Wpf\Assets\bluepad.ico
UninstallDisplayIcon={app}\BluePadReceiver.exe
Compression=lzma2/ultra64
SolidCompression=yes
WizardStyle=modern
CloseApplications=yes
MinVersion=10.0.17763

[Languages]
Name: "english"; MessagesFile: "compiler:Default.isl"

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "{#SourceDir}\BluePadReceiver.exe"; DestDir: "{app}"; Flags: ignoreversion
Source: "README-Portable.txt"; DestDir: "{app}"; DestName: "README.txt"; Flags: ignoreversion
Source: "..\..\PROTOCOL.md"; DestDir: "{app}"; Flags: ignoreversion
Source: "..\..\Documentation\WINDOWS_RECEIVER_GUIDE.md"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{group}\BluePad Receiver"; Filename: "{app}\BluePadReceiver.exe"; IconFilename: "{app}\BluePadReceiver.exe"
Name: "{group}\Uninstall BluePad Receiver"; Filename: "{uninstallexe}"
Name: "{autodesktop}\BluePad Receiver"; Filename: "{app}\BluePadReceiver.exe"; IconFilename: "{app}\BluePadReceiver.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\BluePadReceiver.exe"; Description: "{cm:LaunchProgram,BluePad Receiver}"; Flags: nowait postinstall skipifsilent
