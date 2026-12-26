# Changelog

## 1.11.5 – 2026-12-26
- **Every enemy fighter can pick up and use items.** ATTACK on top of an item was only one more attack for eleven of them
  (joker threw a bomb, alien and foot clan struck, bowser spat fire), because the 0.96 source has no such move for them.
  Now ATTACK picks it up, and with an item in the hand they do what the normal characters do: throw it, swing the club,
  shoot the gun, bazooka and ray gun, use the medkit; THROW throws a club or gun away. Times, reach and damage are the same
  as for the normal characters. New `enemyItem` in `src/jutsu.bb`; the pictures are their own sprites, with the item
  placed in the hand of each of them. Bayu and gray ninja could do this already.
- Joker's bombs and the alien's acid no longer make the item in the hand disappear.
- Fixed for these fighters: an item that broke in the very moment it was picked up stayed in the hand as a picture.
- The CPU still leaves items alone with the enemy fighters, as before. The enemies you meet in Adventure are unchanged.
- Online: enemy fighters and bayu need 1.11.5 on every phone of the room.
- Fixed: a player with an older version could still pick an enemy fighter in a room with a newer version. The other screens
  showed a different fighter and the match went "out of sync" (also between 1.11.3 and 1.11.4). From now on these fighters
  are locked for both sides unless the versions match.
- versionCode 17, versionName 0.96-android1.11.5.

## 1.11.4 – 2026-12-25
- **BLOCK works for every enemy fighter.** Seven of them could not block at all: the 0.96 source has no block for them, so
  the button started an attack (thief shot, red horns threw fire, turtle spun, alien, foot clan and bowser attacked) or did
  nothing (pig). They now hold their guard as long as the button is down, stop blows, shots and thrown things like the
  normal characters, and the guard breaks after the same damage. New `enemyGuard` in `src/jutsu.bb`; the picture comes from
  their own sprites (`portGuardPic` in `src/port.bb`).
- **BLOCK + left / right is a dodge for every enemy fighter**, with the time, distance and protection of the normal
  characters (`enemyDodge`). Before, it dropped the guard and attacked; only thug and gray ninja had a dodge.
- Fixed: the **JUTSU** button did not work for alien, foot clan and bowser (the attack that BLOCK started came first).
- CPU opponents in VS block and dodge with them too. The enemies you meet in Adventure are unchanged.
- Online: enemy fighters and bayu need 1.11.4 on every phone of the room.
- versionCode 16, versionName 0.96-android1.11.4.
- Server picker: choosing the server that is already shown now keeps it (it no longer switches to the
  lowest ping by itself afterwards).
- Fixed: "needs 1.11.3" in the fighter picker of the online room ran over the tiles next to it.
- Fixed: `build_web.sh` failed at the link step since 1.10 (the rollback code was not linked).
- Workflow **sign release**: signs the release APK on GitHub with the key stored as repository secret.
- README rewritten for 1.11, new screenshots with the current touch controls (phone and tablet).
- `server/lobby_server.py` (own server): at most 500 connections, a client that does not read is disconnected instead of
  filling the memory, and odd numbers or too long lines no longer raise an error.

## 1.11.3 – 2026-12-24
- **THROW works for every enemy fighter**: next to a rival they catch him and slam or throw him (11-16 damage). Before, ten
  of them gave a normal attack. Slams: pig (jumps and lands on him), foot clan (over the shoulder), bowser, thief; throws:
  alien (three bites first), shredder (lifts him with the claws), thug (three knees), red horns (sets him on fire), turtle
  (whirls him around), joker (hands him a bomb). Venom and gray ninja had theirs already.
- **DOWN + SPECIAL is a move of its own for every enemy fighter**. Before, it was the same as SPECIAL or the low attack.
  Pig *stampede*, alien *acid spray*, foot clan *smoke step*, shredder *cutting wave*, thug *cartwheel*, red horns *fire trap*,
  bowser *flame breath*, thief *covering fire*, turtle *shell dash*, joker *laughing gas*, venom *creeping spikes*. Gray ninja
  keeps his dash.
