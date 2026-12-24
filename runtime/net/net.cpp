// SPDX-License-Identifier: MIT
// net.cpp - Net* functions for the Blitz code (see runtime/decls/net.decls), config loading
// and backend selection.
//
// online.cfg (bundled with the assets, can be overridden by a copy in the app's data folder):
//   backend = auto | demo | relay | worker | eos
//             auto: "worker" when "server" is a web address (https://...), "relay" for a
//             plain host name, "demo" when no server is set
//   server  = https://multihero-server.example.workers.dev   (worker backend, web build)
//             my-vps.example.com                             (relay backend)
//   port    = 7777
//   name    = player name (default: random "player1234", remembered in online_name.txt)
//   max_players = 4
//   eos_*   = Epic Online Services settings (see docs/ONLINE.md)
// online.local.cfg (not in git) is read afterwards and overrides single keys.
#include "net.h"
#include "rollback.h"
#include <cstdlib>
#include <climits>
#include <cmath>
#include "../bbrt.h"
#include "../platform.h"

#include <algorithm>
#include <chrono>
#include <cstdio>
#include <map>
#include <memory>
#include <random>

NetBackend *net_create_demo();
NetBackend *net_create_relay();
NetBackend *net_create_worker();  // nullptr outside the web build (needs the browser's WebSocket)
NetBackend *net_create_eos();   // nullptr when built without MH_WITH_EOS
bool net_worker_ask_code();     // "enter room code" was chosen (native builds, net_worker.cpp)

// The backend is deleted only by NetShutdown, never by the static destructors at exit: other
// files' globals (the worker's socket queues, the EOS platform) may already be gone by then.
struct NetHolder {
  NetBackend *p = nullptr;
  NetBackend *get() const { return p; }
  NetBackend *operator->() const { return p; }
  explicit operator bool() const { return p != nullptr; }
  void reset(NetBackend *n = nullptr) { delete p; p = n; }
};
static NetHolder g_net;
static std::string g_init_note;          // shown as "error" text when we fell back to another backend
static int g_last_sender = 0;
void bb_netplaysend(int frame, int mask);

int64_t net_now_ms() { return plat_ms(); }

// Services that live for the whole process (EOS) register a tick here; it runs every frame
// (bb_flip) while no backend is active, so pending requests such as "leave lobby" still finish.
void (*g_net_background_tick)() = nullptr;
void (*g_plat_low_latency)(bool on) = nullptr;   // set by the OS backend (Android: Wi-Fi low latency mode)
void net_background_tick() {
  if (!g_net && g_net_background_tick) g_net_background_tick();
}

static std::string trim(const std::string &s) {
  size_t a = s.find_first_not_of(" \t\r\n"), b = s.find_last_not_of(" \t\r\n");
  return a == std::string::npos ? std::string() : s.substr(a, b - a + 1);
}

static void load_config_file(NetConfig &c, const char *file) {
  int f = bb_readfile(file);
  if (!f) return;
  while (!bb_eof(f)) {
    std::string line = bb_readline(f);
    size_t h = line.find('#');
    if (h != std::string::npos) line = line.substr(0, h);
    size_t eq = line.find('=');
    if (eq == std::string::npos) continue;
    std::string k = bb_lower(trim(line.substr(0, eq))), v = trim(line.substr(eq + 1));
    if (!k.empty()) c.values[k] = v;
  }
  bb_closefile(f);
}

// online.cfg is public (in git); online.local.cfg holds private values such as the EOS client
// secret, is not committed (.gitignore) and overrides online.cfg key by key.
static NetConfig load_config() {
  NetConfig c;
  load_config_file(c, "online.cfg");
  load_config_file(c, "online.local.cfg");
  return c;
}

static std::string clean_name(std::string n, size_t limit = 16) {
  std::string out;
  for (char ch : n) {
    unsigned char c = (unsigned char)ch;
    if (c < 32 || c == 127) continue;
    out += (char)c;
  }
  if (out.size() > limit) out.resize(limit);
  return out;
}

static std::string load_player_name(const NetConfig &c) {
  std::string n = clean_name(c.get("name"));
  if (!n.empty()) return n;
  int f = bb_readfile("online_name.txt");
  if (f) {
    n = clean_name(trim(bb_readline(f)));
    bb_closefile(f);
    if (!n.empty()) return n;
  }
  std::mt19937 r((uint32_t)std::chrono::steady_clock::now().time_since_epoch().count());
  n = "player" + std::to_string(1000 + r() % 9000);
  f = bb_writefile("online_name.txt");
  bb_writeline(f, n);
  bb_closefile(f);
  return n;
}

NetBackend *net_create_backend(const std::string &kindIn, std::string &note) {
  std::string kind = kindIn;
  if (kind == "eos") {
    if (NetBackend *b = net_create_eos()) return b;
    note = "epic sdk not built in - using demo";
    kind = "demo";
  }
  if (kind == "worker" || kind == "cloudflare") {
    if (NetBackend *b = net_create_worker()) return b;
    note = "online servers not available - using demo";
    return net_create_demo();
  }
  if (kind == "relay") {
    if (NetBackend *b = net_create_relay()) return b;
    note = "vps relay not available on this platform - using demo";
  }
  return net_create_demo();
}

// ------------------------------------------------------------------ Net* builtins

static NetBackend *net() { return g_net.get(); }
static bool idx_ok(int i, size_t n) { return i >= 1 && (size_t)i <= n; }

