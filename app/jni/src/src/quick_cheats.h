#ifndef QUICK_CHEATS_H
#define QUICK_CHEATS_H
#include <stdbool.h>
#include <stdint.h>
#include <string.h>

// PAR WRAM addresses for the USA release, also used by the native port.
// Source: https://almarsguides.com/retro/walkthroughs/snes/games/alinktothepast,zelda/proactionreplay/
// The list order is shared with the Android menu; test_cheat_catalog.py checks it.
enum {
  QC_HEALTH_AUTO,
  QC_MAGIC,
  QC_RUPEES,
  QC_BOMBS_AUTO,
  QC_ARROWS_AUTO,
  QC_KEYS,
  QC_HEALTH20,
  QC_HEALTH10,
  QC_BOMBS50,
  QC_ARROWS70,
  QC_NO_COLLISION,
  QC_RESTOCK,
  QC_MOVE_FAST,
  QC_TORCHES,
  QC_CAPE_MODE,
  QC_BOOTS,
  QC_SOMARIA,
  QC_BYRNA,
  QC_CAPE,
  QC_ICE,
  QC_FIRE,
  QC_HOOKSHOT,
  QC_BOW,
  QC_BOMBOS,
  QC_ETHER,
  QC_QUAKE,
  QC_GLOVE,
  QC_FLIPPERS,
  QC_PEARL,
  QC_WISDOM,
  QC_POWER,
  QC_COURAGE,
  QC_PENDANTS,
  QC_MITT,
  QC_SILVER,
  QC_MIRROR,
  QC_MASTER,
  QC_TEMPERED,
  QC_GOLDEN,
  QC_RED_SHIELD,
  QC_MIRROR_SHIELD,
  QC_BLUE_MAIL,
  QC_RED_MAIL,
  QC_CHEAT_COUNT
};
#define QC_CHEAT_MASK ((UINT64_C(1) << QC_CHEAT_COUNT) - UINT64_C(1))
#define QC_BIT(i) (UINT64_C(1) << (i))
enum QuickCheatMode {
  QC_MODE_BYTE, QC_MODE_HEALTH, QC_MODE_BOMBS, QC_MODE_ARROWS,
  QC_MODE_KEYS, QC_MODE_RUPEES, QC_MODE_INDOOR, QC_MODE_TRANSIENT
};
typedef struct QuickCheatSpec {
  uint32_t address;
  uint8_t value, mode, group;
} QuickCheatSpec;
static const QuickCheatSpec kQuickCheats[QC_CHEAT_COUNT] = {
  [QC_HEALTH_AUTO] = {0xf36d,0x00,QC_MODE_HEALTH,1}, // Adaptive
  [QC_MAGIC] = {0xf36e,0x80,QC_MODE_BYTE,0}, // 7EF36E80
  [QC_RUPEES] = {0xf360,0xe7,QC_MODE_RUPEES,0}, // 7EF360E7 + 7EF36103
  [QC_BOMBS_AUTO] = {0xf343,0x00,QC_MODE_BOMBS,2}, // Adaptive
  [QC_ARROWS_AUTO] = {0xf377,0x00,QC_MODE_ARROWS,3}, // Adaptive
  [QC_KEYS] = {0xf36f,0x09,QC_MODE_KEYS,0}, // 7EF36F09
  [QC_HEALTH20] = {0xf36d,0xa0,QC_MODE_BYTE,1}, // 7EF36DA0
  [QC_HEALTH10] = {0xf36d,0x50,QC_MODE_BYTE,1}, // 7EF36D50
  [QC_BOMBS50] = {0xf343,0x32,QC_MODE_BYTE,2}, // 7EF34332
  [QC_ARROWS70] = {0xf377,0x46,QC_MODE_BYTE,3}, // 7EF37746
  [QC_NO_COLLISION] = {0x037b,0x01,QC_MODE_TRANSIENT,0}, // 7E037B01
  [QC_RESTOCK] = {0x0403,0x00,QC_MODE_INDOOR,0}, // 7E040300
  [QC_MOVE_FAST] = {0x005e,0x10,QC_MODE_TRANSIENT,0}, // 7E005E10
  [QC_TORCHES] = {0x045a,0x03,QC_MODE_INDOOR,0}, // 7E045A03
  [QC_CAPE_MODE] = {0x0055,0x01,QC_MODE_TRANSIENT,0}, // 7E005501
  [QC_BOOTS] = {0xf355,0x01,QC_MODE_BYTE,0}, // 7EF35501
  [QC_SOMARIA] = {0xf350,0x01,QC_MODE_BYTE,0}, // 7EF35001
  [QC_BYRNA] = {0xf351,0x01,QC_MODE_BYTE,0}, // 7EF35101
  [QC_CAPE] = {0xf352,0x01,QC_MODE_BYTE,0}, // 7EF35201
  [QC_ICE] = {0xf346,0x01,QC_MODE_BYTE,0}, // 7EF34601
  [QC_FIRE] = {0xf345,0x01,QC_MODE_BYTE,0}, // 7EF34501
  [QC_HOOKSHOT] = {0xf342,0x01,QC_MODE_BYTE,0}, // 7EF34201
  [QC_BOW] = {0xf340,0x01,QC_MODE_BYTE,4}, // 7EF34001
  [QC_BOMBOS] = {0xf347,0x01,QC_MODE_BYTE,0}, // 7EF34701
  [QC_ETHER] = {0xf348,0x01,QC_MODE_BYTE,0}, // 7EF34801
  [QC_QUAKE] = {0xf349,0x01,QC_MODE_BYTE,0}, // 7EF34901
  [QC_GLOVE] = {0xf354,0x01,QC_MODE_BYTE,5}, // 7EF35401
  [QC_FLIPPERS] = {0xf356,0x01,QC_MODE_BYTE,0}, // 7EF35601
  [QC_PEARL] = {0xf357,0x01,QC_MODE_BYTE,0}, // 7EF35701
  [QC_WISDOM] = {0xf374,0x01,QC_MODE_BYTE,6}, // 7EF37401
  [QC_POWER] = {0xf374,0x02,QC_MODE_BYTE,6}, // 7EF37402
  [QC_COURAGE] = {0xf374,0x04,QC_MODE_BYTE,6}, // 7EF37404
  [QC_PENDANTS] = {0xf374,0x07,QC_MODE_BYTE,6}, // 7EF37407
  [QC_MITT] = {0xf354,0x02,QC_MODE_BYTE,5}, // 7EF35402
  [QC_SILVER] = {0xf340,0x04,QC_MODE_BYTE,4}, // 7EF34004
  [QC_MIRROR] = {0xf353,0x02,QC_MODE_BYTE,0}, // 7EF35302
  [QC_MASTER] = {0xf359,0x02,QC_MODE_BYTE,7}, // 7EF35902
  [QC_TEMPERED] = {0xf359,0x03,QC_MODE_BYTE,7}, // 7EF35903
  [QC_GOLDEN] = {0xf359,0x04,QC_MODE_BYTE,7}, // 7EF35904
  [QC_RED_SHIELD] = {0xf35a,0x02,QC_MODE_BYTE,8}, // 7EF35A02
  [QC_MIRROR_SHIELD] = {0xf35a,0x03,QC_MODE_BYTE,8}, // 7EF35A03
  [QC_BLUE_MAIL] = {0xf35b,0x01,QC_MODE_BYTE,9}, // 7EF35B01
  [QC_RED_MAIL] = {0xf35b,0x02,QC_MODE_BYTE,9}, // 7EF35B02
};