- CPU opponents in VS use both. The enemies you meet in Adventure are unchanged. Code: `enemyThrow` and `enemyDown` in
  `src/jutsu.bb`.
- Online: enemy fighters and bayu need 1.11.3 on every phone of the room (their moves changed).
- versionCode 15, versionName 0.96-android1.11.3.

## 1.11.2 – 2026-12-24
- **UP + SPECIAL is a real rising attack for every enemy fighter now**, as for the normal characters: about 88 pixels up
  (heroes 59-82), through thin platforms, from the floor or in the air, steerable, once per jump. Before, pig, red horns,
  thief, turtle and joker did not leave the floor at all and foot clan, alien, shredder, thug and venom only a little.
  Each has its own version (`enemyRise` in `src/jutsu.bb`). Gray ninja keeps his sword spin (82 pixels). The enemies you
  meet in Adventure are unchanged; CPU opponents in VS can use it to get back on the stage.
- **Fixed: bayu's whirlwind could hang the match** when several fighters were caught in it. Every hit stops the attacker
  for a moment and only one fighter could be hit per picture, so with a crowd the stops never ended. The jutsu now runs on
  and hits everybody in it at once; it always takes the same time. Other moves of bayu and the enemy fighters stop at
  most four times.
- Online: enemy fighters and bayu need 1.11.2 on every phone of the room (their moves changed).
- versionCode 14, versionName 0.96-android1.11.2.

## 1.11.1 – 2026-12-24
- **Touch controls no longer cover the picture on tablets** (found on a Redmi Pad 2, 11 inch 16:10). Buttons are now
  measured in millimetres instead of a share of the screen height, so they are thumb-sized on a tablet too. Where the
  bars beside a full-height picture are too narrow, the picture gets a little smaller instead of being covered:
  - 16:10 and 3:2 tablets: controls beside the picture and a bit higher up, where the thumbs are;
  - 4:3 tablets and foldables: controls below the picture;
  - 16:9 to 19.5:9 phones: next to nothing is covered any more; 20:9 phones look as before.
- With a game pad connected the controls disappear and the picture uses the whole height, as before.
- New **Options > button size**: small / normal / large (saved).
- versionCode 13, versionName 0.96-android1.11.1.

## 1.11.0 – 2026-12-24
- **Every enemy fighter has its own jutsu** (JUTSU button = BLOCK + SPECIAL with a full bar), `src/jutsu.bb`:
  pig *boulder roll*, alien *acid rain*, foot clan *smoke ambush*, shredder *steel tempest*, thug *street fury*, red horns
  *inferno pillars*, bowser *lava quake*, thief *lead storm*, turtle *shell ricochet*, joker *bomb carnival*, venom
  *black eruption*, gray ninja *thunder blade*. Before, the button gave them a normal attack (gray ninja: the stars of
  gaiden). They get the big picture at the start too, and the name of the move is shown (also for bayu).
  - The moves look for the floor, so nobody dashes off a ledge and spikes, fire and lightning stand on the right step.
  - CPU enemies use them as well when their bar is full. In Adventure these are in practice the bosses (Venom, Shredder,
    Bowser); their jutsu does two thirds of the damage.
  - Fixed: normal attacks of alien, foot clan, red horns, bowser, thief and joker emptied their own super bar, so it never
    got full, and hits with bullets, fire, acid and bombs now fill it too (thief and red horns have nothing else).
  - New effects (dark spikes, lightning, dust, acid, claw cuts, blade wave, bombs) are drawn by `tools/mkfx.py`.
- **Epic Online Services removed**: the "epic online" button, `net_eos.cpp`, the SDK steps in `build_android.sh` and in
  `MHActivity`, the `eos_*` settings. Online play uses the online servers (or your own VPS relay). An old `online.cfg` with
  `backend = eos` opens the online servers.
- Online: enemy fighters and bayu need 1.11 on every phone of the room (their moves changed).
- versionCode 12, versionName 0.96-android1.11.

