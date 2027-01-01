#ifndef QUICK_CONTROLS_H
#define QUICK_CONTROLS_H
#include <stdbool.h>
#include <stdint.h>
#include <stddef.h>

// The Android UI and the SDL game loop communicate using atomic values only.
// The desktop build never links the Android JNI module.
#include "quick_cheats.h"
enum { QC_FIRST_SLOT = 2, QC_SLOT_COUNT = 5 };

#ifdef __ANDROID__
int QuickControls_Speed(void);
uint64_t QuickControls_Cheats(void);
void QuickControls_SetReady(bool ready);
void QuickControls_SetTitleScreen(bool value);
// 0 = none, 1 = save succeeded, 2 = load succeeded, -1 = failed.
int QuickControls_ProcessState(void);
bool QuickControls_SaveLoadSlot(int slot, bool save);
// Draw on the game thread immediately after a successful save, before simulation advances.
bool QuickControls_PreviewPending(void);
void QuickControls_CapturePreviewRGBA(const uint8_t *pixels, int w, int h, size_t pitch, bool bottom_up);
void QuickControls_FinishPreview(void);
#else
static inline int QuickControls_Speed(void) { return 1; }
static inline uint64_t QuickControls_Cheats(void) { return 0; }
static inline void QuickControls_SetReady(bool ready) { (void)ready; }
static inline void QuickControls_SetTitleScreen(bool value) { (void)value; }
static inline int QuickControls_ProcessState(void) { return 0; }
static inline void QuickControls_FinishPreview(void) {}
#endif
#endif

