"""Synthetic profile data tests; no actual game contents are needed."""
import struct
import unittest
import extended_dialogue as ed

class TestExtendedDialogue(unittest.TestCase):
    def fixture(self):
        raw = bytearray(0x200000)
        raw[0x7fc0:0x7fd5] = b"ZELDA3 THAI SYNTH".ljust(21, b" ")
        raw[0x7fd5] = 0x20
        raw[0x7fd7] = 0x0b
        struct.pack_into("<HH", raw, 0x7fdc, 0x1234, 0xedcb)
        raw[0x74adf:0x74adf+99] = b'\x06'*99
        for page in range(4):
            p = 0x101000 + page*256
            raw[p:p+128] = bytes((6+page%3,))*128
            raw[0x100000+page*0x8000:0x101000+page*0x8000] = bytes((page+1,))*4096
        struct.pack_into('<HH',raw,0x74703,0xc707,0xc708)
        raw[0x74707] = 1
        for i in range(ed.MESSAGE_COUNT):
            # Synthetic control arguments use values that would otherwise be
            # control codes. Test all four extended pages.
            s = bytes((0x63+i%4, 2, 0x6c, 0, 0x88, 0x7f))
            addr = 0xa19000 + i*len(s)
            raw[0x102000+i*3:0x102003+i*3] = addr.to_bytes(3,'little')
            p = ed._offset(addr)
            raw[p:p+len(s)] = s
        return raw

    def test_compatible_header_and_layout(self):
        ed.validate_thai_rom(self.fixture())

    def test_different_compatible_variant(self):
        raw = self.fixture()
        raw[0x7fc0:0x7fd5] = b"ZELDA3 THAI VARIANT".ljust(21, b" ")
        raw[0x90000] = 123
        ed.validate_thai_rom(raw)

    def test_reject_wrong_profile(self):
        with self.assertRaises(ValueError):
            ed.validate_thai_rom(bytes(0x100000))
        raw = self.fixture()
        raw[0x7fc0] = 0
        with self.assertRaises(ValueError):
            ed.validate_thai_rom(raw)

    def test_reject_wrong_layout_with_valid_header(self):
        raw = self.fixture()
        raw[0x102000:0x102003] = b"\0\0\0"
        with self.assertRaises(ValueError):
            ed.validate_thai_rom(raw)

    def test_extract(self):
        raw = self.fixture()
        messages, fonts, widths = ed.extract(raw)
        self.assertEqual(len(messages), ed.MESSAGE_COUNT)
        self.assertEqual(messages[1], bytes((0x64,2,0x6c,0,1)))
        self.assertEqual(len(fonts), 5*4096)
        self.assertEqual(len(widths), 5*128)
        for page in range(4):
            self.assertEqual(fonts[(page+1)*4096], page+1)
            self.assertEqual(widths[(page+1)*128+2], 6+page%3)
    def test_reject_invalid_pointer(self):
        raw = self.fixture()
        raw[0x102000:0x102003] = b'\0\0\0'
        with self.assertRaises(ValueError): ed.extract(raw)
    def test_reject_bad_glyph(self):
        raw = self.fixture()
        raw[0x109001] = 127
        with self.assertRaises(ValueError): ed.extract(raw)

if __name__ == '__main__':
    unittest.main()
