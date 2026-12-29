{ lib
, stdenvNoCC
, fetchurl
, makeWrapper
, makeDesktopItem
, copyDesktopItems
, jdk
, jre_minimal
, unzip
, coreutils
, libnotify
, zenity
, soundfont-generaluser
  # Where the game and its progress are kept, e.g. "$HOME/Games/TikiTowers".
  # null: ~/.local/share/tiki-towers
, gameFolder ? null
}:

let
  # Plays games for old mobile phones (GPL-3.0). Used as a library: the window is ours.
  emulator = fetchurl {
    url = "https://github.com/TASEmulators/freej2me-plus/releases/download/1.53/freej2me_plus-v1.53.zip";
    hash = "sha256-8sZHw6YqVdkEEV/H7CgQPtO8P0OMrB3o2Q4s/UwFTyU=";
  };

  # Only the parts of Java that are needed, instead of 900 MB.
  java = jre_minimal.override {
    inherit jdk;
    modules = [ "java.base" "java.desktop" ];
  };

  wrapperArgs = [
    "--set" "TIKITOWERS_PACKAGED" "1"
    "--set" "JAVA" "${java}/bin/java"
    "--set-default" "TIKITOWERS_SOUNDFONT" "${soundfont-generaluser}/share/soundfonts/GeneralUser-GS.sf2"
    "--prefix" "PATH" ":" (lib.makeBinPath [ coreutils libnotify unzip zenity ])
  ] ++ lib.optionals (gameFolder != null) [
    # Double quotes, so that $HOME in it works.
    "--run" ''export TIKITOWERS_DIR="''${TIKITOWERS_DIR:-${gameFolder}}"''
  ];
in
stdenvNoCC.mkDerivation {
  pname = "tiki-towers";
  version = "1.0.0";

  src = lib.fileset.toSource {
    root = ./.;
    fileset = lib.fileset.unions [ ./tiki-towers ./TikiTowers.java ./icon.png ];
  };

  nativeBuildInputs = [ makeWrapper copyDesktopItems jdk unzip ];
  dontConfigure = true;

  desktopItems = [
    (makeDesktopItem {
      name = "tiki-towers";
      desktopName = "Tiki Towers";
      comment = "Build bamboo towers for a horde of monkeys";
      exec = "tiki-towers choose";
      icon = "tiki-towers";
      categories = [ "Game" ];
      startupWMClass = "TikiTowers";
      actions.full = { name = "Play in Full Screen"; exec = "tiki-towers play"; };
      actions.window = { name = "Play in a Small Window"; exec = "tiki-towers window"; };
    })
  ];

  buildPhase = ''
    runHook preBuild
    mkdir app
    unzip -q ${emulator} freej2me_plus.jar -d app
    javac -encoding UTF-8 -cp app/freej2me_plus.jar -d app TikiTowers.java
    cp icon.png app/
    runHook postBuild
  '';

  installPhase = ''
    runHook preInstall
    install -Dm755 tiki-towers $out/bin/tiki-towers
    install -Dm644 icon.png $out/share/icons/hicolor/256x256/apps/tiki-towers.png
    install -Dm644 -t $out/share/tiki-towers app/*
    runHook postInstall
  '';

  postFixup = ''
    wrapProgram $out/bin/tiki-towers --set TIKITOWERS_APP $out/share/tiki-towers ${lib.escapeShellArgs wrapperArgs}
  '';

  meta = {
    description = "Plays the mobile phone game Tiki Towers (2008) on a PC, with keyboard or gamepad; the game itself is not included";
    homepage = "https://github.com/KaleniG/tiki-towers";
    license = with lib.licenses; [ mit gpl3Plus ]; # ours, and the emulator
    mainProgram = "tiki-towers";
    platforms = lib.platforms.linux;
  };
}