static inline uint64_t QuickCheats_Normalize(uint64_t mask) {
  // UI swaps conflicting options; sanitize combinations from direct JNI calls too.
  mask &= QC_CHEAT_MASK;
  unsigned seen = 0;
  for (int i=QC_CHEAT_COUNT-1; i>=0; --i) {
    unsigned g=kQuickCheats[i].group;
    if (g && (mask & QC_BIT(i))) {
      if (seen & (1u<<g)) mask &= ~QC_BIT(i);
      else seen |= 1u<<g;
    }
  }
  return mask;
}

// Runtime flags may be cleared on disable when their value is still the one
// we forced; don't undo permanent inventory or progression changes.
typedef struct QuickCheatRuntime {
  uint64_t tracked;
  uint8_t natural[QC_CHEAT_COUNT];
} QuickCheatRuntime;
typedef void (*QuickCheatWriteFn)(uint32_t, uint8_t);
static inline void QuickCheats_ResetRuntime(QuickCheatRuntime *rt) {
  memset(rt,0,sizeof(*rt));
}
static inline void QuickCheats_Apply(uint64_t mask, const uint8_t *ram, bool indoors,
                                    QuickCheatRuntime *rt, QuickCheatWriteFn write) {
  if (!(mask | rt->tracked)) return;
  mask=QuickCheats_Normalize(mask);
  for (int i=0;i<QC_CHEAT_COUNT;++i) {
    const QuickCheatSpec *c=&kQuickCheats[i];
    uint64_t bit=QC_BIT(i);
    if (!(mask & bit)) {
      if (rt->tracked & bit) {
        if (ram[c->address]==c->value) write(c->address,rt->natural[i]);
        rt->tracked &= ~bit;
      }
      continue;
    }
    uint8_t value=c->value;
    switch (c->mode) {
      case QC_MODE_HEALTH:
        value=ram[0xf36c]; if (!value || value>160) continue; break;
      case QC_MODE_BOMBS:
        value=ram[0xf370]; if (value>7) continue;
        value=value==7?50:10+5*value; break;
      case QC_MODE_ARROWS:
        value=ram[0xf371]; if (value>7) continue;
        value=value==7?70:30+5*value; break;
      case QC_MODE_KEYS:
        if (!indoors || ram[c->address]==0xff) continue;
        break;
      case QC_MODE_INDOOR:
        if (!indoors) continue;
        break;
      case QC_MODE_RUPEES:
        write(c->address+1,3); break;
      case QC_MODE_TRANSIENT:
        if (!(rt->tracked & bit) || ram[c->address]!=c->value)
          rt->natural[i]=ram[c->address];
        rt->tracked |= bit;
        break;
      default: break;
    }
    write(c->address,value);
  }
}
#endif