// backend chosen in the lobby (NetSwitch "eos" / "worker"); empty = the one of online.cfg
static std::string g_kind_override, g_kind;

int bb_netinit() {
  if (g_net) return 1;
  if (g_plat_low_latency) g_plat_low_latency(true);
  NetConfig cfg = load_config();
  std::string kind = bb_lower(cfg.get("backend", "auto"));
  if (!g_kind_override.empty()) kind = g_kind_override;
  if (kind == "auto") {
    std::string srv = bb_lower(cfg.get("server"));
    if (srv.empty()) kind = "demo";
    else if (srv.compare(0, 4, "http") == 0 || srv.compare(0, 2, "ws") == 0) kind = "worker";
    else kind = "relay";
  }
  if (kind == "cloudflare") kind = "worker";
  g_kind = kind;
  g_init_note.clear();
  g_net.reset(net_create_backend(kind, g_init_note));
  g_net->cfg = cfg;
  g_net->playerName = load_player_name(cfg);
  g_net->connect();
  return 1;
}
void bb_netshutdown() {
  if (!g_net) return;
  if (g_plat_low_latency) g_plat_low_latency(false);
  g_net->disconnect();
  g_net.reset();
}
void bb_netupdate() {
  if (g_net) g_net->update(net_now_ms());
}
BStr bb_netbackendname() { return net() ? net()->name() : "none"; }
BStr bb_netstatus() {
  if (!net()) return "offline";
  switch (net()->state) {
    case NET_OFFLINE: return "offline";
    case NET_CONNECTING: return "connecting";
    case NET_ONLINE: return "online";
    case NET_IN_ROOM: return "in room";
    case NET_STARTING: return "starting";
    case NET_IN_MATCH: return "in match";
    case NET_ERROR: return "error";
  }
  return "offline";
}
BStr bb_neterror() {
  if (!net()) return "";
  return net()->lastError.empty() ? g_init_note : net()->lastError;
}
BStr bb_netplayername() { return net() ? net()->playerName : ""; }
int bb_netping() { return net() ? net()->ping : -1; }
int bb_netonlinecount() { return net() ? net()->onlineCount : 0; }

void bb_netrefresh() { if (net()) net()->refreshRooms(); }
int bb_netroomcount() { return net() ? (int)net()->rooms.size() : 0; }
static const NetRoom *room(int i) { return net() && idx_ok(i, net()->rooms.size()) ? &net()->rooms[i - 1] : nullptr; }
BStr bb_netroomname(int i) { auto r = room(i); return r ? r->name : ""; }
BStr bb_netroomhost(int i) { auto r = room(i); return r ? r->host : ""; }
int bb_netroomplayers(int i) { auto r = room(i); return r ? r->players : 0; }
int bb_netroommax(int i) { auto r = room(i); return r ? r->maxPlayers : 0; }
int bb_netroomping(int i) { auto r = room(i); return r ? r->ping : -1; }
int bb_netroomopen(int i) { auto r = room(i); return r && r->open ? 1 : 0; }

void bb_netcreateroom(const BStr &name, int maxPlayers) {
  if (!net()) return;
  if (maxPlayers < 2) maxPlayers = 2;
  if (maxPlayers > 4) maxPlayers = 4;
  net()->createRoom(clean_name(name.empty() ? net()->playerName : name, 24), maxPlayers);
}
void bb_netjoinroom(int i) { if (auto r = room(i)) net()->joinRoom(r->id); }
void bb_netleaveroom() { if (net()) net()->leaveRoom(); }
int bb_netinroom() { return net() && net()->inRoom() ? 1 : 0; }
BStr bb_netroomtitle() { return net() ? net()->roomName : ""; }
int bb_netishost() { return net() && net()->isHost() ? 1 : 0; }
int bb_netmembercount() { return net() ? (int)net()->members.size() : 0; }
static const NetMember *mem(int i) { return net() && idx_ok(i, net()->members.size()) ? &net()->members[i - 1] : nullptr; }
BStr bb_netmembername(int i) { auto m = mem(i); return m ? m->name : ""; }
int bb_netmemberready(int i) { auto m = mem(i); return m && m->ready ? 1 : 0; }
int bb_netmemberping(int i) { auto m = mem(i); return m ? m->ping : -1; }
int bb_netmemberishost(int i) { auto m = mem(i); return m && m->host ? 1 : 0; }
int bb_netmemberisme(int i) { auto m = mem(i); return m && m->me ? 1 : 0; }
void bb_netsetready(int r) { if (net() && net()->state == NET_IN_ROOM) net()->setReady(r != 0); }
int bb_netisready() { auto m = net() ? net()->me() : nullptr; return m && m->ready ? 1 : 0; }
int bb_netcanstart() { return net() && net()->canStart() ? 1 : 0; }
void bb_netstart() { if (net() && net()->canStart()) net()->startMatch(); }
int bb_netcountdown() {
  if (!net() || net()->state != NET_STARTING) return -1;
  int64_t left = net()->countdownEndMs - net_now_ms();
  return left <= 0 ? 0 : (int)((left + 999) / 1000);
}
int bb_netmatchstarted() { return net() && net()->state == NET_IN_MATCH ? 1 : 0; }
int bb_netmatchseed() { return net() ? (int)net()->matchSeed : 0; }
int bb_netlocalslot() { return net() ? net()->localSlot() : 0; }

