// SPDX-License-Identifier: MIT
// rollback.h - snapshots of the running match for the rollback netplay, see rollback.cpp.
#pragma once
#include <cstdint>
#include <string>

const int RB_WINDOW = 12;              // frames that may be simulated ahead of the slowest player

void rb_open();                        // match starts: find the variables, allocate the snapshots
void rb_close();
bool rb_is_open();
void rb_save(int frame);               // state at the start of "frame"
bool rb_has(int frame);
bool rb_restore(int frame);
void rb_mute(bool on);                 // true: no drawing, no waiting, no input, sounds only if new
void rb_sound_frame(int frame);        // the frame that is simulated now (for the sound log)

// test (MH_SYNCTEST): 0 or the name of a variable that differs between the saved state of
// "frame" and the state now (the same frame simulated twice)
const char *rb_diff(int frame);
size_t rb_bytes();
