# Zelda LTTPHD2D v0.4 — Thai V2.0 compatibility

## ภาษาไทย
- รองรับ **The Legend of Zelda: Alink to the Past [SNES] ภาษาไทย V2.0 ของ นอนแปล** ด้วยการตรวจสอบโครงสร้าง ROM ภาษาไทยแบบขยาย แทน checksum ที่ล็อกไว้กับไฟล์เดิม
- ระบุชื่อ ROM ที่รองรับทั้งสองโปรไฟล์บนหน้าเลือกเกม:
  - US: Legend of Zelda, The - A Link to the Past (USA).sfc
  - TH: The Legend of Zelda: Alink to the Past [SNES] ภาษาไทย V2.0 ของ นอนแปล
- ใช้ Replace TH ROM เพื่อเปลี่ยน ROM; โปรไฟล์ US และ Quick Controls ยังเหมือนเดิม
- ไม่ลบเซฟเดิมอัตโนมัติ โปรดสำรองเซฟก่อนเปลี่ยนรุ่น ROM และเริ่มทดสอบด้วย New Game หรือเซฟในเกมปกติ
- รุ่นทดลอง ยังไม่ได้ยืนยันการเล่นทุกฉากบนอุปกรณ์จริง

## English
- TH imports now validate the supported expanded translation layout rather than requiring a single previous file checksum.
- Added support for the Thai V2.0 translation by นอนแปล, with explicit supported ROM names on both profile cards.
- Previous compatible expanded Thai variants remain supported. US validation, the existing five save-state slots, speed controls, and cheat options are unchanged.
- Back up saves; use Replace TH ROM to change the input. In-game testing is still required.
- No ROM or extracted game data bundled.
