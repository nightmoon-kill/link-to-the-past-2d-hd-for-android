# Zelda LTTPHD2D v0.3 — Thai dialogue compatibility preview

## ภาษาไทย
- แก้ระบบอ่านบทสนทนาจาก ROM แบบขยาย และเพิ่มการแสดงผลฟอนต์หลายหน้าในเอนจิน
- โปรไฟล์ TH ที่เคยโหลด ROM ใน v0.1/v0.2 ต้องกด Select TH ROM แล้วเลือกไฟล์ใหม่อีกครั้ง
- คงโปรไฟล์ US, Quick Controls และ Save State 5 ช่องเดิม
- ไม่ลบเซฟเดิมโดยอัตโนมัติ โปรดสำรองเซฟและเริ่มทดสอบจากเซฟเกมปกติหรือ New Game
- รุ่นทดลอง: ยังต้องทดสอบการเล่นจริงบน Android; ข้อความบางบรรทัดที่ยาวเกินกรอบเดิมอาจแสดงไม่ครบ

## English
- Support the expanded text-pointer table and paired, multi-page glyph encoding in the supported Thai ROM layout.
- Reimport the TH ROM after upgrading from v0.1/v0.2; stale TH data is no longer marked playable.
- Existing US profile and quick controls retained. Automated synthetic extractor and native glyph index tests run in CI.
- Preview build: full on-device gameplay remains unverified. Some long custom lines may truncate at the original text-box boundary. Back up saves; prefer a regular in-game save or New Game instead of loading old TH snapshots during initial testing.
- ARM64 APK; no ROM or extracted game data included.
