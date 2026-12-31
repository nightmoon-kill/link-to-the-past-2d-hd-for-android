#ifndef QUICK_CONTROLS_H
#define QUICK_CONTROLS_H
#include <stdbool.h>
#include <stdint.h>

// The Android UI and the SDL game loop communicate using atomic values only.
// The desktop build never links the Android JNI module.
enum {
  QC_HEALTH = 1 << 0, QC_MAGIC = 1 << 1, QC_RUPEES = 1 << 2,
  QC_BOMBS = 1 << 3, QC_ARROWS = 1 << 4, QC_KEYS = 1 << 5,
  QC_CHEAT_MASK = (1 << 6) - 1,
  QC_FIRST_SLOT = 2, QC_SLOT_COUNT = 5
};

#ifdef __ANDROID__
int QuickControls_Speed(void);
unsigned QuickControls_Cheats(void);
void QuickControls_SetReady(bool ready);
void QuickControls_SetTitleScreen(bool value);
// 0 = none, 1 = save succeeded, 2 = load succeeded, -1 = failed.
int QuickControls_ProcessState(void);
bool QuickControls_SaveLoadSlot(int slot, bool save);
#else
static inline int QuickControls_Speed(void) { return 1; }
static inline unsigned QuickControls_Cheats(void) { return 0; }
static inline void QuickControls_SetReady(bool ready) { (void)ready; }
static inline void QuickControls_SetTitleScreen(bool value) { (void)value; }
static inline int QuickControls_ProcessState(void) { return 0; }
#endif
#endif
