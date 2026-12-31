# Zelda LTTPHD2D v0.2 — Profile fix & UI refresh

## Fixed
- The Android native file reader previously prefixed every relative path with the app-wide external directory. This caused Play TH to fail if US was absent, or to load US assets if US was installed. It now resolves the selected profile directory consistently for game assets, configuration, SRAM, backup SRAM and all state slots.
- Verify the selected profile's data before launching; prepare its configuration and save directory before the native thread starts.
- Regression-tested the native Android read path using distinct synthetic US/TH data files, checking that missing TH data never falls back to US and that state and SRAM paths remain isolated.

## UI
- New landscape profile chooser: two cards for US and TH with a readiness badge, large Play and Select/Replace ROM buttons, clear controller focus and a separate Advanced menu.
- New five-slot Save State dialog: occupied/empty states, timestamps, aligned Save and Load controls, overwrite confirmation, responsive scrolling and dark green styling.
- Title credit updated to Ver 0.2 By นักป้ายยา.

## Important / ข้อควรทราบ
- โปรไฟล์ไทยแก้ปัญหาเปิดเล่นแล้วกลายเป็น US และเปิดไม่ได้เมื่อยังไม่โหลด US
- ROM ไทยเดิมที่รองรับใน v0.1 ไม่ต้องโหลดใหม่ หากติดตั้งอัปเดตได้และไฟล์ข้อมูลเดิมยังอยู่
- v0.1 could accidentally write TH-session saves into the US directory. v0.2 does not move or delete existing saves. Back them up before upgrading.
- Debug signing may differ between CI builds; if Android rejects the update, back up saves before uninstalling.
- Build and host regression test are verified in CI; actual Android handheld gameplay and visual layout remain to be play-tested.
- No original ROM, soundtrack or extracted game assets are bundled.
