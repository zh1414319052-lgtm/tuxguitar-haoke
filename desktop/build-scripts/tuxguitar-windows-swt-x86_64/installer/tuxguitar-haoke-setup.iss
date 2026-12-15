; TuxGuitar Haoke Edition (Style D - Acoustic Luthier Craft) Windows x64 Installer
; Built with Inno Setup 6. Reproducible from source.

#ifndef SourceAppDir
  #define SourceAppDir "..\target\tuxguitar-9.99-SNAPSHOT-windows-swt-x86_64"
#endif
#ifndef OutputInstallerDir
  #define OutputInstallerDir "..\target\installer"
#endif
#ifndef OutputInstallerBaseName
  #define OutputInstallerBaseName "塔克斯吉他谱编辑器_2.1.1-haoke.1_Windows_x64_Setup"
#endif

#define MyAppVersion "2.1.1-haoke.1"
#define MyAppPublisher "Haoke Tools"
#define MyAppURL "https://www.haoke.org"
#define MyAppExeName "tuxguitar.exe"

[Setup]
AppId={{8E9B7B54-3F45-4A8D-9C62-6D1A5B72F8A1}
AppName={cm:AppDisplayName}
AppVersion={#MyAppVersion}
AppVerName={cm:AppDisplayName} {#MyAppVersion}
AppPublisher={#MyAppPublisher}
AppPublisherURL={#MyAppURL}
AppSupportURL={#MyAppURL}
AppUpdatesURL={#MyAppURL}
DefaultDirName={autopf}\TuxGuitar
DefaultGroupName={cm:AppDisplayName}
AllowNoIcons=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
OutputDir={#OutputInstallerDir}
OutputBaseFilename={#OutputInstallerBaseName}
SetupIconFile=..\..\common-resources\common-windows-installer-icons\TG_icon_install.ico
UninstallDisplayIcon={app}\{#MyAppExeName}
UninstallDisplayName={cm:AppDisplayName} {#MyAppVersion}
WizardStyle=modern
WizardImageFile=..\..\common-resources\common-windows-installer-icons\TG_wizard_sidebar_164x314.bmp
WizardSmallImageFile=..\..\common-resources\common-windows-installer-icons\TG_wizard_small_55x55.bmp
Compression=lzma2/ultra64
SolidCompression=yes
ShowLanguageDialog=auto
LanguageDetectionMethod=uilanguage
VersionInfoVersion=2.1.1.1
VersionInfoProductVersion=2.1.1.1
VersionInfoCompany={#MyAppPublisher}
VersionInfoDescription=TuxGuitar Haoke Edition Installer
VersionInfoProductName=TuxGuitar Haoke Edition
ChangesAssociations=yes

[Languages]
Name: "chinesesimplified"; MessagesFile: "compiler:Languages\ChineseSimplified.isl"
Name: "english"; MessagesFile: "compiler:Default.isl"

[CustomMessages]
chinesesimplified.AppDisplayName=塔克斯吉他谱编辑器
english.AppDisplayName=TuxGuitar
chinesesimplified.LaunchApp=立即启动 塔克斯吉他谱编辑器
english.LaunchApp=Launch TuxGuitar
chinesesimplified.AssociateTg=关联吉他谱文件格式 (.tg, .gp3, .gp4, .gp5, .gpx, .gp)
english.AssociateTg=Associate guitar tablature files (.tg, .gp3, .gp4, .gp5, .gpx, .gp)

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"
Name: "associatefiles"; Description: "{cm:AssociateTg}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "{#SourceAppDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\{cm:AppDisplayName}"; Filename: "{app}\{#MyAppExeName}"; WorkingDir: "{app}"
Name: "{group}\{cm:UninstallProgram,{cm:AppDisplayName}}"; Filename: "{uninstallexe}"
Name: "{autodesktop}\{cm:AppDisplayName}"; Filename: "{app}\{#MyAppExeName}"; WorkingDir: "{app}"; Tasks: desktopicon

[Registry]
Root: HKA; Subkey: "Software\Classes\.tg"; ValueType: string; ValueName: ""; ValueData: "TuxGuitar.Tablature"; Flags: uninsdeletevalue; Tasks: associatefiles
Root: HKA; Subkey: "Software\Classes\.gp5"; ValueType: string; ValueName: ""; ValueData: "TuxGuitar.Tablature"; Flags: uninsdeletevalue; Tasks: associatefiles
Root: HKA; Subkey: "Software\Classes\.gpx"; ValueType: string; ValueName: ""; ValueData: "TuxGuitar.Tablature"; Flags: uninsdeletevalue; Tasks: associatefiles
Root: HKA; Subkey: "Software\Classes\.gp"; ValueType: string; ValueName: ""; ValueData: "TuxGuitar.Tablature"; Flags: uninsdeletevalue; Tasks: associatefiles
Root: HKA; Subkey: "Software\Classes\TuxGuitar.Tablature"; ValueType: string; ValueName: ""; ValueData: "TuxGuitar Tablature"; Flags: uninsdeletekey; Tasks: associatefiles
Root: HKA; Subkey: "Software\Classes\TuxGuitar.Tablature\DefaultIcon"; ValueType: string; ValueName: ""; ValueData: "{app}\{#MyAppExeName},0"; Tasks: associatefiles
Root: HKA; Subkey: "Software\Classes\TuxGuitar.Tablature\shell\open\command"; ValueType: string; ValueName: ""; ValueData: """{app}\{#MyAppExeName}"" ""%1"""; Tasks: associatefiles

[Run]
Filename: "{app}\{#MyAppExeName}"; Description: "{cm:LaunchApp}"; Flags: nowait postinstall skipifsilent