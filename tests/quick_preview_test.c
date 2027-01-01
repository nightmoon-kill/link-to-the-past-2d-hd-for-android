#include <assert.h>
#include <stdio.h>
#include <string.h>
#include <jni.h>
#include "quick_controls.h"
#include "quick_preview.h"

extern jboolean Java_com_dishii_zelda3_QuickControls_nativeRequestState(JNIEnv*,jclass,jint,jboolean);
extern jint Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(JNIEnv*,jclass);
extern jintArray Java_com_dishii_zelda3_QuickControls_nativeTakeStateThumbnail(JNIEnv*,jclass);
static bool save_ok=true;
static int last_slot=-1;
static bool last_save;
bool QuickControls_SaveLoadSlot(int slot, bool save) {
  last_slot=slot; last_save=save; return save_ok;
}
static jint result_array[QC_PREVIEW_PIXELS+2];
static int result_length;
static jintArray fake_alloc(JNIEnv *env, jsize len) {
  assert(len <= (int)(sizeof(result_array)/sizeof(*result_array)));
  result_length=len;
  return (jintArray)result_array;
}
static void fake_copy(JNIEnv *env,jintArray array,jsize offset,jsize length,const jint *source) {
  assert(array==(jintArray)result_array && offset==0 && length==result_length);
  memcpy(result_array,source,(size_t)length*sizeof(*source));
}
static const struct JNINativeInterface_ fake_interface = {.NewIntArray=fake_alloc,.SetIntArrayRegion=fake_copy};

int main(void) {
  // Bottom row blue/yellow, top row red/green, all with nonopaque source alpha.
  uint8_t data[]={0,0,255,20,255,255,0,50,255,0,0,70,0,255,0,10};
  uint32_t out[QC_PREVIEW_PIXELS+2];
  assert(QuickPreview_Convert(data,2,2,8,true,out)==6);
  assert(out[0]==2 && out[1]==2 && out[2]==0xffff0000u && out[3]==0xff00ff00u);
  assert(out[4]==0xff0000ffu && out[5]==0xffffff00u);
  assert(QuickPreview_Convert(data,2,2,8,false,out)==6 && out[2]==0xff0000ffu);
  assert(QuickPreview_Convert(data,2,2,7,true,out)==0);
  assert(QuickPreview_ByteCount(0,5)==0 && QuickPreview_ByteCount(8192,8192)==0);
  static uint8_t wide[1920*1080*4];
  assert(QuickPreview_Convert(wide,1920,1080,1920*4,true,out)==480*270+2);
  assert(out[0]==480 && out[1]==270);
  static uint8_t square[256*224*4];
  assert(QuickPreview_Convert(square,256,224,256*4,false,out)==256*224+2);
  JNIEnv env=&fake_interface;
  QuickControls_SetReady(true);
  assert(!Java_com_dishii_zelda3_QuickControls_nativeRequestState(&env,0,0,JNI_TRUE));
  assert(Java_com_dishii_zelda3_QuickControls_nativeRequestState(&env,0,2,JNI_TRUE));
  assert(QuickControls_ProcessState()==1 && last_slot==2 && last_save);
  assert(QuickControls_PreviewPending());
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(&env,0)==0);
  QuickControls_CapturePreviewRGBA(data,2,2,8,true);
  assert(!QuickControls_PreviewPending());
  QuickControls_FinishPreview();
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(&env,0)==1);
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateThumbnail(&env,0)!=NULL);
  assert(result_length==6 && (uint32_t)result_array[2]==0xffff0000u);
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateThumbnail(&env,0)==NULL);
  // Save succeeds when the renderer cannot capture; no stale thumbnail is returned.
  assert(Java_com_dishii_zelda3_QuickControls_nativeRequestState(&env,0,6,JNI_TRUE));
  assert(QuickControls_ProcessState()==1);
  QuickControls_FinishPreview();
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(&env,0)==1);
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateThumbnail(&env,0)==NULL);
  assert(Java_com_dishii_zelda3_QuickControls_nativeRequestState(&env,0,6,JNI_FALSE));
  assert(QuickControls_ProcessState()==2 && !last_save && !QuickControls_PreviewPending());
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(&env,0)==2);
  save_ok=false;
  assert(Java_com_dishii_zelda3_QuickControls_nativeRequestState(&env,0,3,JNI_TRUE));
  assert(QuickControls_ProcessState()==-1 && !QuickControls_PreviewPending());
  assert(Java_com_dishii_zelda3_QuickControls_nativeTakeStateResult(&env,0)==-1);
  QuickControls_SetReady(false);
  puts("Quick preview conversion, orientation, sizing and save-result handoff passed.");
  return 0;
}
