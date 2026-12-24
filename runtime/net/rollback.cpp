// SPDX-License-Identifier: MIT
// rollback.cpp - snapshots of the running match.
//
// Every variable of a Blitz program is a C++ global (tools/bb2cpp.py), and the transpiler writes
// bb_visit_state(), which lists all of them and marks the ones that can change while a match runs.
// A snapshot is a copy of those (about 450 KB) plus the random generator. Restoring one and letting
// the game's own main loop run again, muted, simulates the same frames with other input.
#include "rollback.h"

#include "../bbrt.h"
#include "../platform.h"
#include <cstring>
#include <random>
#include <vector>

void bb_visit_state(void (*pod)(const char *, void *, size_t, bool), void (*str)(const char *, BStr *, size_t, bool));
std::mt19937 &rt_rng();                       // bbrt.cpp
extern bool g_rt_mute;
extern bool (*g_rt_sound_hook)(int sound);

namespace {
struct Item { const char *name; char *p; size_t n, at; };
std::vector<Item> g_items;
size_t g_bytes = 0;
bool g_open = false;

struct Snap { int frame = -1; std::vector<char> data; std::mt19937 rng; };
Snap g_snaps[RB_WINDOW + 4];
const int SNAP_N = RB_WINDOW + 4;

// Not part of the match: what this phone shows, its connection and its own buttons.
bool skipped(const std::string &n) {
  static const char *const NAMES[] = {"g_npquitask", "g_npnoticetime", "g_nplastsync", "g_nplost", "g_npleaving",
                                      "g_gamepaused", "g_menuoption", "g_duringgamemenu", "g_b_joyhit", "g_buttonamount"};
  for (auto s : NAMES) if (n == s) return true;
  if (n.compare(0, 4, "g_ol") == 0 || n.compare(0, 4, "a_ol") == 0) return true;      // online lobby
  // sound handles are loaded when they are needed: never forget them again
  return n.compare(0, 2, "g_") == 0 && n.size() > 5 && n.compare(n.size() - 3, 3, "snd") == 0;
}

// sounds started in the last frames: a frame that is simulated again only starts what is new
struct Played { int frame; int id; };
std::vector<Played> g_played;
int g_sound_frame = 0;
bool sound_hook(int id) {
  if (g_rt_mute)
    for (auto &p : g_played)
      if (p.id == id && p.frame >= g_sound_frame - 3 && p.frame <= g_sound_frame + 3) return false;
  g_played.push_back({g_sound_frame, id});
  if (g_played.size() > 256) g_played.erase(g_played.begin(), g_played.begin() + 128);
  return true;
}
}  // namespace

void rb_open() {
  rb_close();
  bb_visit_state(
      [](const char *name, void *p, size_t n, bool hot) {
        if (!hot || n == 0 || skipped(name)) return;
        g_items.push_back({name, (char *)p, n, g_bytes});
        g_bytes += n;
      },
      [](const char *, BStr *, size_t, bool) {});   // strings are only shown, the match never reads them
  for (auto &s : g_snaps) { s.frame = -1; s.data.resize(g_bytes); }
  g_played.clear();
  g_rt_sound_hook = sound_hook;
  g_open = true;
}
void rb_close() {
  g_open = false;
  g_items.clear();
  g_bytes = 0;
  for (auto &s : g_snaps) { s.frame = -1; std::vector<char>().swap(s.data); }
  g_rt_sound_hook = nullptr;
  g_rt_mute = false;
}
bool rb_is_open() { return g_open; }
size_t rb_bytes() { return g_bytes; }

static Snap &slot(int frame) { return g_snaps[(unsigned)frame % SNAP_N]; }

void rb_save(int frame) {
  if (!g_open || frame < 0) return;
  Snap &s = slot(frame);
  s.frame = frame;
  char *d = s.data.data();
  for (auto &i : g_items) memcpy(d + i.at, i.p, i.n);
  s.rng = rt_rng();
}
bool rb_has(int frame) { return g_open && frame >= 0 && slot(frame).frame == frame; }
bool rb_restore(int frame) {
  if (!rb_has(frame)) return false;
  Snap &s = slot(frame);
  const char *d = s.data.data();
  for (auto &i : g_items) memcpy(i.p, d + i.at, i.n);
  rt_rng() = s.rng;
  return true;
}
const char *rb_diff(int frame) {
  if (!rb_has(frame)) return nullptr;
  Snap &s = slot(frame);
  for (auto &i : g_items) if (memcmp(i.p, s.data.data() + i.at, i.n) != 0) return i.name;
  return s.rng == rt_rng() ? nullptr : "random generator";
}
void rb_mute(bool on) { g_rt_mute = on; }
void rb_sound_frame(int frame) { g_sound_frame = frame; }