void bb_netsendgame(const BStr &data) { if (net() && net()->inRoom()) net()->sendGame(data); }
BStr bb_netrecvgame() {
  if (!net() || net()->inbox.empty()) return "";
  NetGameMsg m = net()->inbox.front();
  net()->inbox.pop_front();
  g_last_sender = m.slot;
  return m.data;
}
int bb_netrecvsender() { return g_last_sender; }

// ------------------------------------------------------------------ servers / name / backend
BStr bb_netkind() { return net() ? g_kind : ""; }
// switch the lobby to another backend ("eos", "worker"; "" = the one of online.cfg)
void bb_netswitch(const BStr &kind) {
  bb_netshutdown();
  g_kind_override = bb_lower(kind);
  bb_netinit();
}
// the next NetInit uses this backend ("" = the one of online.cfg)
void bb_netchoose(const BStr &kind) { g_kind_override = bb_lower(kind); }
int bb_nethaseos() {
#ifdef MH_WITH_EOS
  return 1;
#else
  return 0;
#endif
}
// 1 = the lobby draws its own server / name / room code buttons (the web page has a bar for them)
int bb_netnativeui() {
#ifdef __EMSCRIPTEN__
  return 0;
#else
  return 1;
#endif
}
int bb_netaskcode() { return net_worker_ask_code() ? 1 : 0; }
void bb_netjoincode(const BStr &code) {
  if (net() && net()->state == NET_ONLINE && !code.empty()) net()->joinRoom(code);
}
void bb_netsetname(const BStr &name) {
  std::string n = trim(clean_name(name));
  if (n.empty()) return;
  int f = bb_writefile("online_name.txt");
  if (f) { bb_writeline(f, n); bb_closefile(f); }
  if (net()) { net()->playerName = n; net()->nameChanged(); }
}
int bb_netservercount() { return net() ? net()->serverCount() : 0; }
BStr bb_netservername(int i) { return net() ? net()->serverName(i - 1) : ""; }
int bb_netserverping(int i) { return net() ? net()->serverPing(i - 1) : -1; }
int bb_netserveronline(int i) { return net() ? net()->serverOnline(i - 1) : -1; }
int bb_netservercurrent() { return net() && net()->serverCount() > 0 ? net()->currentServer() + 1 : 0; }
void bb_netsetserver(int i) { if (net()) net()->chooseServer(i - 1); }

// ------------------------------------------------------------------ hero / stage choice
int bb_netherosupported() { return net() && net()->supportsHeroes() ? 1 : 0; }
void bb_netsethero(int hero) { if (net()) net()->setHero(hero); }
int bb_netallextended() {
  auto n = net();
  if (!n || !n->supportsHeroes() || n->members.empty()) return 0;
  for (auto &m : n->members) if (!m.me && !m.bot && !m.ext) return 0;
  return n->supportsExtended() ? 1 : 0;
}
int bb_netmyhero() { return net() ? net()->myHero : 0; }
int bb_netmemberhero(int i) { auto m = mem(i); return m ? m->hero : 0; }
void bb_netsetmap(int map) { if (net() && net()->isHost()) net()->setMap(map); }
int bb_netmatchmap() { return net() ? net()->matchMap : 0; }
void bb_netsetlives(int lives) { if (net() && net()->isHost()) net()->setLives(lives < 1 ? 1 : lives > 9 ? 9 : lives); }
int bb_netmatchlives() { return net() && net()->matchLives >= 1 ? net()->matchLives : 3; }

