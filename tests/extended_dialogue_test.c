#include <assert.h>
#include <stdio.h>
#include "extended_dialogue.h"
int main(void) {
  const unsigned flags = kDialogueExtendedGlyphs | 2;
  // Original US tokens are unchanged.
  for (int c = 0; c < 256; ++c)
    assert(ExtendedDialogueGlyph(0, c, 42) == -1);
  for (unsigned p = 0; p < 4; ++p) {
    for (unsigned ch = 0; ch < 99; ++ch) {
      unsigned g = ExtendedDialogueGlyph(flags, 0x63+p, ch);
      assert(g == (p+1)*128+ch);
      unsigned off = ExtendedDialogueGlyphOffset(g);
      assert(off >= (p+1)*4096 && off + 272 <= (p+2)*4096);
    }
    assert(ExtendedDialogueGlyph(flags, 0x63+p, 127) == 0x59);
  }
  assert(ExtendedDialogueGlyph(flags, 0x67, 0) == -1);
  assert(ExtendedDialogueGlyphOffset(0x59) == ((0x50*2+9)*16));
  puts("Extended dialogue glyph page test passed");
}
