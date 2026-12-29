<p align="center"><img src="icon.png" width="128" alt=""></p>

<h1 align="center">Tiki Towers</h1>

*Tiki Towers* is a game from 2008 by Republic of Fun and Mr. Goodliving: build towers out of
bamboo, strong enough to carry five monkeys to the exit. This is about the version for mobile
phones with buttons, and plays it on a Linux PC: in full screen or in a small window, with
keyboard or gamepad.

- [What you need](#what-you-need)
- [NixOS](#nixos) · [Debian, Ubuntu, Mint](#debian-ubuntu-mint) · [Fedora](#fedora) ·
  [Arch](#arch) · [Other Linux](#other-linux) · [Windows and macOS](#windows-and-macos) ·
  [On a phone](#on-a-phone)
- [Playing](#playing)
- [How it works](#how-it-works)
- [If something doesn't work](#if-something-doesnt-work)
- [Licenses](#licenses)

## What you need

The game itself. It is not in the git repository; the zip version of this project has it as
`tiki-towers.jar` in the folder `Game`. Either of these works:

| File | SHA-256 |
| --- | --- |
| `Tiki-Towers_J2ME_EN_v121.zip` | `8b67b41e670dd2a9aeed0a4aa001bc184cedbdea59cc27ac01e2a1b688260778` |
| `Tiki Towers (2009)(Mr. Goodliving Ltd)(v1.2.1)(a27).jar`, inside it | `db8b08eea60af4006d357b41fb27807fa768eb58abba0da6b5c1d49ba962db60` |

**It has to be the version `a27`.** The zip has 168 versions of the game, for as many phones,
and the other 167 are trials: they only contain the levels of the first island. `install` picks
the right one.

## NixOS

To just try it, without installing anything on your system (needs flakes turned on):

```sh
nix run github:KaleniG/tiki-towers -- install ~/Downloads/Tiki-Towers_J2ME_EN_v121.zip
nix run github:KaleniG/tiki-towers
```

To install it, add the flake and turn it on:

```nix
# flake.nix
inputs.tiki-towers = {
  url = "github:KaleniG/tiki-towers";
  inputs.nixpkgs.follows = "nixpkgs";
};
```

```nix
# NixOS configuration
imports = [ inputs.tiki-towers.nixosModules.default ];
programs.tiki-towers.enable = true;
```

or, with Home Manager:

```nix
imports = [ inputs.tiki-towers.homeManagerModules.default ];
programs.tiki-towers.enable = true;
```

Rebuild, then add the game itself once:

```sh
tiki-towers install ~/Downloads/Tiki-Towers_J2ME_EN_v121.zip
```

After that, *Tiki Towers* is in your app menu.

From the zip, without GitHub: `url = "path:/where/you/unpacked/tiki-towers";`, or
`nix run path:. -- install` and then `nix run path:.` in the unpacked folder.

Options, with their defaults:

```nix
programs.tiki-towers = {
  gameFolder = null;  # where the game and your progress go; e.g. "$HOME/Games/TikiTowers"
                      # null: ~/.local/share/tiki-towers
  package = …;        # the launcher itself
};
```

There is also `overlays.default`, which adds `pkgs.tiki-towers`.

## Debian, Ubuntu, Mint

```sh
sudo apt install default-jdk unzip curl zenity timgm6mb-soundfont
```

Then, in the folder with this README:

```sh
./tiki-towers install    # with the game's file behind it, if it is somewhere else
./tiki-towers menu       # adds it to your app menu
./tiki-towers            # starts it
```

The first command also downloads FreeJ2ME-Plus, which plays games for such phones (2 MB).

## Fedora

```sh
sudo dnf install java-latest-openjdk-devel unzip curl zenity fluid-soundfont-gm
```

Then the same three commands as for [Debian](#debian-ubuntu-mint).

## Arch

```sh
sudo pacman -S jdk-openjdk unzip curl zenity soundfont-fluid
```

Then the same three commands as for [Debian](#debian-ubuntu-mint).

## Other Linux

Install a full JDK (Java 11 or newer, with `javac`), `unzip` and `curl`. With `zenity`, the game
can ask how to start, and with a General MIDI sound font (`.sf2`) its music sounds better. Then
use the same three commands as for [Debian](#debian-ubuntu-mint).

## Windows and macOS

The script isn't for these, but you don't need it. Install Java, get
[FreeJ2ME-Plus](https://github.com/TASEmulators/freej2me-plus/releases), start
`freej2me_plus.jar` and open the game's `.jar` file with it. The keys are the arrows, Enter, Q
and W then. Not tested here.

## On a phone

[J2ME Loader](https://github.com/nikita36078/J2ME-Loader) plays it on Android; open the same
`.jar` file in it and use its buttons on the screen. Not tested here.

## Playing

| | Keyboard | Gamepad |
| --- | --- | --- |
| Move the hand | Arrow keys or W, A, S, D | Stick or cross |
| Place or remove a stick, go on (the phone's 5) | Enter, Space or 5 | A |
| What it says at the lower left (*Select*, the clapperboard) | Tab, Q or left Ctrl | X or Y |
| What it says at the lower right (*Back*, *Exit*, the menu) | Escape or Backspace | B or Start |
| Full screen or window | F11 or Alt + Enter | |
| Quit at once | Ctrl + Q, or close the window | |

The two lower corners can also be clicked.

**The aim:** build a way from the box to the exit, then press the lower left key to turn gravity
on and let the monkeys out. All five at the exit are a silver mask, and with all of the bananas
it is a gold one. Three gold masks open the next island.

The game asks about sound each time it starts; that question is its own. It saves your progress
after every level.

All commands:

```
tiki-towers                  start the game; asks whether to use full screen or a window
tiki-towers play             start it in full screen
tiki-towers window [SIZE]    start it in a window, 480x640 if you don't say how large
tiki-towers install [FILE]   set everything up from the game's file
tiki-towers menu             add the game to the app menu (not needed on NixOS)
tiki-towers status           show what is installed where
```

Your progress is in the folder `rms` in `~/.local/share/tiki-towers`. To move it to another PC,
copy that folder. To keep everything somewhere else, set `TIKITOWERS_DIR` to that folder, or
`gameFolder` on [NixOS](#nixos).

To remove everything, delete `~/.local/share/tiki-towers` and, if you used `menu`, also
`~/.local/share/applications/tiki-towers.desktop` and
`~/.local/share/icons/hicolor/256x256/apps/tiki-towers.png`.

## How it works

Games for phones like these are small Java programs, made for a screen of 240 by 320 dots and
the buttons of a phone. [FreeJ2ME-Plus](https://github.com/TASEmulators/freej2me-plus) has
everything such a phone gave them. `TikiTowers.java` uses it as a library and adds a window for
this one game: the picture as large as fits, with sharp pixels, and keys and gamepads as in the
table above. The game itself is not changed.

The music is a list of notes, not a recording, so its sound depends on the instruments the
computer has. Java's own ones are simple; the Nix package brings better ones
([GeneralUser GS](https://schristiancollins.com/generaluser.php)), and elsewhere the script uses
a sound font of the system. `TIKITOWERS_SOUNDFONT` can name another one.

Tested in December 2026 on NixOS, Debian 13, Fedora 43 and Arch. The gamepad was a simulated
one, on NixOS.

## If something doesn't work

- **"Start trial" in the menu:** that is another version of the game; see
  [What you need](#what-you-need).
- **No sound:** answer the game's question at the start with *Yes*, and look at *Sound* in its
  options.
- **The gamepad does nothing:** Linux has to know it as a gamepad (`/dev/input/js0`). Steam can
  keep some for itself, so close Steam and try again.

## Licenses

- The script, `TikiTowers.java`, the Nix files and this text: [MIT](LICENSE).
- FreeJ2ME-Plus is under the GPL, version 3. It is not included; it is downloaded from the
  project's own page.
- *Tiki Towers* and its pictures, including the monkey in `icon.png`: © 2008 Republic of Fun,
  Inc. and RealNetworks, Inc. This project has nothing to do with them. Please don't upload the
  game here or ask for it in the issues.

`./make-zip Tiki-Towers_J2ME_EN_v121.zip` packs this project together with the game into a zip in
`dist/`, for your own computers (needs `zip`).
