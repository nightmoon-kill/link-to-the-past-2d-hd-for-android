"""Compatibility reader for the expanded four-page Thai dialogue layout.

All message bytes and 2bpp glyphs are read from the locally selected ROM.
There is no embedded dialogue, artwork, ROM patch or fallback English script.
"""
import struct

MARKER = b"TH_DIALOGUE_V1"
FLAG = 4
MESSAGE_COUNT = 397
PAGE_SIZE = 4096
GLYPHS_PER_PAGE = 128
ESCAPE_FIRST = 0x63
ESCAPE_LAST = 0x66
# Number of parameter bytes following native control tokens 0x67..0x7f.
COMMAND_ARGS = (0, 0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 0, 0, 0, 0, 0)


def _offset(address):
    if not address & 0x8000:
        raise ValueError("Invalid LoROM address")
    return ((address >> 16) & 0x7f) * 0x8000 + (address & 0x7fff)


def validate_thai_header(raw):
    """Require the supported expanded LoROM family, not a private file hash."""
    if len(raw) != 0x200000:
        raise ValueError("Thai ROM must be an expanded 2 MiB LoROM")
    if (not raw[0x7fc0:0x7fd5].startswith(b"ZELDA3 THAI ")
            or raw[0x7fd5] not in (0x20, 0x30) or raw[0x7fd7] != 0x0b):
        raise ValueError("Unsupported Thai ROM header")
    inverse, checksum = struct.unpack_from("<HH", raw, 0x7fdc)
    if inverse ^ checksum != 0xffff:
        raise ValueError("Invalid ROM header checksum pair")


def validate_thai_rom(raw):
    validate_thai_header(raw)
    # Fully walk the bounded pointer table, glyphs and message commands.
    extract(raw)


def extract(raw):
    """Return (messages, glyph pages, width pages) as raw local assets."""
    if len(raw) != 0x200000:
        raise ValueError("Expanded dialogue layout requires a 2 MiB ROM")
    # The patch stores a 24-bit pointer for each message, not the stock
    # sequential message stream. In each text bank its first page is font data.
    table = _offset(0xa0a000)
    pointers = [int.from_bytes(raw[table+i*3:table+i*3+3], 'little')
                for i in range(MESSAGE_COUNT)]
    if any(not 0xa1 <= a >> 16 <= 0xa3 or not 0x9000 <= a & 0xffff < 0x10000
           for a in pointers) or any(a >= b for a, b in zip(pointers, pointers[1:])):
        raise ValueError("Unsupported expanded dialogue pointer table")

    fonts = bytearray(raw[_offset(0x8e8000):_offset(0x8e8000)+PAGE_SIZE])
    widths = bytearray(raw[_offset(0x8ecadf):_offset(0x8ecadf)+99]) + bytearray(29)
    for page in range(4):
        start = _offset((0xa0 + page) << 16 | 0x8000)
        fonts += raw[start:start+PAGE_SIZE]
        start = _offset(0xa09000) + page*256
        widths += raw[start:start+GLYPHS_PER_PAGE]

    # Read the old dictionary only when an expanded message still uses a
    # dictionary token. Expand locally, leaving no ambiguous dictionary bytes.
    dt = _offset(0x8ec703)
    first = int.from_bytes(raw[dt:dt+2], 'little')
    count = (first - 0xc703)//2 - 1
    if not 0 < count <= 120 or first != 0xc703 + 2*(count+1):
        raise ValueError("Unsupported dialogue dictionary")
    dictionary = []
    for i in range(count):
        a,b = struct.unpack_from("<HH", raw, dt + i*2)
        if not 0x8000 <= a <= b <= 0xffff or b-a > 256:
            raise ValueError("Invalid dictionary pointer")
        dictionary.append(raw[_offset(0x8e0000 | a):_offset(0x8e0000 | a)+(b-a)])

    messages = []
    ext_count = 0
    for address in pointers:
        pos = _offset(address)
        # Each message is contiguous within its LoROM bank.
        limit = min((pos//0x8000+1)*0x8000, pos+0xdc0)
        out = bytearray()
        while pos < limit:
            token = raw[pos]
            pos += 1
            if token == 0x7f:
                break
            if ESCAPE_FIRST <= token <= ESCAPE_LAST:
                if pos >= limit or raw[pos] >= 99:
                    raise ValueError("Invalid extended glyph")
                glyph = raw[pos]
                width = widths[(token - ESCAPE_FIRST + 1)*128 + glyph]
                if not 1 <= width <= 8:
                    raise ValueError("Invalid extended glyph width")
                out.extend((token, glyph))
                pos += 1
                ext_count += 1
            elif token < ESCAPE_FIRST:
                if not 1 <= widths[token] <= 8:
                    raise ValueError("Invalid base glyph width")
                out.append(token)
            elif token < 0x7f:
                args = COMMAND_ARGS[token-0x67]
                if pos+args > limit:
                    raise ValueError("Truncated text command")
                out.append(token)
                out.extend(raw[pos:pos+args])
                pos += args
            elif 0x88 <= token < 0x88+count:
                word = dictionary[token-0x88]
                if any(c >= ESCAPE_FIRST or not 1 <= widths[c] <= 8 for c in word):
                    raise ValueError("Unsupported dictionary character")
                out.extend(word)
            else:
                raise ValueError("Unsupported expanded dialogue token")
            # Reserve room for runtime replacements, e.g. player names.
            if len(out) > 0xd00:
                raise ValueError("Expanded dialogue exceeds the native buffer")
        else:
            raise ValueError("Missing message terminator")
        messages.append(bytes(out))
    if not ext_count:
        raise ValueError("No expanded dialogue found")
    return messages, bytes(fonts), bytes(widths)


def assets(raw, pack_arrays):
    messages, fonts, widths = extract(raw)
    # A single profile-local language, with extended-glyph flag and the
    # upstream flag disabling original-ROM comparisons.
    return (
        [pack_arrays([b"", pack_arrays(messages)])],
        [pack_arrays([fonts, widths])],
        [pack_arrays([b"th", bytes((0, 0, FLAG | 2))])],
    )