// ------------------------------------------------------------------ netplay (lockstep + rollback)
// Every phone runs the same deterministic simulation (same seed, same stage, same characters)
// and only the players' buttons travel over the network: each frame a player sends the input
// it will use "delay" frames later, and nobody simulates frame F before it has the input of
// every human player for F. Messages ("I<token>:<frame>,<mask>" and "C<token>:<frame>,<sum>")
// go through NetBackend::sendGame, so it works with every backend (Epic P2P, VPS relay).
namespace {
struct NetPlay {
  bool on = false;
  std::string token;                          // match id: messages of older matches are ignored
  int players = 0, local = 0, delay = 4;
  std::vector<std::string> ids;               // slot -> member id, fixed for the whole match
  std::vector<bool> human, active;            // active = we still wait for this slot's input
  std::vector<std::map<int, int>> masks;      // slot -> frame -> mask
  std::map<int, uint32_t> myCheck;            // frame -> local checksum
  std::map<std::pair<int, int>, uint32_t> peerCheck;  // (slot, frame) -> checksum
  int desyncFrame = -1;
  int64_t lastPacketMs = 0;
  // a player that disappears in the middle of a match (app closed, network gone): every phone that
  // is left reports the last frame it has of that player's input ("L" message) and forwards those
  // inputs ("R"); when all reports are in, the highest frame is the cut: up to it the player's
  // inputs are used, after it the CPU plays that slot - the same frame on every phone.
  std::vector<bool> leaving, kicked_me;
  std::vector<std::map<int, int>> reports;    // slot -> (reporter slot -> last frame)
  std::vector<int> cut;                       // -1 = not decided
  std::vector<int64_t> lastFrom;              // ms of the last packet from each slot
  std::vector<bool> heard;                    // got anything from this slot in this match
  int curFrame = 0;
  bool kicked = false;                        // the others decided that I left
} g_np;
std::vector<NetMember> g_np_members;          // players frozen when the match started

int np_slot_of(const std::string &id) {
  for (int s = 1; s <= g_np.players; s++) if (g_np.ids[s] == id) return s;
  return 0;
}

void np_compare(int slot, int frame) {
  auto a = g_np.myCheck.find(frame);
  auto b = g_np.peerCheck.find({slot, frame});
  if (a == g_np.myCheck.end() || b == g_np.peerCheck.end()) return;
  if (a->second != b->second && (g_np.desyncFrame < 0 || frame < g_np.desyncFrame)) {
    g_np.desyncFrame = frame;
    char buf[160];
    snprintf(buf, sizeof buf, "netplay: OUT OF SYNC with slot %d at frame %d (%08x vs %08x)", slot, frame,
             a->second, b->second);
    plat_log(buf);
  }
  g_np.peerCheck.erase(b);
}

// ------------------------------------------------------------------ rollback
// Lockstep alone has to hold back every button until all phones have it (3-12 frames). With
// rollback my own buttons work after "delay" (normally 1) frames; for players whose input has not
// arrived yet the game goes on with a guess (they keep holding what they held). When the real
// input is different, the state from before that frame is restored (rollback.cpp) and the frames
// since then are simulated again within the same picture. Nothing about it has to be agreed on:
// every phone still computes every frame from the same input, only the moment differs. It is used
// when all players in the match say they know it ("V" message); otherwise lockstep as before.
//
// Clocks: "T" messages carry the sender's frame and how far it sees everybody ahead or behind.
// Half the difference of both views is the real offset, and the phone that is ahead makes its
// frames a little longer (18.5 -> up to 21 ms) until both are level, so the guesses stay short for
// everybody.
const int NP_EDGE = 16 | 32 | 64 | 128 | 256 | 1024 | 4096 | 16384;   // "was pressed" bits, held for one frame
const int NP_HELD = 1 | 2 | 4 | 8 | 512 | 2048;
int np_predict(int m) { m &= NP_HELD; return m ? m | 8192 : 0; }

struct Rollback {
  bool on = false;                            // guessing input (all players know "V")
  bool resim = false, live = false;           // simulating old frames again / showing a super freeze meanwhile
  int target = 0, cur = 0, dirty = -1;        // first frame that was simulated with a wrong guess
  std::vector<std::map<int, int>> used;       // slot -> frame -> mask the frame was simulated with
  std::vector<int> contig, quitAt;            // last frame of gapless input, frame of the "I leave" bit
  std::vector<bool> knows;                    // sent "V"
  std::vector<double> ahead, theirs;          // my frame - their frame as I see it / as they see it
  std::vector<bool> timed;
  std::map<int, uint32_t> check;              // checksums of frames that are not certain yet
  std::map<int, int> shown;                   // frame -> pictures of its super freeze already shown
  int freezeIt = 0;
  int nextLocal = 0, edges = 0, sinceFlush = 0;
  int goodDelay = 1, goodFor = 0;
  long frames = 0, rollbacks = 0, resimmed = 0; int deepest = 0;    // statistics (log)
} g_rb;
bool rb_wanted() {
  static bool off = getenv("MH_NOROLL") != nullptr;
  return !off && net() && net()->cfg.get("rollback", "1") != "0";
}
int rb_synctest() { static int n = getenv("MH_SYNCTEST") ? atoi(getenv("MH_SYNCTEST")) : 0; return n; }

void rb_dirty(int frame) { if (g_rb.dirty < 0 || frame < g_rb.dirty) g_rb.dirty = frame; }
// input of another player for a frame arrived
void rb_got(int slot, int frame, int mask) {
  int &c = g_rb.contig[slot];
  auto &mm = g_np.masks[slot];
  while (mm.count(c + 1)) c++;
  if (mask & 16384) g_rb.quitAt[slot] = frame;
  auto it = g_rb.used[slot].find(frame);
  if (g_rb.on && it != g_rb.used[slot].end() && it->second != mask) rb_dirty(frame);
}
// up to which frame every player's input is known
int rb_certain() {
  int c = INT_MAX;
  for (int s = 1; s <= g_np.players; s++) {
    if (!g_np.human[s] || s == g_np.local) continue;
    int k = g_rb.contig[s];
    if (g_np.cut[s] >= 0) { if (k >= g_np.cut[s]) continue; }
    else if (g_rb.quitAt[s] >= 0 && k >= g_rb.quitAt[s]) continue;
    c = std::min(c, k);
  }
  return c;
}
void rb_time(int slot, int theirFrame, long long v) {
  if (slot < 1 || !g_rb.on || g_rb.resim || g_rb.freezeIt) return;
  double a = g_rb.cur - theirFrame;
  for (int s = 1; s < g_np.local; s++) v /= 1000;
  int enc = (int)(v % 1000);
  if (!g_rb.timed[slot]) { g_rb.ahead[slot] = a; g_rb.timed[slot] = true; }
  else g_rb.ahead[slot] += (a - g_rb.ahead[slot]) * 0.15;
  g_rb.theirs[slot] = enc ? (enc - 400) / 4.0 : g_rb.ahead[slot];
}

void np_start_leave(int who);
void np_poll() {
  if (!net()) return;
  net()->update(net_now_ms());
  auto &in = net()->inbox;
  while (!in.empty()) {
    NetGameMsg m = in.front();
    in.pop_front();
    if (!g_np.on || m.data.size() < 3) continue;
    char kind = m.data[0];
    size_t colon = m.data.find(':'), comma = m.data.find(',');
    if (colon == std::string::npos || comma == std::string::npos || comma < colon) continue;
    if (m.data.compare(1, colon - 1, g_np.token) != 0) continue;
    int slot = np_slot_of(m.from);
    if (slot == 0 || slot == g_np.local) continue;
    int frame = atoi(m.data.c_str() + colon + 1);
    long long v = atoll(m.data.c_str() + comma + 1);
    g_np.lastPacketMs = net_now_ms();
    g_np.lastFrom[slot] = g_np.lastPacketMs;
    g_np.heard[slot] = true;
    if (kind == 'I') { g_np.masks[slot][frame] = (int)v; rb_got(slot, frame, (int)v); }
    else if (kind == 'V') g_rb.knows[slot] = v >= 1;
    else if (kind == 'T') rb_time(slot, frame, v);
    else if (kind == 'C') { g_np.peerCheck[{slot, frame}] = (uint32_t)v; np_compare(slot, frame); }
    else if (kind == 'R') {                   // forwarded input of a player who left
      int who = (int)(v / 1000000), mask = (int)(v % 1000000);
      if (who >= 1 && who <= g_np.players && !g_np.masks[who].count(frame)) {
        g_np.masks[who][frame] = mask;
        rb_got(who, frame, mask);
      }
    } else if (kind == 'L') {                 // "player <frame field> left, my last frame of them is v"
      int who = frame;
      if (who < 1 || who > g_np.players) continue;
      if (who == g_np.local) { g_np.kicked = true; continue; }
      np_start_leave(who);
      g_np.reports[who][slot] = (int)v;
    }
  }
}

void np_send(char kind, int frame, long long v) {
  if (!net()) return;
  net()->sendGame(std::string(1, kind) + g_np.token + ":" + std::to_string(frame) + "," + std::to_string(v));
}

// we noticed (or were told) that slot "who" is gone: report our last frame of their input and
// forward the inputs we have from around the current frame (the others may miss some of them)
void np_start_leave(int who) {
  if (g_np.leaving[who] || !g_np.active[who]) return;
  g_np.leaving[who] = true;
  auto &mm = g_np.masks[who];
  int last = mm.empty() ? -1 : mm.rbegin()->first;
  for (auto &kv : mm)
    if (kv.first >= g_np.curFrame - 64) np_send('R', kv.first, (long long)who * 1000000 + kv.second);
  np_send('L', who, last);
  g_np.reports[who][g_np.local] = last;
  char buf[96];
  snprintf(buf, sizeof buf, "netplay: player %d is gone, my last frame of them %d", who, last);
  plat_log(buf);
}

// all remaining players reported: decide the cut frame
void np_resolve(int who) {
  if (!g_np.leaving[who] || g_np.cut[who] >= 0 || !g_np.active[who]) return;
  int cut = -1;
  for (int r = 1; r <= g_np.players; r++) {
    if (r == who || !g_np.active[r] || g_np.leaving[r]) continue;
    auto it = g_np.reports[who].find(r);
    if (it == g_np.reports[who].end()) return;            // still waiting for this player's report
    cut = std::max(cut, it->second);
  }
  g_np.cut[who] = cut < 0 ? 0 : cut;
  if (g_rb.on && g_rb.cur > g_np.cut[who] + 1) rb_dirty(g_np.cut[who] + 1);   // the CPU plays from there on
  char buf[96];
  snprintf(buf, sizeof buf, "netplay: player %d left, CPU from frame %d", who, g_np.cut[who] + 1);
  plat_log(buf);
}

bool np_member_present(int s) {
  if (!net()) return false;
  for (auto &m : net()->members) if (m.id == g_np.ids[s]) return true;
  return false;
}
}  // namespace

