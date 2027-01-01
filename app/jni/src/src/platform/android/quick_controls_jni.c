// Only this module is accessed from Java. Never touch engine RAM on the UI thread.
#include "../../quick_controls.h"
#include "../../quick_preview.h"
#include <jni.h>
#include <stdatomic.h>

static atomic_int ready;
static atomic_int title_screen;
static atomic_int speed = 1;
static _Atomic uint64_t cheats;
static atomic_int request;
static atomic_int result;
static atomic_int thumbnail_count;
// Only the game thread writes the frame. Result publication synchronizes
// with the UI; the next request cannot start until the UI consumes it.
static int preview_slot = -1;
static uint32_t thumbnail[QC_PREVIEW_PIXELS + 2];

void QuickControls_SetReady(bool value) {
  if (!value) {
    atomic_store(&ready, 0);
    atomic_store(&title_screen, 0);
    atomic_store(&speed, 1);
    atomic_store(&cheats, 0);
    atomic_store(&request, 0);
    atomic_store(&result, 0);
    atomic_store(&thumbnail_count, 0);
    preview_slot = -1;
  } else {
    atomic_store(&ready, 1);
  }
}
void QuickControls_SetTitleScreen(bool value) { atomic_store(&title_screen, value); }
JNIEXPORT jboolean JNICALL Java_com_dishii_zelda3_QuickControls_nativeIsTitleScreen(JNIEnv *env, jclass cls) {
  return atomic_load(&ready) && atomic_load(&title_screen) ? JNI_TRUE : JNI_FALSE;
}
int QuickControls_Speed(void) { return atomic_load(&speed); }
uint64_t QuickControls_Cheats(void) { return atomic_load(&cheats); }

int QuickControls_ProcessState(void) {
  int cmd = atomic_load(&request);
  if (cmd <= 0) return 0;
  if (!atomic_compare_exchange_strong(&request, &cmd, -1)) return 0;
  const int slot = (cmd >> 1) - 1;
  const bool save = (cmd & 1) != 0;
  const bool ok = QuickControls_SaveLoadSlot(slot, save);
  int status = ok ? (save ? 1 : 2) : -1;
  if (status == 1) {
    atomic_store(&thumbnail_count, 0);
    preview_slot = slot;
    // FinishPreview publishes the save result after the immediate frame draw.
    return status;
  }
  atomic_store(&result, status);
  atomic_store(&request, 0);
  return status;
}

bool QuickControls_PreviewPending(void) {
  return preview_slot >= 0 && atomic_load(&thumbnail_count) == 0;
}

void QuickControls_CapturePreviewRGBA(const uint8_t *pixels, int w, int h, size_t pitch, bool bottom_up) {
  if (!QuickControls_PreviewPending()) return;
  int count = QuickPreview_Convert(pixels, w, h, pitch, bottom_up, thumbnail);
  atomic_store(&thumbnail_count, count);
}

void QuickControls_FinishPreview(void) {
  if (preview_slot < 0) return;
  preview_slot = -1;
  // A preview failure cannot turn a successful state save into a failure.
  atomic_store(&result, 1);
  atomic_store(&request, 0);
}

JNIEXPORT jintArray JNICALL Java_com_dishii_zelda3_QuickControls_nativeTakeStateThumbnail(JNIEnv *env, jclass cls) {
  int count = atomic_exchange(&thumbnail_count, 0);
  if (count <= 2 || count > QC_PREVIEW_PIXELS + 2) return NULL;
  jintArray pixels = (*env)->NewIntArray(env, count);
  if (pixels != NULL)
    (*env)->SetIntArrayRegion(env, pixels, 0, count, (const jint *)thumbnail);
  return pixels;
}

JNIEXPORT jboolean JNICALL Java_com_dishii_zelda3_QuickControls_nativeReady(JNIEnv *env, jclass cls) {
  return atomic_load(&ready) != 0;
}
JNIEXPORT jint JNICALL Java_com_dishii_zelda3_QuickControls_nativeSetSpeed(JNIEnv *env, jclass cls, jint value) {
  if (atomic_load(&ready) && value >= 1 && value <= 4) atomic_store(&speed, value);
  return atomic_load(&speed);
}
JNIEXPORT jint JNICALL Java_com_dishii_zelda3_QuickControls_nativeGetSpeed(JNIEnv *env, jclass cls) {
  return atomic_load(&speed);
}
JNIEXPORT jlong JNICALL Java_com_dishii_zelda3_QuickControls_nativeGetCheats(JNIEnv *env, jclass cls) {
  return (jlong)atomic_load(&cheats);
}
JNIEXPORT void JNICALL Java_com_dishii_zelda3_QuickControls_nativeSetCheats(JNIEnv *env, jclass cls, jlong mask) {
  if (atomic_load(&ready)) atomic_store(&cheats, QuickCheats_Normalize((uint64_t)mask));
}
JNIEXPORT jboolean JNICALL Java_com_dishii_zelda3_QuickControls_nativeRequestState(JNIEnv *env, jclass cls, jint slot, jboolean save) {
  if (!atomic_load(&ready) || slot < QC_FIRST_SLOT || slot >= QC_FIRST_SLOT + QC_SLOT_COUNT)
    return JNI_FALSE;
  if (atomic_load(&result) != 0) return JNI_FALSE;
  int idle = 0;
  int cmd = ((slot + 1) << 1) | (save ? 1 : 0);
  return atomic_compare_exchange_strong(&request, &idle, cmd) ? JNI_TRUE : JNI_FALSE;
}
JNIEXPORT jint JNICALL Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(JNIEnv *env, jclass cls) {
  return atomic_exchange(&result, 0);
}

