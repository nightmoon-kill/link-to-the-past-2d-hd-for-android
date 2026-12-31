# Zelda LTTPHD2D v0.1 — นักป้ายยา / Convince2Pay

Experimental ARM64 Android build based on JayFiraja's Retroid Pocket Duo fork and OoC's Android port.

## What's new
- Separate **Play US / Play TH** profiles with independent assets, saves, states, configuration and map pins.
- Direct local setup for the supported 2 MiB Thai Minish Cap Link ROM, without requiring a second US ROM. The original USA ROM remains supported through Play US.
- New app label and user-provided launcher icon. Title-screen credit: **Ver 0.1 By นักป้ายยา**.
- Small translucent upper-display controls: one Save State icon opens 5 slots with Save/Load, overwrite confirmation, and dates; one speed control cycles 1×–4×; cheat menu has six checkboxes.
- Inherits the dual-screen companion UI and Retroid Pocket Duo CRT toggle fixes.

## Install
Download the ARM64 APK below, install, and choose your own supported ROM in the corresponding profile. The ROM is **not included**. No original soundtrack or extracted game data is bundled. Separate profile setup is offline and only needed once.
- US: original unmodified USA SNES ROM, 1 MiB.
- TH: supported Thai Minish Cap Link build, 2 MiB. The installer checks the exact tested file's hash; arbitrary ROM hacks and region variants are not supported.

## ข้อควรทราบ
- เลือก ROM US หรือ ROM ไทยในโปรไฟล์ที่ตรงกัน แล้วกด Play US / Play TH
- แยกไฟล์เซฟและ Save State ของทั้งสองโปรไฟล์
- ที่ความเร็ว 2×–4× จะปิดเสียงชั่วคราว ความเร็วจริงขึ้นกับอุปกรณ์
- ทดสอบระบบแปลง ROM ไทยและตรวจสอบข้อมูลข้อความ ฟอนต์ และกราฟิกตัวละครแล้ว แต่ยังไม่ได้ทดสอบการเล่นจริงบน Retroid Pocket Duo ของผู้ใช้
- APK เป็น debug-signed pre-release; สำรองเซฟก่อนอัปเดตหากลายเซ็นไม่ตรงกัน

All original upstream credit and license notices remain in [CREDITS.md](https://github.com/nightmoon-kill/link-to-the-past-2d-hd-for-android/blob/main/CREDITS.md). Unofficial fan project, not affiliated with Nintendo.
