# Zelda LTTPHD2D v0.1 — Quick Controls

Based on JayFiraja's Retroid Pocket Duo fork at commit
`678bdbc463287b9afbce3e76942fefd1b83c6acb`. All upstream and fork credits
and license notices remain intact. No original ROM, soundtrack or extracted
game-data file is bundled. Choose your own compatible USA or verified Thai Minish Cap Link ROM in the corresponding profile on first launch. The US profile keeps the legacy files directory and the TH profile uses profiles/th, with separate saves and settings.

## Controls

- Lower right of the main display: one translucent Save State icon. Tap to open
  a five-slot list with individual Save and Load buttons; replacing an existing
  state requires confirmation.
  Slots share `save2.sav` through `save6.sav` with the companion picker.
  The file is written to a temporary file and checked before replacing an existing
  state. The upper-screen tools do not create a screenshot thumbnail.
- One speed button cycles 1× → 2× → 3× → 4× → 1×. At higher speeds we
  advance multiple fixed simulation steps per draw, keep the native audio engine
  advancing, and mute audible output. Actual speed depends on the hardware.
- Cheat button opens a multi-choice dialog with Apply, Disable all, and Cancel.
  Six optional RAM cheats: full current health, full magic, 999 rupees, bombs and
  arrows up to the current upgrade capacity, and small keys in dungeons.
  Cheats start OFF on launch and apply only in regular play, not title screens,
  transitions or replay. Turning a cheat off stops pinning the value; it does not
  undo items or money already gained. Save states can contain modified values.
  Reference: [Almar's Guides PAR codes (USA)](https://almarsguides.com/retro/walkthroughs/snes/games/alinktothepast,zelda/proactionreplay/).
  Equipment, story and collision cheats are intentionally omitted from this first
  test version to reduce softlock risk.

## Build

Use Java 21, Python 3.10, Android SDK platform 35 and NDK 27.2.12479018.

```sh
./gradlew -PquickTools :app:assembleDebug
```

The Quick Controls debug package ID is `com.ooc.zelda3hd2d.quicktools`,
so it can be installed alongside the official and JayFiraja development builds.
It has independent app storage, ROM preparation and saves. Back up original
saves before migrating any compatible state files. Debug signing on ephemeral
CI runners may change between builds; do not uninstall an existing app without
backing up your data.

The **Quick Controls ARM64 APK** GitHub Actions workflow builds, verifies the
signature and ARM64 native library, and uploads the test APK with a checksum.

## Device validation checklist

1. Install the test APK and prepare the original ROM, then reach normal gameplay.
2. On a Retroid Pocket Duo or AYN Thor, confirm the upper tools are visible and
   the existing lower-screen map, gear, controls and CRT toggle still work.
3. Save in each slot, move elsewhere, then load it. Cancel an overwrite and
   verify the older save remains. Restart and confirm all five slots persist.
4. Cycle through speeds and return to 1×; check input, normal-speed audio and
   scene transitions. Measure actual speed on the target device.
5. Enable and disable each cheat independently. Verify file selection and
   transitions still work, and confirm no changes when cheats are off.

Experimental; install alongside the original. Hardware play testing remains necessary.