// input delay in frames for this phone, from the worst ping in the room (one way + margin)
int bb_netplaydelay() {
  int worst = net() ? net()->ping : -1;
  if (net()) for (auto &m : net()->members) if (m.ping > worst) worst = m.ping;
  if (worst < 0) worst = 60;
  // lockstep: one way + up to one frame in the sender's packet + a little jitter
  int d = (int)((worst / 2 + 30) / 18.5) + 1;     // the game runs at 54 frames per second
  return d < 3 ? 3 : d > 12 ? 12 : d;
}

// freeze the player list (slot order) at the moment the match starts
void bb_netplayprepare() { g_np_members = net() ? net()->members : std::vector<NetMember>(); }

int bb_netplaybegin(int delay) {
  g_np = NetPlay();
  g_rb = Rollback();
  rb_close();
  if (!net()) return 1;
  if (g_np_members.empty()) bb_netplayprepare();
  g_np.on = true;
  g_np.token = std::to_string(net()->matchSeed);
  g_np.delay = delay;
  g_np.players = (int)std::min<size_t>(g_np_members.size(), 4);
  g_np.ids.assign(g_np.players + 1, std::string());
  g_np.human.assign(g_np.players + 1, false);
  g_np.active.assign(g_np.players + 1, false);
  g_np.masks.assign(g_np.players + 1, std::map<int, int>());
  g_np.leaving.assign(g_np.players + 1, false);
  g_np.reports.assign(g_np.players + 1, std::map<int, int>());
  g_np.cut.assign(g_np.players + 1, -1);
  g_np.lastFrom.assign(g_np.players + 1, net_now_ms());
  g_np.heard.assign(g_np.players + 1, false);
  for (int s = 1; s <= g_np.players; s++) {
    const NetMember &m = g_np_members[s - 1];
    g_np.ids[s] = m.id;
    g_np.human[s] = !m.bot;
    g_np.active[s] = !m.bot;
    if (m.me) g_np.local = s;
  }
  g_rb.used.assign(g_np.players + 1, std::map<int, int>());
  g_rb.contig.assign(g_np.players + 1, -1);
  g_rb.quitAt.assign(g_np.players + 1, -1);
  g_rb.knows.assign(g_np.players + 1, false);
  g_rb.timed.assign(g_np.players + 1, false);
  g_rb.ahead.assign(g_np.players + 1, 0);
  g_rb.theirs.assign(g_np.players + 1, 0);
  g_np.lastPacketMs = net_now_ms();
  if (rb_wanted()) np_send('V', 0, 1);
  // the first frames have no input yet: send "nothing pressed" for them
  for (int f = 0; f < delay; f++) bb_netplaysend(f, 0);
  g_rb.nextLocal = delay;
  net()->flushGame(true);
  char buf[96];
  snprintf(buf, sizeof buf, "netplay: %d players, local slot %d, delay %d frames", g_np.players, g_np.local, delay);
  plat_log(buf);
  return g_np.local;
}
int bb_netplayplayers() { return g_np.players; }
int bb_netplayhuman(int slot) { return slot >= 1 && slot <= g_np.players && g_np.human[slot] ? 1 : 0; }
void bb_netplaysend(int frame, int mask) {
  if (!g_np.on || g_np.local == 0) return;
  g_np.masks[g_np.local][frame] = mask;
  np_send('I', frame, mask);
}
static void np_check_now(int frame, uint32_t sum) {
  g_np.myCheck[frame] = sum;
  while (g_np.myCheck.size() > 64) g_np.myCheck.erase(g_np.myCheck.begin());
  np_send('C', frame, sum);
  static bool log = getenv("MH_NPLOG") != nullptr;
  if (log) {
    char buf[80];
    snprintf(buf, sizeof buf, "netplay check frame %d = %08x", frame, sum);
    plat_log(buf);
  }
  for (int s = 1; s <= g_np.players; s++) np_compare(s, frame);
}
// my buttons, read while "frame" is simulated: they count "delay" frames later
void bb_netplaylocal(int frame, int mask) {
  if (!g_np.on || g_np.local == 0) return;
  int want = frame + g_np.delay;
  bool leave = (mask & 16384) != 0;
  if (g_rb.nextLocal > want && !leave) {      // the delay became shorter: these frames are sent already
    g_rb.edges |= mask & NP_EDGE;
  } else {
    if (g_rb.edges) { mask |= g_rb.edges | 8192; g_rb.edges = 0; }
    bool urgent = false;
    do {
      auto prev = g_np.masks[g_np.local].find(g_rb.nextLocal - 1);
      if (prev == g_np.masks[g_np.local].end() || np_predict(prev->second) != mask) urgent = true;
      bb_netplaysend(g_rb.nextLocal++, mask);
      if (!leave) mask = np_predict(mask);    // the delay became longer: hold the buttons
    } while (g_rb.nextLocal <= want && !leave);
    if (urgent) g_rb.sinceFlush = 1000;
  }
  // The others can guess everything but changes: send those at once, the rest three frames at a
  // time. In lockstep they need every frame: two at a time (the server allows 30 packets/s).
  if (++g_rb.sinceFlush >= (g_rb.on ? 3 : 2)) {
    if (g_rb.on) {
      long long v = 0, unit = 1;
      for (int s = 1; s <= g_np.players; s++, unit *= 1000)
        if (g_rb.timed[s]) v += unit * std::max(1, std::min(999, (int)lround(g_rb.ahead[s] * 4) + 400));
      np_send('T', frame, v);
    }
    if (net()->flushGame(g_rb.sinceFlush >= 1000)) g_rb.sinceFlush = 0;
    else if (g_rb.sinceFlush < 1000) g_rb.sinceFlush = 2;
  }
}
int bb_netplayinputms() { return g_np.on ? (int)lround(g_np.delay * 1000.0 / 54) : 0; }

