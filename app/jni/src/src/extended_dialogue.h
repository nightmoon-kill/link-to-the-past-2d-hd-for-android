#pragma once
/* Expanded dialogue uses 4 escape-prefixed glyph pages in addition to base.
 * These helpers have no dependencies on ROM data, state, or the renderer. */
enum {
  kDialogueExtendedGlyphs = 4,
  kExtendedGlyphPageSize = 128,
  kExtendedFontPageBytes = 4096,
  kExtendedFontPageCount = 5,
};

static inline int ExtendedDialogueGlyph(unsigned flags, unsigned token, unsigned next) {
  if (!(flags & kDialogueExtendedGlyphs) || token < 0x63 || token > 0x66)
    return -1;
  /* Invalid paired bytes cannot index outside the font. */
  if (next >= 99)
    return 0x59;
  return (token - 0x63 + 1) * kExtendedGlyphPageSize + next;
}

static inline unsigned ExtendedDialogueGlyphOffset(unsigned glyph) {
  unsigned page = glyph / kExtendedGlyphPageSize;
  unsigned c = glyph % kExtendedGlyphPageSize;
  return page * kExtendedFontPageBytes + ((c & 0x70) * 2 + (c & 0xf)) * 16;
}
