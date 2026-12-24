<p align="center">
  <img src="docs/icon.png" width="96" alt="MultiHero icon">
</p>

<h1 align="center">MultiHero for Android</h1>

<p align="center">
  An Android port of <b>MultiHero 0.96</b> by <b>mhman</b>, a 2D multiplayer platform fighting game written in Blitz3D,
  running its <b>original Blitz BASIC source</b> through a custom Blitz → C++ transpiler
  and a lightweight native 2D runtime. No game engine required.
</p>

<p align="center">
  <img alt="platform" src="https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84">
  <img alt="abi" src="https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a%20%7C%20x86__64-blue">
  <img alt="license" src="https://img.shields.io/badge/port%20code-MIT-yellow">
</p>

<p align="center">
  <a href="https://github.com/richardyusan/multihero-android/releases/latest"><b>Download the APK</b></a> ·
  <a href="https://github.com/richardyusan/multihero-web">Web version</a> ·
  <a href="docs/ONLINE.md">Multiplayer online</a> ·
  <a href="CHANGELOG.md">Changelog</a>
</p>

<p align="center">
  <img src="docs/screenshots/gameplay.png" width="49%" alt="Adventure mode with Bayu on the train">
  <img src="docs/screenshots/jutsu.png" width="49%" alt="Bayu starts his jutsu, the whirlwind">
  <img src="docs/screenshots/menu.png" width="49%" alt="Main menu with the touch controls">
  <img src="docs/screenshots/versus.png" width="49%" alt="VS mode: Bayu's rising attack">
</p>

## New in 1.11

- **12 enemy fighters are playable** with a full set of moves: an own **jutsu**, a **throw**, a rising attack (**UP+SP**)
  and a **DN+SP** move for each. Switch them on with **Options > use enemies**
- **BAYU**, an original wind fighter made for this port
- **Online without the input lag**: rollback netcode – your own buttons work at once
- **Touch controls for every screen**: thumb-sized on small phones and on tablets, with a **button size** option
- Epic Online Services is gone; online play uses the online servers

All changes: [CHANGELOG.md](CHANGELOG.md).

## Features

- Runs the original `mh.bb` game code: Adventure mode, VS mode, Capture the Flag, CPU opponents, items, unlocks and saves
- **Small**: about 3 MB native library per ABI, no engine, no Gradle
- **Enemy fighters** (Options > use enemies, CHEATS, or the switch on the main menu): play as 12 enemies in Adventure, VS
  and online – and as **BAYU**, who is always there
- **MULTIPLAYER ONLINE**: real-time VS matches for up to 4 players on **4 online servers** (Asia Tenggara,
  Asia Timur, US, Eropa) – the same rooms as the web version and MultiHero Online for PC; public rooms, private rooms
  with a code, stage choice with pictures, every player's connection and ping during the match
- **Touch controls** beside the picture: UP / DOWN / LEFT / RIGHT and ATTACK, JUMP, SPECIAL, BLOCK, THROW, JUTSU, UP+SP,
  DN+SP, plus ESC and OK
- **CHEATS** page and switches on the main menu: infinite health and infinite jutsu (Adventure mode only), all characters
  and maps, enemy fighters
- **Several gamepads** (Bluetooth/USB): the first pad used is player 1, the second player 2, up to 4 – local VS and
  Adventure with friends; players 2-4 move their menu pointer with their pad. Hardware keyboards work too
- Crisp "sharp bilinear" scaling with OpenGL ES 2, low-latency audio via AAudio
- Original game speed (54 fps game timer), display capped at 60 fps
- Headless Linux build with scripted input and screenshots for testing without a phone

## Screenshots

| Online lobby | Room |
|---|---|
| ![Online lobby with the public rooms](docs/screenshots/lobby.png) | ![Online room, both players ready](docs/screenshots/room.png) |

| Online match | Tablet (16:10) |
|---|---|
| ![Online match: the whirlwind of Bayu](docs/screenshots/online_match.png) | ![VS mode on a tablet, controls beside the picture](docs/screenshots/tablet.png) |

| Options | Cheats |
|---|---|
| ![Options with use enemies and button size](docs/screenshots/options.png) | ![Cheats page](docs/screenshots/cheats.png) |

## Install