// players who are gone: from the room, or silent for a long time (only once we heard from them:
// a slow phone may still be loading the stage)
void np_leave_check(int s) {
  int64_t now = net_now_ms();
  if (!g_np.leaving[s]) {
    bool gone = !np_member_present(s) || (g_np.heard[s] && now - g_np.lastFrom[s] > 15000) ||
                (!g_np.heard[s] && now - g_np.lastFrom[s] > 60000);
    if (gone) np_start_leave(s);
  }
  if (g_np.leaving[s]) np_resolve(s);
}

int bb_netplayready(int frame) {
  if (!g_np.on) return 1;
  g_np.curFrame = frame;
  np_poll();
  if (g_rb.on) {
    for (int s = 1; s <= g_np.players; s++) if (g_np.active[s] && s != g_np.local) np_leave_check(s);
    return rb_certain() >= frame - RB_WINDOW ? 1 : 0;
  }
  bool ready = true;
  for (int s = 1; s <= g_np.players; s++) {
    if (!g_np.active[s] || s == g_np.local) {
      if (s == g_np.local && !g_np.masks[s].count(frame)) ready = false;
      continue;
    }
    if (g_np.leaving[s] || !g_np.masks[s].count(frame)) np_leave_check(s);
    if (g_np.leaving[s]) {
      if (g_np.cut[s] < 0) { ready = false; continue; }
      if (frame <= g_np.cut[s] && !g_np.masks[s].count(frame)) ready = false;
      continue;
    }
    if (!g_np.masks[s].count(frame)) ready = false;
  }
  return ready ? 1 : 0;
}

