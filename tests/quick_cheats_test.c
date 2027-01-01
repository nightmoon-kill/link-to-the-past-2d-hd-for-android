#include <assert.h>
#include <stdio.h>
#include "quick_cheats.h"

static uint8_t ram[0x20000];
static void write_byte(uint32_t addr,uint8_t value) {
  assert(addr < sizeof(ram));
  ram[addr]=value;
}
int main(void) {
  QuickCheatRuntime rt={0};
  assert(QC_CHEAT_COUNT==43);
  assert(QC_BIT(QC_RED_MAIL) > UINT32_MAX);
  // Every source code is independently applied to a synthetic WRAM image.
  for(int i=0;i<QC_CHEAT_COUNT;i++) {
    memset(ram,0x19,sizeof(ram));
    QuickCheats_ResetRuntime(&rt);
    ram[0xf36c]=0x30;
    ram[0xf370]=3;
    ram[0xf371]=4;
    QuickCheats_Apply(QC_BIT(i),ram,true,&rt,write_byte);
    const QuickCheatSpec *c=&kQuickCheats[i];
    uint8_t value=c->mode==QC_MODE_HEALTH?0x30:c->mode==QC_MODE_BOMBS?25:c->mode==QC_MODE_ARROWS?50:c->value;
    assert(ram[c->address]==value);
    if(i==QC_RUPEES)assert(ram[0xf361]==3 && ram[0xf360]==0xe7);
  }
  // Duplicate offsets use exclusive groups, never conflicting writes.
  uint64_t mask=QuickCheats_Normalize(QC_BIT(QC_MASTER)|QC_BIT(QC_GOLDEN)|QC_BIT(QC_RED_MAIL)|QC_BIT(QC_BLUE_MAIL));
  assert(mask==(QC_BIT(QC_GOLDEN)|QC_BIT(QC_RED_MAIL)));
  memset(ram,0,sizeof(ram));QuickCheats_ResetRuntime(&rt);
  QuickCheats_Apply(mask,ram,true,&rt,write_byte);
  assert(ram[0xf359]==4&&ram[0xf35b]==2);
  // Dungeon and no-key sentinel guards.
  ram[0xf36f]=0xff;ram[0x403]=0xab;ram[0x45a]=0;
  QuickCheats_Apply(QC_BIT(QC_KEYS)|QC_BIT(QC_RESTOCK)|QC_BIT(QC_TORCHES),ram,false,&rt,write_byte);
  assert(ram[0xf36f]==0xff&&ram[0x403]==0xab&&ram[0x45a]==0);
  QuickCheats_Apply(QC_BIT(QC_KEYS),ram,true,&rt,write_byte);assert(ram[0xf36f]==0xff);
  // Runtime toggles restore the prior value only if still forced.
  ram[0x55]=0;ram[0x37b]=0;ram[0x5e]=3;
  QuickCheats_Apply(QC_BIT(QC_CAPE_MODE)|QC_BIT(QC_NO_COLLISION)|QC_BIT(QC_MOVE_FAST),ram,true,&rt,write_byte);
  assert(ram[0x55]==1&&ram[0x37b]==1&&ram[0x5e]==0x10);
  ram[0x5e]=7;
  QuickCheats_Apply(0,ram,true,&rt,write_byte);
  assert(ram[0x55]==0&&ram[0x37b]==0&&ram[0x5e]==7);
  puts("43 cheat options, exact source values, exclusivity and runtime cleanup passed.");
}