## 1.10.0 – 2026-12-24
- **Online play without the input lag: rollback netcode.** Your own buttons work at once (0 frames on a good connection,
  1-5 on a slow one; before 5-12). The game guesses what the others do until their input arrives and corrects itself
  when the guess was wrong. Button press to picture, measured with the real server code and artificial network delay:
  20 ms one way per player 136 ms -> 13 ms, 80 ms one way 250 ms -> 66 ms.
  - `tools/bb2cpp.py` lists every variable that can change in a match (`bb_visit_state`), `runtime/net/rollback.cpp`
    keeps the last 16 states (444 KB each), the game's own main loop simulates the corrected frames again, muted.
  - The phones level their clocks, so nobody runs ahead; super moves, players who leave and the end of a match are
    handled. Checksums are compared on frames whose input is known.
  - Used when everybody in the room has 1.10; with older versions and the current web version the old lockstep is used.
    `rollback = 0` in `online.cfg` switches it off.
- Button changes are sent at once instead of waiting for the next packet; the packet limit of the server is kept, no
  server update needed. The network thread wakes up at once when there is something to send (was up to 4 ms).
- Android: Wi-Fi low latency mode while online (new permission `WAKE_LOCK`, only used for this).
- **All modes:** the buttons are read after waiting for the next frame, not before (26 ms -> 11 ms).
- Fixed: when the player in slot 1 left an online match, the others lost control of their fighter to the CPU.
- Online HUD: "input N ms" shows the current delay of your own buttons.
- Test hooks (desktop): `MH_SYNCTEST=n` rolls back n frames every frame and names any variable that differs,
  `MH_NOROLL=1` forces lockstep, `MH_NPLOG=1` logs checksums and rollback statistics.
- versionCode 11, versionName 0.96-android1.10.

## 1.9.0 – 2026-12-24
- **Touch controls for small phones** (for example Xiaomi 14): the D-pad is now four big separate keys (UP, DOWN, LEFT,
  RIGHT) with wider zones for the main directions, and touches anywhere on the lower left panel count. The eight action
  buttons stand in two columns on the right (ATTACK / JUMP / SPECIAL / BLOCK radius 51, the others 43, were 48 and 36).
- **Credits screen** (it was empty in the 0.96 source): original game (C) MHman, port by richardyusan with the GitHub
  links, third-party characters, software used. Also shown after the last adventure stage.
- **Last boss (Venom, stage 50)**: the web grab is a real grab now. The caught player follows the hand (held, lifted, over
  the head, slammed on the floor). Before, the slam sprites played without holding anybody. The hit lines of the jaw
  lunge, claw uppercut and air claw lie on the drawn arm / jaws.
- **Thug (yellow vest)**: the punch shows the stretched arm when it hits (it showed the arm drawn back), the "kick" that
  used the punch picture became a one-two punch, plus knee, jumping knee and dodge roll. **Shredder**: claw attacks and
  hit lines match the sprites.
- **Enemy fighters on/off** (Options > use enemies, CHEATS, or the ENEMIES button on the main menu): play as 12 enemies in
  Adventure, VS and online. Online, everybody in the room needs 1.9; otherwise the ten classic fighters are offered.
- **New fighter: BAYU**, an original pencak silat wind fighter (character 11, always open): `src/bayu.bb`, sprites drawn by
  `tools/mkbayu.py` into `port_assets/`.
- CPU players in VS are picked from all open fighters.
- versionCode 10, versionName 0.96-android1.9.

## 1.8.0 – 2026-11-04
- **MULTIPLAYER ONLINE now opens the online servers** (Cloudflare Worker, the same rooms as the web version): 4 servers
  (Asia Tenggara, Asia Timur, US, Eropa) with ping and players online, 3 public rooms per server, private rooms with a
  code, recent rooms. Android, Windows, Linux and browser players play together.
- Lobby buttons: **server** (server picker), **epic online** (switches to the Epic Online Services lobby, **online
  servers** switches back), **name** (keypad); **enter room code** opens a keypad (a keyboard works too).
- New native WebSocket + TLS client (`runtime/net/ws_client.cpp`, Mbed TLS, built-in root certificates).
- versionCode 9, versionName 0.96-android1.8.

