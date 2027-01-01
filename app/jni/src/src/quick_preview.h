#ifndef QUICK_PREVIEW_H
#define QUICK_PREVIEW_H
#include <stdbool.h>
#include <stdint.h>
#include <stddef.h>

enum { QC_PREVIEW_W = 480, QC_PREVIEW_H = 270, QC_PREVIEW_PIXELS = QC_PREVIEW_W * QC_PREVIEW_H };

// Read back only on a successful save. Bound temporary allocation to 64 MiB.
static inline size_t QuickPreview_ByteCount(int w, int h) {
  if (w <= 0 || h <= 0 || w > 8192 || h > 8192 || (uint64_t)w * h > 16u * 1024u * 1024u)
    return 0;
  return (size_t)w * h * 4;
}

// Convert an RGBA framebuffer to a small top-down ARGB thumbnail. Preserve
// aspect ratio (including widescreen), sample pixel centers, force opaque.
static inline int QuickPreview_Convert(const uint8_t *src, int w, int h, size_t pitch,
                                       bool bottom_up, uint32_t *out) {
  if (!src || !out || !QuickPreview_ByteCount(w,h) || pitch < (size_t)w*4) return 0;
  int tw=w, th=h;
  if (tw > QC_PREVIEW_W) { th = (int)((int64_t)th*QC_PREVIEW_W/tw); tw=QC_PREVIEW_W; }
  if (th > QC_PREVIEW_H) { tw = (int)((int64_t)tw*QC_PREVIEW_H/th); th=QC_PREVIEW_H; }
  if (tw < 1) tw=1;
  if (th < 1) th=1;
  out[0]=(uint32_t)tw; out[1]=(uint32_t)th;
  for (int y=0;y<th;y++) {
    int sy=(int)(((int64_t)y*2+1)*h/(2*th));
    if (bottom_up) sy=h-1-sy;
    const uint8_t *row=src+(size_t)sy*pitch;
    for (int x=0;x<tw;x++) {
      int sx=(int)(((int64_t)x*2+1)*w/(2*tw));
      const uint8_t *p=row+(size_t)sx*4;
      out[2+(size_t)y*tw+x] = 0xff000000u | ((uint32_t)p[0]<<16) | ((uint32_t)p[1]<<8) | p[2];
    }
  }
  return tw*th+2;
}
#endif
