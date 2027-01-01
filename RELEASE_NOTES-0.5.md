## Zelda LTTPHD2D v0.5 — ARM64 preview

### ไทย
- เพิ่มปุ่ม Settings มุมขวาบนหน้าเลือกเล่น US / TH
- Button Mapping สำหรับ 12 ปุ่ม SNES: กดปุ่มจากจอยเพื่อกำหนด หรือเลือกจากรายการ สลับเมื่อกำหนดซ้ำ และคืนค่าเริ่มต้นได้
- เลือก Shader ได้ครั้งละหนึ่งแบบ: zfast-crt หรือ Pixel Transparency 3.1 (Authentic GBC Fast) ยกเลิกทั้งหมดได้
- การตั้งค่าใช้ร่วมกันทั้ง US / TH โดยไม่เปลี่ยนแปลง ROM หรือเซฟ
- อัปเดตเครดิตหน้า Title เป็น Ver 0.5 By นักป้ายยา

### English
- Launcher Settings with 12-button controller remapping, physical button capture, manual selection, duplicate swapping and reset.
- Mutually exclusive zfast-crt and Pixel Transparency 3.1 shader checkboxes; both can be unchecked.
- Shader post-processing for the main 2D and HD-2D game view; shared launcher preferences across US/TH.
- Existing separate ROM profiles and quick controls remain intact.

### Notes
- Pixel Transparency's original six-pass Authentic GBC Fast GLSL preset is adapted for Android with static motion. GPU performance may vary. With either effect, HD-2D renders at an intermediate resolution capped at 2× SNES height. The companion screen is unchanged.
- L3 and R3 remain reserved. Physical button mapping and mobile GPU behavior require device testing.
- Host GLES smoke test uses synthetic imagery and both presets; Android build is a preview.
- Includes no ROMs. Requires your own supported ROM files; back up saves before updating.
- Shader authors: Greg Hogan (zfast-crt, GPL-2.0-or-later), Matt Akins (Pixel Transparency, MIT), fishku (Authentic GBC grid, CC0). Source and notices are included in the repository and APK.