1. Download the APK from the [latest release](https://github.com/richardyusan/multihero-android/releases/latest)
   (Android 8.0 or newer).
2. Open it and allow the installation from this source. An update keeps your saves.

## How it works

```
src/*.bb ──(tools/bb2cpp.py)──▶ mh.cpp ─┐
                  runtime/bbrt.cpp  ────┼──▶ libmultihero.so ──▶ MultiHero.apk
          runtime/android_main.cpp  ────┘
```

1. **`tools/bb2cpp.py`** parses the Blitz BASIC source (including `Include` files) and emits typed C++,
   reproducing Blitz semantics such as rounding float→int, integer division, bitwise `And/Or`,
   lowest-precedence `Not`, implicit zeroed locals and `Goto`.
2. **`runtime/bbrt.cpp`** implements the Blitz 2D commands the game uses: software 640×480
   renderer with colour-key masking, pixel-perfect `ImageRectCollide`, BMP/WAV loading, a sound
   mixer, a case-insensitive virtual file system, timers and input.
3. **`runtime/android_main.cpp`** is the platform layer: NativeActivity, EGL/GLES2, AAudio, touch,
   keys and gamepads.

4. **`runtime/net/`** is the online layer behind the lobby (`src/online.bb`); new Blitz-callable functions are
   declared in Blitz3D-style `.decls` files in `runtime/decls/`.

More detail in [docs/HOW_IT_WORKS.md](docs/HOW_IT_WORKS.md). Toolchain versions, signing and troubleshooting are in [BUILD.md](BUILD.md).

## Repository layout

| Path | Contents |
|---|---|
| `src/` | Original MultiHero 0.96 Blitz source. Port additions: `online.bb` (lobby and matches), `port.bb` (options, cheats, credits), `jutsu.bb` (moves of the enemy fighters), `bayu.bb`, the moves of four enemies left empty in 0.96 and the lines marked `;[android port]` |
| `port_assets/` | Pictures made for the port (Bayu, effects); merged into the game data by the build |
| `tools/` | `bb2cpp.py` transpiler, asset preparation, Mbed TLS download, generators for icon, font, Bayu and effects |
| `runtime/` | Portable Blitz 2D runtime + Android, web (WebAssembly) and Linux backends |
| `web/` | Browser page (`shell.html`) and a Windows launcher for the web build |
| `runtime/net/` | Online backends: online servers (Cloudflare Worker rooms), VPS relay client, offline demo; rollback netcode |
| `runtime/decls/` | `.decls` files declaring native functions callable from Blitz (`Net*`, `PortScreen`) |
| `server/` | Lobby/relay server for a VPS (Python, no dependencies), systemd unit, test player |
| `config/` | `online.cfg` – which online backend / server the game uses (bundled into the APK); a private `online.local.cfg` can override it (not in git) |
| `android/` | `AndroidManifest.xml`, the small Java activity (immersive full screen), launcher icons |
| `game/` | Put the original game data here (not included, see [game/README.md](game/README.md)) |
| `scripts/` | `test_linux.sh` – headless build and smoke test |
| `build_android.sh` | Builds the APK without Gradle |
| `build_web.sh` | Builds the browser version (WebAssembly) – see [docs/WEB.md](docs/WEB.md) |

## Building

The game's graphics, sounds and maps are **not included** in this repository (see [NOTICE.md](NOTICE.md)).
Copy your original `MultiHero096` folder contents into `game/` first.

### Requirements

- Linux, macOS or Windows with WSL
- Python 3 with Pillow (`pip install pillow`)
- JDK 17+ and `zip`
- Android SDK (build-tools 34, platform `android-34`) and Android NDK r26 or newer

### Build the APK

```bash
python3 tools/fetch_mbedtls.py   # once; without it the online servers do not work
export ANDROID_HOME=~/Android/Sdk
export ANDROID_NDK_HOME=~/Android/Sdk/ndk/28.2.13676358
./build_android.sh            # uses ./game, or pass the game folder as an argument
# -> build/MultiHero.apk
```

On the first build a signing key is created at `android/multihero.keystore`. **Keep it** (updates
must be signed with the same key) and **never commit it**; it is already in `.gitignore`.
For a release key use `KEYSTORE=/path/release.jks KS_PASS=... KS_ALIAS=... ./build_android.sh`, or sign on GitHub with the
**sign release** workflow ([BUILD.md](BUILD.md#signing-on-github)).

### Install

```bash
adb install -r build/MultiHero.apk
```

### Play in a web browser

```bash
./build_web.sh /path/to/MultiHero096   # needs the Emscripten SDK -> build/web/
cd build/web && python3 -m http.server 8080   # open http://localhost:8080
```

Keyboard, mouse, gamepad and touch all work; settings are saved in the browser. Details in [docs/WEB.md](docs/WEB.md).
In the browser the online lobby uses the same online servers (the web version lives in
[multihero-web](https://github.com/richardyusan/multihero-web)).

### Test on a PC without a phone

```bash
scripts/test_linux.sh         # builds build/mh_linux and runs a short scripted session
```

See [docs/HOW_IT_WORKS.md](docs/HOW_IT_WORKS.md#testing-without-a-phone) for the input-script format.

## Controls

| Touch | Gamepad | Keyboard (default, player 1) | Action |
|---|---|---|---|
| UP DOWN LEFT RIGHT | D-pad / left stick | W A S D | Move / menu navigation |
| ATTACK | A | N | Attack; picks up an item you stand on |
| JUMP | B | M | Jump |
| SPECIAL | X | H | Special move |
| BLOCK | Y, L2/R2 | Space | Block |
| THROW | L1 / R1 | J | Next to a rival: catch and throw him; also throws an item |
| UP+SP | up + X | hold W + H | Rising attack, also in the air |
| DN+SP | down + X | hold S + H | Down special |
| JUTSU | hold Y + X | hold Space + H | Super move with a full bar |
| ESC / Android Back | Select | Esc | In-game menu / back |
| OK | Start | Enter | Confirm |
| UNLOCK ALL (main menu) | – | Backspace ×5, Enter | Unlock all characters, Adventure, VS and CTF maps |
| Tap the game picture | – | – | Mouse click (menus, character and stage select) |

The touch buttons and game pads give their buttons to the game directly (not as keyboard keys), so they
keep working whatever is set in **Options → Controls** – even after a wrong remap. Pressing ESC while
the controls screen waits for a key now keeps the old key instead of leaving it empty.

## Multiplayer online

Main menu → **MULTIPLAYER ONLINE** opens the lobby of the **online servers** (a Cloudflare Worker,
[multihero-server](https://github.com/richardyusan/multihero-server)): the same rooms as the web version and
the PC version, 4 servers to choose from, public rooms and private rooms with a code. Buttons at the bottom:

- **server** – choose Server 1–4 (ping and players online for each)
- **name** – the name the others see

Other backends for `config/online.cfg`: **relay** (your own server, `server/lobby_server.py` on a VPS, see
[docs/ONLINE.md](docs/ONLINE.md)) and **demo** (offline simulation with bots).

In the room each player picks a character and the host picks the stage; after START the match is played
**online in real time**: every phone runs the same fight and only the buttons travel over the network. With
**rollback** your own buttons work at once; the game guesses what the others do and corrects itself when their buttons
arrive ([docs/ONLINE.md](docs/ONLINE.md#real-time-online-matches-netplay)).

Enemy fighters and Bayu need the same new version (1.11.3) on every phone in the room.

## Modding

Adding characters works exactly as in the original game ("READ FIRST source guide.txt" in the
original source package): search for `add character` in the `.bb` files, add the sprites to
`game/gfx/<id>/`, then run `./build_android.sh` again. The transpiler reports the file and line of any
syntax it does not understand.

## Limitations

- The level editor (`Editor.bb`) is not ported.
- Online matches: VS death match only (up to 4 players), no rejoin after leaving; the app must stay in the foreground.
- UNLOCK ALL is not saved by itself: it lasts until the game is closed. The opened maps are written to the save
  file the next time the game saves your progress (after finishing a stage), and characters that Adventure
  progress unlocks then stay open too.
- Supports the Blitz BASIC subset used by MultiHero (no `Type`/`New`/`Each`, `Gosub`, `Data/Read`, 3D commands).

## Credits

- **MultiHero** – original game, design, code and level editor by **mhman**.
  This port exists thanks to mhman's work and to the decision to share the MultiHero 0.96 source code.
- **Android port** – Blitz → C++ transpiler, native runtime, online play and Android packaging by
  **[richardyusan](https://github.com/richardyusan)** (this repository).
- Characters, sprites and sounds used by the game belong to their respective owners (see [NOTICE.md](NOTICE.md)).

## License

The porting code (`tools/`, `runtime/`, `android/`, `scripts/`, `server/`, `config/`, `src/online.bb`, `src/port.bb`,
`src/bayu.bb`, `src/jutsu.bb`, `port_assets/`, build files, docs) is released under the
[MIT License](LICENSE). The original game source in `src/` belongs to its author, **mhman**, and the
characters used by the game belong to their respective owners. See [NOTICE.md](NOTICE.md).
MultiHero is a non-commercial fan project and is not affiliated with any of those companies.

## Donation

To support this porting project, you can donate:

| Koin | Jaringan | Alamat |
|---|---|---|
| BTC | Bitcoin | `1455F5BFc41XKc1Tjg8himciuiZXtHdrsz` |
| ETH | Ethereum (ERC-20) | `0x411bd0C7a9A18d5A66B79F8C8c9D2b214D4A8214` |
| BNB | BNB Smart Chain (BEP-20) | `0x411bd0C7a9A18d5A66B79F8C8c9D2b214D4A8214` |
| USDT | ERC-20 / BEP-20 | `0x411bd0C7a9A18d5A66B79F8C8c9D2b214D4A8214` |

Details and QR code: [DONATE.md](DONATE.md)