// ---- rollback, called by the main loop (mh.bb)
static bool rb_can() {
  if (!rb_wanted()) return false;
  bool any = rb_synctest() > 0;
  for (int s = 1; s <= g_np.players; s++) {
    if (!g_np.human[s] || s == g_np.local || !g_np.active[s]) continue;
    if (!g_rb.knows[s]) return false;
    any = true;
  }
  return any;
}
static void rb_go_back(int frame) {
  if (!rb_restore(frame)) { plat_log("netplay: rollback state is missing"); return; }
  for (auto &u : g_rb.used) u.erase(u.lower_bound(frame), u.end());
  g_rb.resim = true;
}
static void rb_send_checks() {
  int sure = rb_certain();
  if (g_rb.dirty >= 0) sure = std::min(sure, g_rb.dirty - 1);
  while (!g_rb.check.empty() && g_rb.check.begin()->first - 1 <= sure) {
    int f = g_rb.check.begin()->first;
    uint32_t v = g_rb.check.begin()->second;
    g_rb.check.erase(g_rb.check.begin());
    np_check_now(f, v);
  }
}
void rt_stretch_frame(double ms);        // bbrt.cpp
// input delay in frames for a one way time in frames (measured between the simulations of two phones,
// so it includes the waiting time of the packets). Good connections need none; up to ~9 frames
// (140 ms one way) one frame is enough to keep the corrections small.
static int rb_good_delay(double oneway) {
  if (oneway <= 4.5) return 0;
  return std::max(1, std::min(5, (int)ceil(oneway - 8)));
}
// level the clocks and choose the input delay (once per shown frame)
static void rb_steer() {
  double lead = 0, oneway = 0;
  for (int s = 1; s <= g_np.players; s++) {
    if (!g_rb.timed[s] || !g_np.active[s] || g_np.leaving[s]) continue;
    lead = std::max(lead, (g_rb.ahead[s] - g_rb.theirs[s]) / 2);
    oneway = std::max(oneway, (g_rb.ahead[s] + g_rb.theirs[s]) / 2);
  }
  if (lead > 0.5) rt_stretch_frame(lead > 4 ? 9 : std::min(2.5, lead * 1.2));
  int d = rb_good_delay(oneway);
  if (d == g_rb.goodDelay) g_rb.goodFor++;
  else { g_rb.goodDelay = d; g_rb.goodFor = 0; }
  if (g_rb.goodFor > 80 && d != g_np.delay) g_np.delay += d > g_np.delay ? 1 : -1;
}
// top of the main loop: everything the game needs for "frame" is decided here
void bb_netrolltop(int frame) {
  if (!g_np.on) return;
  if (!g_rb.on) {
    np_poll();
    if (!rb_can()) return;
    rb_open();
    g_rb.on = true;
    int worst = net()->ping;
    for (auto &m : net()->members) worst = std::max(worst, m.ping);
    g_np.delay = rb_good_delay(worst / 2 / 18.5 + 1.5);
    g_rb.goodDelay = g_np.delay;
    char buf[120];
    snprintf(buf, sizeof buf, "netplay: rollback from frame %d, delay %d, %d KB per frame", frame, g_np.delay, (int)(rb_bytes() / 1024));
    plat_log(buf);
  }
  Rollback &r = g_rb;
  static int tested = -1;
  int f = frame;
  if (r.resim) {
    if (rb_synctest() && f <= r.target)
      if (const char *what = rb_diff(f)) {
        char buf[160];
        snprintf(buf, sizeof buf, "SYNCTEST: frame %d differs in %s (rolled back from %d)", f, what, r.target);
        plat_log(buf);
      }
    if (r.dirty >= 0 && r.dirty < f) { f = r.dirty; r.dirty = -1; rb_go_back(f); }
    if (f >= r.target) r.resim = false;
    else r.resimmed++;
  } else {
    r.cur = f;
    np_poll();
    r.frames++;
    if (rb_synctest() && f > rb_synctest() + 2 && tested != f && rb_has(f - rb_synctest())) {
      tested = f;
      rb_save(f);
      r.dirty = f - rb_synctest();
    }
    rb_send_checks();
    if (r.dirty >= 0 && r.dirty < f) {
      r.target = f;
      r.rollbacks++;
      r.deepest = std::max(r.deepest, f - r.dirty);
      f = r.dirty;
      rb_go_back(f);
      if (!r.resim) f = frame; else r.resimmed++;
    }
    r.dirty = -1;
    rb_steer();
    static bool log = getenv("MH_NPLOG") != nullptr;
    if (log && frame % 540 == 0) {
      char buf[200];
      double a = 0, b = 0;
      for (int s = 1; s <= g_np.players; s++) if (r.timed[s]) { a = r.ahead[s]; b = r.theirs[s]; }
      snprintf(buf, sizeof buf, "rollback stats: frame %d, delay %d, %ld rollbacks, %ld frames again, deepest %d, one way %.1f, lead %.1f",
               frame, g_np.delay, r.rollbacks, r.resimmed, r.deepest, (a + b) / 2, (a - b) / 2);
      plat_log(buf);
    }
  }
  r.live = false;
  r.freezeIt = 0;
  rb_mute(r.resim);
  rb_sound_frame(f);
  rb_save(f);
}
int bb_netrollbusy() { return g_rb.on && g_rb.resim ? 1 : 0; }
// The super move shows ~50 pictures without simulating. 1 = show the next one, 0 = stop, a
// rollback is due. Pictures that were shown before the rollback are skipped, the rest is shown.
int bb_netrollfreeze(int frame) {
  Rollback &r = g_rb;
  if (!g_np.on || !r.on) return 1;
  int it = ++r.freezeIt;
  if (r.resim && !r.live) {
    auto s = r.shown.find(frame);
    if (s != r.shown.end() && it <= s->second) return 1;
    r.live = true;
    rb_mute(false);
  }
  np_poll();
  if (r.dirty >= 0 && r.dirty <= frame) return 0;
  r.shown[frame] = it;
  while (r.shown.size() > 32) r.shown.erase(r.shown.begin());
  return 1;
}
// The match is over in the state we have. 0 = really over (all input is known), 1 = a guess was
// wrong, play on from there. Waits for the missing input.
int bb_netrollend(int frame) {
  Rollback &r = g_rb;
  if (!g_np.on || !r.on) return 0;
  net()->flushGame(true);
  int64_t t0 = net_now_ms();
  while (net_now_ms() - t0 < 40000 && !g_np.kicked) {
    np_poll();
    for (int s = 1; s <= g_np.players; s++) if (g_np.active[s] && s != g_np.local) np_leave_check(s);
    if (r.dirty >= 0 && r.dirty < frame) {
      if (!r.resim) { r.target = frame; r.resim = true; }   // the top of the loop goes back
      rb_mute(true);
      return 1;
    }
    if (rb_certain() >= frame - 1) break;
    plat_pump();
    plat_sleep(1);
  }
  rb_send_checks();
  char buf[160];
  snprintf(buf, sizeof buf, "netplay: match over at frame %d (%ld rollbacks, %ld frames again, deepest %d)", frame, r.rollbacks,
           r.resimmed, r.deepest);
  plat_log(buf);
  net()->flushGame(true);
  r.on = false;
  r.resim = false;
  rb_close();
  return 0;
}
// frame after which the CPU plays this slot because the player left (-1 = still playing)
int bb_netplayleftat(int slot) {
  if (!g_np.on || slot < 1 || slot > g_np.players || !g_np.leaving[slot]) return -1;
  return g_np.cut[slot];
}
// 1 = the other players decided that this phone left the match (it was too slow / offline)
int bb_netplaykicked() { return g_np.on && g_np.kicked ? 1 : 0; }
// HUD: 0 = no player, 1 = connected, 2 = no data for a while, 3 = left (CPU now), 4 = CPU (demo bot)
int bb_netplayslotstate(int s) {
  if (!g_np.on || s < 1 || s > g_np.players) return 0;
  if (!g_np.human[s]) return 4;
  if (!g_np.active[s] || g_np.leaving[s]) return 3;
  if (s == g_np.local) return 1;
  return net_now_ms() - g_np.lastFrom[s] > 1500 ? 2 : 1;
}
// HUD ping: mine = my round trip to the host; the host's slot = my round trip to the host;
// other players = their round trip to the host (from the room)
int bb_netplayslotping(int s) {
  if (!g_np.on || !net() || s < 1 || s > g_np.players) return -1;
  bool meHost = net()->isHost();
  if (s == g_np.local) return meHost ? -1 : net()->ping;
  for (auto &m : net()->members)
    if (m.id == g_np.ids[s]) return m.host ? (meHost ? -1 : net()->ping) : m.ping;
  return -1;
}
BStr bb_netplayslotname(int s) {
  if (s < 1 || s > (int)g_np_members.size()) return "";
  return g_np_members[s - 1].name;
}
int bb_netplaymask(int slot, int frame) {
  if (!g_np.on || slot < 1 || slot > g_np.players) return 0;
  auto &mm = g_np.masks[slot];
  auto it = mm.find(frame);
  int v = it == mm.end() ? 0 : it->second;
  if (g_rb.on) {
    if (it == mm.end()) {                       // not here yet: guess from the last input we have
      auto last = mm.lower_bound(frame);
      if (last != mm.begin()) v = np_predict(std::prev(last)->second);
    }
    auto &u = g_rb.used[slot];
    u[frame] = v;
    while (u.begin()->first < frame - 64) u.erase(u.begin());
  }
  // forget old frames
  while (!mm.empty() && mm.begin()->first < frame - 300) mm.erase(mm.begin());
  return v;
}
void bb_netplaysetcpu(int slot) { if (slot >= 1 && slot <= g_np.players) g_np.active[slot] = false; }
void bb_netplaycheck(int frame, int sum) {
  if (!g_np.on) return;
  if (g_rb.on) g_rb.check[frame] = (uint32_t)sum;     // sent when the frame is certain
  else np_check_now(frame, (uint32_t)sum);
}
int bb_netplaydesync() { return g_np.desyncFrame; }
// ms since the last packet from any player (to show "waiting" / give up)
int bb_netplaysilentms() { return g_np.on ? (int)(net_now_ms() - g_np.lastPacketMs) : 0; }
// 1 when a player we still wait for is no longer in the room (left or lost the connection)
int bb_netplaypeergone() {
  if (!g_np.on || !net()) return 0;
  for (int s = 1; s <= g_np.players; s++) {
    if (!g_np.active[s] || s == g_np.local) continue;
    bool found = false;
    for (auto &m : net()->members) if (m.id == g_np.ids[s]) found = true;
    if (!found) return 1;
  }
  return 0;
}
void bb_netplayend() {
  rb_close();
  g_np = NetPlay();
  g_rb = Rollback();
  g_np_members.clear();
}
