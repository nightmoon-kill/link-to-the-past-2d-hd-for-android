## Zelda LTTPHD2D v0.7 — ARM64 preview

### ไทย
- ปรับหน้าสูตรโกงใหม่ทั้งหมด ใช้ธีมสีเขียวเข้มและทองแบบเดียวกับหน้าเลือก ROM และ Save State
- เลือกหมวด Resources, World, Items, Pendants, Equipment หรือ Selected เพื่อดูเฉพาะสูตรที่เลือกไว้ พร้อมตัวนับจำนวนสูตร
- Checkbox แบบการ์ดที่อ่านง่าย แยกรหัส PAR ออกจากชื่อสูตร และแสดงสีต่างกันเมื่อเลือกหรือใช้จอยโฟกัส
- ปรับเลย์เอาต์ตามขนาดจอ: เมนูหมวดด้านข้างหรือด้านบน และหนึ่งหรือสองคอลัมน์
- ปุ่ม Apply และ Disable all อยู่ด้านล่างตลอด กด Close เพื่อยกเลิกการเลือกที่ยังไม่ได้ยืนยัน
- คงสูตรเดิมครบ 43 ตัวเลือก ไม่เปลี่ยนระบบ Cheat, ROM US/TH หรือ Save State อัปเดตเครดิตเป็น Ver 0.7 By นักป้ายยา

### English
- Redesigned the Cheat picker with a dark green and gold theme, category navigation, selected counts and a Selected-only view.
- Readable checkbox cards, separate PAR code labels, responsive one/two-column layouts and gold controller-focus outlines.
- Fixed Apply / Disable all footer; Close discards unapplied changes. All 43 cheat options and native functionality are unchanged.
- Version 0.7 title-screen credit. Existing ROM profiles and save states remain intact.

### Testing
- Catalog ordering, native PAR application, selection draft, category filtering, mutually exclusive values and 64-bit masks are covered by automated tests.
- ARM64 preview; physical-device layout and controller navigation still require testing.
- No ROMs included. Back up saves before using cheats; some effects may permanently change progression.