## 1.7.0 – 2026-11-04
- Main menu **CHEATS** page: INFINITE HEALTH, INFINITE JUTSU (Adventure mode) and UNLOCK ALL CHARACTERS + MAPS as
  ON/OFF items that the mouse (PC, web), the touch screen and the pads can click.
- Online match: every player is shown at the bottom of the screen with a connection light (green connected, yellow
  slow, red left, grey CPU) and the ping.
- Online match: when a player leaves (ESC, app closed, connection gone) everybody sees "<name> left the room" and the
  CPU plays on for that player. The phones that remain agree on the same frame for the hand-over (every phone reports
  the last input it has of that player), so matches with 3-4 players go on in sync. Before, a lost player stopped the
  match for everybody.
- Online room: the host picks the stage from a grid of stage pictures (like the fighter picker); the chosen stage is
  shown as a small picture in the room.

## 1.6.0 – 2026-11-03
- New touch buttons, same size as THROW / JUTSU: **UP+SP** above THROW (hold UP + SPECIAL, the game's "up special")
  and **DN+SP** above JUTSU (hold DOWN + SPECIAL, "down special").
- Main menu: **INFINITE HEALTH** and **INFINITE JUTSU** switches (each on/off, remembered) for Adventure mode only.
- Fixed: after remapping the keys in Options > Controls the touch buttons could stop working and the fighter did not
  react. Touch buttons and pads now act on the player directly, independent of keys.cfg; ESC during key setup keeps
  the old key.
- Fixed: with several Bluetooth/USB controllers all of them controlled player 1. Each pad now has its own player
  (first pad used = player 1, second = player 2 ... up to 4), in the game and in the menus (players 2-4 move their
  pointer with their pad).
- versionCode 7, versionName 0.96-android1.6.

## 1.5.0 – 2026-11-01
- **Ping indicator in online matches**: signal bars and ms at the bottom centre of the screen (for the host the
  slowest player, for the others their ping to the host).
- **Character picker that works**: "[change]" under your name opens a grid with the 10 fighters; the room shows
  every player's fighter. (In 1.4.0 the button was outside the lobby's button range, so taps were ignored.)
- **Lives selector**: the host chooses 1–9 lives per player (LIVES button, shared through the Epic lobby).
- versionCode 6, versionName 0.96-android1.5.

