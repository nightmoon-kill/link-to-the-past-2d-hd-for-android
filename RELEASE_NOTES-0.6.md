## Zelda LTTPHD2D v0.6 — ARM64 preview

### ไทย
- เพิ่มภาพ Screenshot ของเกมในแต่ละช่อง Save State ทั้ง 5 ช่อง จับภาพจากตัวเรนเดอร์หลัก (รวม HD-2D) ก่อนจำลองเฟรมถัดไป
- เก็บภาพ PNG แยกตามสล็อตและโปรไฟล์ US/TH ขนาดสูงสุด 480×270 พิกเซล เซฟเก่าที่ไม่มีภาพยังโหลดได้ตามปกติ
- ลดความทึบของไอคอน State และ Cheat โดยไม่ลดพื้นที่สัมผัส
- เอาเมนู Settings หน้าเลือก US/TH และ Shader ที่เพิ่มใน v0.5 ออกทั้งหมด กลับไปใช้การกำหนดปุ่มตาม config เดิม
- เพิ่มเมนู Cheat ครอบคลุม 40 สูตร PAR จาก Almar’s Guides และ 3 แบบตามความจุเดิม รวม 43 ตัวเลือก ไม่ใส่สูตรที่ซ้ำกันและป้องกันการเลือกค่าที่ชนกัน
- อัปเดตเครดิต Title Screen เป็น Ver 0.6 By นักป้ายยา

### English
- Five Save State slots now display PNG screenshots of the rendered main game view, including HD-2D.
- Thumbnails are captured on a successful save before the next simulation step; saved independently per slot/profile. Existing states without images remain usable.
- More transparent State and Cheat overlay buttons; touch targets unchanged.
- Removed the launcher Settings page and its shader presets and remapping controls. Existing INI/controller behavior is restored.
- All 40 source PAR effects and three adaptive variants (43 choices). Grouped multi-select UI, shared address conflicts prevented.
- No ROMs included. Requires your own supported ROM files. Back up saves before updating.

### Testing
- Synthetic host tests verify thumbnail sizing, orientation, native save-result handoff, all 40 source PAR effects, 64-bit masks, and conflict handling. Codes can change inventory or progression permanently even after unchecking; back up saves. Some codes require real-device/gameplay validation. Screenshots can fail independently of the save itself; in that case the save remains valid, and the UI shows “No preview”.
- ARM64 preview build; real-device rendering and layout still require testing.
