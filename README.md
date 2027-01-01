# Zelda LTTPHD2D for Android — นักป้ายยา

**Version 0.7 · ARM64 · OpenGL ES 3.2 · Dual-screen Android handhelds**

<img width="2048" height="1536" alt="940719673_1202170818847855_6294833334907047484_n" src="https://github.com/user-attachments/assets/837cdddd-056a-4dfb-9916-c93ca58102c5" />
<img width="2048" height="1536" alt="940719573_1202170795514524_1224349419021027283_n" src="https://github.com/user-attachments/assets/4eabcd03-d002-49d9-9fb3-56eeae2e2a20" />
<img width="2048" height="1536" alt="940656049_1202170815514522_2800304891621896703_n" src="https://github.com/user-attachments/assets/71251c29-e54e-497f-a092-0e23bbcbef67" />

An experimental quality-of-life fork of [JayFiraja's Retroid Pocket Duo port](https://github.com/JayFiraja/link-to-the-past-2d-hd-for-android), itself based on [OoC's Android adaptation](https://github.com/ocarina-of-code/link-to-the-past-2d-hd-for-android).

[Download APK / Releases](https://github.com/nightmoon-kill/link-to-the-past-2d-hd-for-android/releases) · [Quick controls documentation](QUICKTOOLS.md) · [Full upstream credits and licenses](CREDITS.md)

## What's new in v0.7

- **Redesigned Cheats UI:** matching the profile and save-state panels, with category navigation, selected-count indicators, a **Selected** category, readable checkbox cards and smaller PAR-code labels.
- Responsive layout: a sidebar on landscape handhelds, horizontal category tabs on narrower screens, and two-column cards when space allows. Controller focus uses a gold outline.
- Changes remain a draft until **Apply**; **Close** discards uncommitted changes, and **Disable all** immediately stops active cheat writes. The 43 options and native cheat logic are unchanged.
- Updated title-screen credit to “Ver 0.7 By นักป้ายยา”.

## What was new in v0.6

- **Save State thumbnails:** each of the five quick-control slots shows a screenshot of the main game renderer at the moment of saving, including the HD-2D view. Images are stored as `saveN.png` beside each profile's state file, at up to 480×270 pixels. Older states without thumbnails remain loadable and show “No preview” until resaved.
- Save State and Cheat overlay controls are more transparent; their touch targets remain unchanged.
- The launcher **Settings** menu, button-mapping page and optional shader presets introduced in v0.5 have been removed. Gamepad controls use the original game's configuration again. Existing save states and ROM profiles are unchanged.
- **Expanded Cheat menu:** all 40 USA-region Pro Action Replay effects listed by [Almar’s Guides](https://almarsguides.com/retro/walkthroughs/snes/games/alinktothepast,zelda/proactionreplay/), with duplicate existing effects reused and three distinct capacity-aware options retained (43 choices total). The menu groups resources, world/movement, items, pendants and equipment. Conflicting values for the same address are mutually exclusive, and options apply during regular play rather than file selection, transitions or replay.
- Item, chest and story changes may persist after unchecking a code; forced health can exceed heart capacity and some PAR codes may interfere with progression. Back up a normal save before experimenting. Tested against synthetic WRAM, not every real gameplay situation.
- Updated title-screen credit to “Ver 0.6 By นักป้ายยา”.

Previous shader credits and source remain in the [v0.5 release](https://github.com/nightmoon-kill/link-to-the-past-2d-hd-for-android/tree/v0.5/app/src/main/assets/quickshaders).

## What's new in v0.4

- Added compatibility for **The Legend of Zelda: Alink to the Past [SNES] ภาษาไทย V2.0 ของ นอนแปล**. The TH importer now checks the expanded Thai ROM layout instead of requiring one previous file's checksum.
- Both profile cards display the supported ROM name. US still requires the original USA ROM; TH still validates its header, message pointers and glyph format, rather than accepting arbitrary ROMs.
- Use **Replace TH ROM** to switch to V2.0. Existing save data is not automatically removed. Back up saves and prefer a normal in-game save or New Game when switching ROM variants.

## What was new in v0.3

- Added local extraction of expanded dialogue pointers and multi-page text fonts, plus native paired-glyph decoding. Previously, the TH profile could load the correct ROM but still decode its original English text table.
- **Existing TH profiles must select their TH ROM again**. The app marks outdated TH assets for reimport; it does not delete existing saves.
- The US profile keeps its original text encoding. The new loader is limited to the supported TH layout, and complete gameplay/rendering still requires device testing. Overlong custom lines may be clipped at the original message box edge.

## What was new in v0.2

- Fixed the native Android file loader: US and TH now read assets, INI, SRAM and save states from the selected profile, not the global US directory. This addresses the reported TH launch error and cross-profile asset selection; expanded text needed the separate v0.3 fix.
- Redesigned the profile chooser and five-slot state menu with a dark green theme, large readable cards, clear states, and controller focus.
- Added a host-native regression test for profile file isolation and no cross-profile fallback.

### Features inherited from v0.1

- Dedicated **Play US** and **Play TH** profiles, with independent saves, save states, settings, map pins and local assets.
- One-time ROM setup for each profile. The TH profile is designed for a specific expanded translation layout, independently of the USA ROM.
- Small semi-transparent main-screen quick controls:
  - one Save State icon opens a five-slot Save/Load list, including dates and overwrite confirmation;
  - one speed icon cycles 1×, 2×, 3×, 4×, then back to 1×;
  - multi-select cheat menu with 43 options (40 PAR effects and 3 capacity-aware variants).
- App title Zelda LTTPHD2D, custom launcher icon, and title-screen credit “Ver 0.7 By นักป้ายยา”.
- Inherited dual-screen map, gear, inventory and the Retroid Pocket Duo CRT filter fix.

## Install and play

1. Download the ARM64 APK from Releases, then install it on an Android handheld supporting ARM64 and OpenGL ES 3.2.
2. Open the app and select the matching file:
   - **US:** Legend of Zelda, The - A Link to the Past (USA).sfc (original USA-region ROM, 1 MiB; .sfc/.smc).
   - **TH:** The Legend of Zelda: Alink to the Past [SNES] ภาษาไทย V2.0 ของ นอนแปล (expanded 2 MiB ROM; .sfc/.smc). Previously compatible expanded Thai variants can also be imported.
3. Wait for local data preparation, then choose **Play US** or **Play TH**. You only need to load each ROM once, except that existing TH users upgrading from v0.1/v0.2 must reimport the TH ROM. Use Android Back and confirm Exit to return to the chooser. Save before changing profiles.

Both profiles use your own local files. No ROM, extracted game data or original soundtrack is included. The US importer verifies the original USA ROM; the TH importer checks a compatible expanded translation layout. Other ROM revisions, hacks and regional versions are not guaranteed. Advanced local asset import remains available.

### Storage

The application ID is `com.ooc.zelda3hd2d.quicktools`. The US profile retains the legacy external files directory and the TH profile is in its `profiles/th/` child. Each profile has its own `saves/`, `zelda3.ini`, game data and map pins. Back up saves before replacing ROMs or reinstalling. v0.1 had a native path bug that could write a TH session's saves into the US directory. v0.2 does not automatically move any legacy saves; it uses each profile's own existing directory. Debug signatures may change between CI builds; do not uninstall without a backup.

## Validation and limitations

The native file-path isolation, expanded text extraction format, glyph index handling, screenshot conversion/handoff, and native PAR code table have automated tests. This does not establish complete gameplay compatibility. ROM-specific code modifications are not necessarily carried into the native engine. The new build has not yet been play-tested on actual Retroid Pocket Duo hardware. At 2×–4× audio is muted and actual speed depends on the device; normal audio resumes at 1×. The upstream hardware performance results are documented in [porting/THOR_DEVICE_TEST.md](porting/THOR_DEVICE_TEST.md), not claimed for this build.

## Build

Java 21, Python 3.10, Android SDK 35, NDK 27.2.12479018.

```sh
git clone https://github.com/nightmoon-kill/link-to-the-past-2d-hd-for-android.git
cd link-to-the-past-2d-hd-for-android
./gradlew -PquickTools :app:assembleDebug
```

Windows: `gradlew.bat -PquickTools :app:assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`.

## ภาษาไทย

แอปนี้เป็น fork ที่เพิ่มเครื่องมือสำหรับการเล่นบนเครื่องเกม Android โดยผู้พัฒนา นักป้ายยา

- เลือก Play US หรือ Play TH จากหน้าเปิดแอป
- โหลดไฟล์ ROM ของตนเองแยกกันครั้งแรก ไม่ต้องโหลดใหม่ทุกครั้ง
- ปุ่ม Save State หนึ่งไอคอน เมนู 5 ช่อง, ปรับความเร็ว 1×–4×, และเมนู Cheat แบบเลือกเปิดปิด
- ไม่มี ROM หรือเพลงเกมแถมมาใน APK และไม่ใช่แอปอย่างเป็นทางการของ Nintendo
- เวอร์ชัน 0.4 รองรับ ROM ภาษาไทย V2.0 ของ นอนแปล และระบุชื่อ ROM ที่รองรับทั้ง US/TH บนหน้าเลือกโปรไฟล์ โปรดสำรองเซฟและใช้ Replace TH ROM เมื่อต้องการเปลี่ยนไฟล์

## Credits

| Project | Contribution |
| --- | --- |
| [Nintendo](https://www.nintendo.com/) | Original intellectual property. |
| [snesrev/zelda3](https://github.com/snesrev/zelda3) | Native engine and resource-extraction foundation. |
| [Waterdish/zelda3-android](https://github.com/Waterdish/zelda3-android) | Android integration. |
| [samyost1/zelda3-android](https://github.com/samyost1/zelda3-android) | Dual-screen foundation and companion interface. |
| [promptnpray/zelda-a-link-to-the-past-3d-remaster](https://github.com/promptnpray/zelda-a-link-to-the-past-3d-remaster) | HD-2D renderer and effects. |
| [ocarina-of-code](https://github.com/ocarina-of-code/link-to-the-past-2d-hd-for-android) | ARM64 Android port and handheld optimization. |
| [JayFiraja](https://github.com/JayFiraja/link-to-the-past-2d-hd-for-android) | Retroid Pocket Duo fork and fixes. |
| [นักป้ายยา / Convince2Pay](https://www.youtube.com/@convince2pay) | Quick controls, dual ROM profiles and v0.1 fork. |
| [Almar's Guides](https://almarsguides.com/retro/walkthroughs/snes/games/alinktothepast,zelda/proactionreplay/) | Reference for RAM cheats. |

The full upstream dependency credits, pinned references and license notices remain in [CREDITS.md](CREDITS.md). This is an unofficial fan project; all original game IP remains with its respective owners. The inherited MIT notices and other dependency licenses remain intact.


### อัปเดต v0.7

- ปรับหน้า Cheat ให้เข้ากับธีมสีเขียวเข้มและทอง แบ่งหมวดชัดเจน พร้อมแสดงจำนวนสูตรที่เลือก มีหมวด Selected สำหรับดูสูตรที่เลือกไว้โดยเฉพาะ
- การ์ด Checkbox อ่านง่ายขึ้น มีโหมดหนึ่งหรือสองคอลัมน์ตามขนาดหน้าจอ และแสดงกรอบโฟกัสสำหรับจอย
- กด Apply เพื่อยืนยัน Close เพื่อยกเลิกการแก้ไขที่ยังไม่ยืนยัน และ Disable all เพื่อหยุดใช้สูตรทั้งหมดทันที คงสูตรเดิมครบ 43 ตัวเลือก

### อัปเดต v0.6

- ช่อง Save State ทั้ง 5 ช่องแสดงภาพจากตอนเซฟ รวมถึงภาพ HD-2D
- ไอคอน State และ Cheat โปร่งใสขึ้น แต่พื้นที่สัมผัสเท่าเดิม
- Cheat มี 43 ตัวเลือก ครอบคลุม 40 สูตรจาก Almar’s Guides และแบบตามความจุเดิม 3 ตัวเลือก จัดกลุ่มพร้อมป้องกันสูตรที่เขียนค่าเดียวกันชนกัน
- นำเมนู Settings หน้าเลือก US/TH และตัวเลือก Shader ออก ใช้การกำหนดปุ่มตามไฟล์ config เดิม
- เซฟเดิมยังใช้ได้ หากไม่มีภาพตัวอย่างให้บันทึกใหม่อีกครั้ง
