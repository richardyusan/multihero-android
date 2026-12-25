# Multiplayer online

Main menu → **MULTIPLAYER ONLINE** opens the lobby of the **online servers** – the same rooms as the
web version ([multihero-web](https://github.com/richardyusan/multihero-web)), so Android, Windows,
Linux and browser players meet in one lobby.

> **Status (v1.11.0):** real-time online matches through the **online servers** (Cloudflare Worker,
> default) or your own VPS relay. Epic Online Services was removed in 1.11.0. See
> [Real-time online matches](#real-time-online-matches-netplay).

## Architecture

```
src/online.bb            lobby screen (Blitz, uses the game's font/buttons/pointers)
      │  Net* functions, declared in runtime/decls/net.decls
      ▼
runtime/net/net.cpp      reads online.cfg, picks a backend, implements the Net* functions
      │  class NetBackend (runtime/net/net.h)
      ├── net_worker.cpp "Server 1-4": rooms on the Cloudflare Worker      (default)
      │     └── ws_client.cpp   WebSocket + TLS (Mbed TLS) client of the native builds;
      │                         the web build uses the browser's WebSocket
      ├── net_relay.cpp  "vps relay": TCP client for server/lobby_server.py
      └── net_demo.cpp   "demo (offline)": fake rooms and bots, no network - UI testing
```

The Blitz code never knows which service is used, so adding a backend only touches `runtime/net/`.

### Choosing the backend: `config/online.cfg`

The file is copied into the game data. A copy in the app's data folder overrides it.
`config/online.local.cfg` (not in git, for secrets) is read afterwards and overrides single keys.

| Key | Meaning |
|---|---|
| `backend` | `auto` (`worker` if `server` is a web address, `relay` for a host name, otherwise demo), `worker`, `relay`, `demo`. `eos` in an old file is read as `auto` |
| `server`, `port` | Worker address (`https://…`) or lobby server address for `relay` (default port 7777) |
| `name` | player name; empty = random `player1234`, remembered on the device (the **name** button changes it) |

## Online servers (Cloudflare Worker) – default

Rooms are hosted by a small [Cloudflare Worker](https://github.com/richardyusan/multihero-server)
(one Durable Object per room, it only relays messages); the game runs on every device.
Server: `https://multihero-server.multihero-web.workers.dev`.

| Lobby | Region | Public rooms | Private codes |
|---|---|---|---|
| Server 1 – Asia Tenggara | `apac-se` | `SPUB1`–`SPUB3` | `S…` |
| Server 2 – Asia Timur | `apac-ne` | `NPUB1`–`NPUB3` | `N…` |
| Server 3 – US | `enam` | `UPUB1`–`UPUB3` | `U…` |
| Server 4 – Eropa | `weur` | `EPUB1`–`EPUB3` | `E…` |

### Playing with friends

1. **MULTIPLAYER ONLINE** shows the rooms of one server: PUBLIC ROOM 1–3 (players x/4, host, ping,
   "playing" while a match runs), **enter room code** and rooms you used recently. Tap a public room
   twice (or select it + JOIN ROOM) to join whoever is there.
2. The **server** button at the bottom opens the server picker (ping and players online per server;
   the choice is remembered, the first time the lowest ping is chosen).
3. **CREATE ROOM** makes a private room; its code (e.g. `SKX4P`) is the room's title. Friends choose
   **enter room code** and type it on the keypad (a keyboard works too). Browser players can also
   use the invite link of the web version (`…/multihero-web/?room=SKX4P`).
4. **name** changes the name shown to the others.
5. In the room everybody picks a character, the host picks stage and lives; READY, then START.
   After the match everybody comes back to the same room.

### How the native builds connect

The web version uses the browser's WebSocket. Android, Windows and Linux use
`runtime/net/ws_client.cpp`: a WebSocket (RFC 6455) and HTTP client with one thread per connection,
TLS by **Mbed TLS** 3.6 (`tools/fetch_mbedtls.py` downloads it, the build scripts compile it) and the
Mozilla root certificates compiled in (`runtime/net/ca_roots.inc`, made by `tools/mkcaroots.py` from
certifi), so no system certificate store is needed. `net_worker_native.inc` turns the server's JSON
into the same event lines the web version's JavaScript produces, so `net_worker.cpp` is shared.

Protocol details (messages, rate limits, the public-room probes): see
[docs/ONLINE.md of multihero-web](https://github.com/richardyusan/multihero-web/blob/main/docs/ONLINE.md).

## Option A – own server on an Oracle Cloud free VPS (ready to use)

`server/lobby_server.py` is a single-file Python 3 server with no dependencies. It keeps the room
list, ready flags and pings, starts matches with a shared seed, and relays game messages between
the players of a room. One small VM handles hundreds of players in the lobby.

### 1. Create the VM

1. Sign up at cloud.oracle.com ("Always Free" resources need no payment, but a card is asked for verification).
2. **Compute → Instances → Create instance**: image *Canonical Ubuntu 22.04/24.04*, shape
   *VM.Standard.E2.1.Micro* (AMD, always free) or *VM.Standard.A1.Flex* (Ampere, always free).
   Download the SSH key.
3. Note the **public IP**.

### 2. Open the port (two places)

1. **Networking → Virtual cloud networks → your VCN → Security lists → Default → Add ingress rule**:
   source `0.0.0.0/0`, IP protocol TCP, destination port `7777`.
2. Oracle's Ubuntu images also block ports in the VM's own firewall:
   ```bash
   sudo iptables -I INPUT 6 -m state --state NEW -p tcp --dport 7777 -j ACCEPT
   sudo netfilter-persistent save
   ```

### 3. Install and run the server

```bash
ssh -i oracle.key ubuntu@<public-ip>
sudo mkdir -p /opt/multihero && sudo chown ubuntu /opt/multihero
# copy server/lobby_server.py to /opt/multihero (scp, or paste it)
python3 /opt/multihero/lobby_server.py --port 7777        # quick test, Ctrl+C to stop
```

Run it permanently with systemd (file included as `server/multihero-lobby.service`):

```bash
sudo cp multihero-lobby.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now multihero-lobby
journalctl -u multihero-lobby -f          # live log
```

### 4. Point the game at it

Edit `config/online.cfg` before building:

```
backend = relay
server = <public-ip or domain>
port = 7777
```

Rebuild the APK. Test with one phone by running the test player on your PC:

```bash
python3 server/test_bot.py --server <public-ip> --create     # bot creates a room, the phone joins it
python3 server/test_bot.py --server <public-ip>              # bot joins the phone's room and gets ready
```

### Protocol (version 1)

Plain text over TCP, one message per line, fields separated by TAB.

| Client → server | Server → client |
|---|---|
| `HELLO name proto` | `WELCOME id online` |
| `LIST` | `ROOMS n` + n × `ROOM id name host players max open hostping` |
| `CREATE name max` | `JOINED roomid roomname` |
| `JOIN roomid` | `MEMBERS n` + n × `MEMBER id name ready ping host` (sent on every change) |
| `LEAVE` | `LEFT` |
| `READY 0/1` | `START seed` (host started, everybody ready, 2+ players) |
| `START` | `PONG clientms online` |
| `PING clientms lastrtt` | `MSG fromid hexdata` (relayed game data) |
| `MSG hexdata` | `ERROR text` |

Ping shown in the room list = your ping to the server + the host's ping to the server (the path
game data takes through the relay).

Security notes: there are no accounts or passwords; names are free text (max 16 chars) and rooms
are public. Messages are not encrypted. Fine for playing with friends; put it behind TLS
(e.g. stunnel) and add authentication before a public launch.

## Adding another backend

1. Create `runtime/net/net_mything.cpp` with a class derived from `NetBackend` (`net.h`) and
   implement: `connect`, `disconnect`, `update` (called every frame), `refreshRooms`,
   `createRoom`, `joinRoom`, `leaveRoom`, `setReady`, `startMatch`, `sendGame`.
2. Keep the shared fields up to date: `state`, `ping`, `onlineCount`, `rooms`, `members`
   (with `me`/`host`/`ready`/`ping`), `roomName`, `lastError`; call `beginCountdown(seed, now)`
   when the match starts and push received game data to `inbox`.
3. Register it in `net_create_backend()` in `net.cpp` and pick it in `online.cfg`.

`build_android.sh` and `scripts/test_linux.sh` compile every `runtime/net/*.cpp` automatically.

## Real-time online matches (netplay)

Since v1.4.0 the match after START is played **online in real time**: every player controls their
own fighter on their own phone and sees the others move.

**In the room**: tap **[change]** under your name to open the fighter grid and pick a character
(bayu and the enemy fighters need 1.11.4 on every phone in the room); the host taps **LIVES** (1–9) and **STAGE** (one of the 15 VS stages or *random*). When the
host presses START (everybody READY) all phones load the same stage. Rules online: death match,
items on, no team attack. During the match the bottom centre shows your slot and the ping (bars +
ms). ESC (the ESC button) twice leaves the match; the CPU then plays on for you.

### Rollback (since 1.10)

When every player in the match runs 1.10 or newer ("V" message at the start), nobody waits for the others any more:

1. My buttons are used after `delay` frames (0 on good connections, at most 5) and sent at once when they change.
2. For players whose input is still on its way the game guesses that they keep holding what they held.
3. When the real input differs, `NetRollTop` (top of the main loop) restores the state from before that frame and the
   main loop simulates the frames since then again, muted: no drawing, no waiting, no button reading, only sounds that
   were not played yet. This takes about 0.04 ms per frame on a PC.
4. "T" messages carry each phone's frame number; the one that is ahead makes its frames a little longer.
5. More than 12 frames without input: the game waits, as in lockstep.

The state is found automatically: `tools/bb2cpp.py` writes `bb_visit_state()` with every variable that can be assigned
while a match runs. New code in the `.bb` files needs nothing special, as long as it does not use the time
(`MilliSecs`) or read buttons outside `Getinput`. Check with `MH_SYNCTEST=7 build/mh_linux` in the demo lobby: every
frame is simulated twice and the first variable that differs is named in the log.

With an older version, or the web version until it is rebuilt with this code, the match uses plain lockstep:

### How it works: deterministic lockstep

The game logic of MultiHero is deterministic: with the same random seed and the same buttons it
always produces the same fight (the random generator is `mt19937`, the logic never reads the clock,
the native code is compiled with `-ffp-contract=off` so float maths is identical on every CPU).
So, like many fighting games, the phones only exchange **buttons**, not positions:

1. `onlineStartMatch()` (`src/online.bb`) freezes the player list (`NetPlayPrepare`), sets the
   same players, characters, stage and rules on every phone and skips the menus.
2. Before the first frame `npBegin()` seeds the random generator with the room's seed and resets
   AI / hit state left from earlier local games.
3. Every frame, inside `Getinput`, `npSync()` packs the buttons this phone read for player 1
   (touch, keyboard or pad) into a 15-bit mask and sends it for frame *now + delay*. It then waits
   until the masks of all players for the current frame are there (`NetPlayReady`) and writes
   them into each player's key arrays, so every phone simulates exactly the same frame.
4. The delay (3–12 frames, ~55–220 ms) is chosen by each phone from the pings in the room
   (`NetPlayDelay`), so a normal connection never has to wait.
5. Once per second the phones compare a checksum of positions, life and the random generator
   (`NetPlayCheck`); a difference shows **out of sync!** in the corner (should never happen).

Messages (`I<seed>:<frame>,<mask>`, `C<seed>:<frame>,<sum>`) go through `NetSendGame`, i.e. the
online servers or the VPS relay – the netplay layer (`runtime/net/net.cpp`) works with any
backend. Demo bots are CPU fighters.

| Situation | What happens |
|---|---|
| A player presses ESC twice | their slot gets a "left" flag at an agreed frame; from that frame the CPU plays it on every phone |
| Connection slow | the game waits and shows *waiting for players… n*; it continues when the data arrives |
| A player disappears (app closed, no network) | as soon as the player is gone from the room, or after 15 s without data: every remaining phone reports the last input it has of that player (`L` message, the inputs are forwarded with `R`), all use the highest frame, and from the next frame the CPU plays that player – the same frame everywhere, so the match goes on in sync. Everybody sees "<name> left the room". |
| This phone was offline too long | the others hand its player to the CPU; this phone stops the match: "connection too slow - you left the match" |
| Match over | normal results screen, then back to the online lobby |

Tested with two clients: identical checksums for whole matches with
random button mashing by both players, ESC/leave and lost connection.

Limits: up to 4 players, VS death match only, no rejoin after leaving, the app must stay in the
foreground during a match (in the background the others wait and then stop).