## 1.4.0 – 2026-11-01
- **Real-time online matches.** After START the match is played online: every player controls their own
  fighter and sees the others live. Deterministic lockstep: phones exchange only buttons (one 15-bit mask per
  frame, input delay 3–12 frames from the room's pings) over Epic P2P or the VPS relay, with a per-second state
  checksum. ESC twice leaves (the CPU plays on for you); lost connections return to the lobby. Tested with two
  clients on Epic's live servers: identical checksums for whole matches.
- Room: pick your character (tap the button next to your name), the host picks the stage (or random).
- Fixed: some adventure enemies never attacked. **Venom** (the monster of stage 50), **Shredder**, **Thug** and
  **Pig** had empty move functions in the 0.96 source, so after their first attack command they froze in the
  attack state. They now have full move sets made from their existing sprites (Venom: long tongue lunge, claw
  uppercut, web whip, air claw), and their attack distances match the new moves.
- Native code built with `-ffp-contract=off` (identical float maths on every CPU, needed for online play).
- Linux test runner: `click` script command (desktop mouse).
- versionCode 5, versionName 0.96-android1.4.

## 1.3.0 – 2026-11-01
- **Epic Online Services** backend for MULTIPLAYER ONLINE (`runtime/net/net_eos.cpp`): anonymous device-id
  login (no Epic account), room list from EOS lobby search, create / join / leave, READY and ping as lobby member
  attributes, START with a shared seed through lobby attributes, P2P (NAT traversal / Epic relays) for ping and
  game data. Tested host + guest against Epic's live servers.
- Android build links the EOS SDK when `third_party/eos` is present (`tools/setup_eos.py` unpacks Epic's zips,
  `tools/fetch_android_deps.py` gets the androidx libraries): `libEOSSDK.so` for arm64-v8a and x86_64, EOS Java
  classes + resources, manifest entries. armeabi-v7a (no Epic library) keeps the demo lobby.
- `MHActivity` loads `libEOSSDK` and calls `EOSSDK.init`. Extra permissions: `ACCESS_NETWORK_STATE`,
  `ACCESS_WIFI_STATE`.
- `config/online.local.cfg` (git-ignored, template `online.local.cfg.example`) holds the EOS credentials and
  overrides `online.cfg`.
- Online services keep ticking outside the lobby (`net_background_tick`), so leaving a room after START completes.
- Needs Android build-tools 35+ when EOS is included. APK ~32 MB.
- versionCode 4, versionName 0.96-android1.3.

## 1.2.0 – 2026-11-01
- **UNLOCK ALL** now also opens all 50 Adventure maps and the CTF maps (only maps whose files exist in the
  current mod). Added inside the original cheat in `menus.bb`, marked `;[android port]`.
- **JUTSU** touch button (shuriken icon, above-left of BLOCK): one tap holds BLOCK and presses SPECIAL on the
  next frame, which the game reads as its super move (`superKey`). BLOCK is released when the finger lifts.
- Bigger touch controls: action buttons radius 48 (was 40), THROW/JUTSU 36 (was 30), D-pad radius 108 (was 92),
  3x pixel-art icons on the big buttons.
- Overlapping presses are counted per action, so BLOCK + JUTSU (or touch + gamepad) never release a key early.
- versionCode 3, versionName 0.96-android1.2.

## Web version
- The game builds to WebAssembly and runs in the web browser (`build_web.sh`, `runtime/web_main.cpp`,
  `web/shell.html`). Keyboard, mouse, gamepad, touch controls, sound, saves in IndexedDB, 54 fps.
- Runtime: `rt_mouse()` for a real desktop mouse (pointer moves without a click).
- 1.2.0: `build_web.sh` also compiles the online layer and `.decls`; the relay backend falls back to
  the demo in the browser.

## 1.1.0 – 2026-10-29
- **UNLOCK ALL** touch button on the main menu: plays the game's own cheat (Backspace ×5, Enter) and
  confirms with a message. Unlocks all characters and VS stages.
- **MULTIPLAYER ONLINE** in the main menu: lobby with room list (players, ping), create / join room,
  member list with ping and READY state, START (host) with a 3-second countdown.
  - Pluggable network layer (`runtime/net/`): offline **demo** backend, **VPS relay** backend (TCP)
    with `server/lobby_server.py` for an Oracle Cloud free VM, **Epic Online Services** P2P skeleton.
  - Settings in `config/online.cfg`; guide in `docs/ONLINE.md`.
  - After START the room plays a local VS match with a shared seed; synchronised netplay comes later.
- **Redesigned touch controls**: about 30% bigger buttons with pixel-art icons and labels, shaded
  style, cross-shaped D-pad, ESC / OK pills, closest-button hit testing with a margin.
  Fighting controls are hidden in the online lobby so they never cover its buttons.
- Transpiler: Blitz3D-style `.decls` files (`runtime/decls/`) declare new native functions.
- `INTERNET` permission added (online lobby). versionCode 2, versionName 0.96-android1.1.

## 1.0.1 – 2026-10-24
- On-screen controls labelled in English (ATTACK, JUMP, SPECIAL, BLOCK, THROW, ESC, OK).
- Fixed: Options → Controls → CONFIG ignored touch/Android input while waiting for a key.
- Fixed: game ran at ~95 fps on Android; it now runs at its original PC speed (54 fps game timer)
  and the display is hard-capped at 60 fps. Current FPS is logged to logcat.

## 1.0.0 – 2026-10-24
- First Android build of MultiHero 0.96.
- Blitz BASIC → C++ transpiler (`tools/bb2cpp.py`) and portable 2D Blitz runtime.
- Android backend: NativeActivity, OpenGL ES 2 (sharp-bilinear scaling), AAudio, touch controls,
  hardware keyboard and gamepad support, immersive full screen.
- Headless Linux backend with scripted input and screenshots for testing.
