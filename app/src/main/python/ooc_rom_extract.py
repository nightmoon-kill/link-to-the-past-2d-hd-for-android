"""ROM-only extraction bridge, based on the existing MIT-licensed resource tools.
Inputs are the user's own local ROM. No ROM, extracted assets or music included.
Every generated intermediate is stored in an isolated temporary directory.
"""
import contextlib
import hashlib
import io
import os
from pathlib import Path
from tempfile import TemporaryDirectory
from types import SimpleNamespace
from threading import Lock

# The original USA ROM retains its upstream published checksum. Thai
# variants are validated by the supported header and expanded dialogue layout.
USA_SHA256 = "66871d66be19ad2c34c927d6b14cd8eb6fc3181965b6e517cb361f7316009cfb"
_lock = Lock()

def extract(rom, cache_dir, thai=False):
    raw = bytes(rom)
    expected_size = 2097152 if thai else 1048576
    if len(raw) == expected_size + 512:
        raw = raw[512:]
    if thai:
        from extended_dialogue import validate_thai_rom
        validate_thai_rom(raw)
    elif len(raw) != expected_size or hashlib.sha256(raw).hexdigest() != USA_SHA256:
        raise ValueError("Select the original USA ROM (.sfc or .smc).")
    with _lock:
        # Upstream helpers use relative file paths and module-global state.
        # Do not run them concurrently or leave their working directory active.
        old = os.getcwd()
        with TemporaryDirectory(prefix="ooc-rom-", dir=cache_dir) as tmp:
            scratch = Path(tmp) / "work"
            scratch.mkdir()
            try:
                os.chdir(scratch)
                # The input is verified above. Keep it in memory; never write
                # a copy of the ROM itself to internal/external storage.
                import util
                loaded = util.LoadedRom.__new__(util.LoadedRom)
                loaded.ROM = raw
                # Base resources retain the USA layout. The compiler handles
                # expanded Thai dialogue and font pages separately.
                loaded.language = "us"
                util.ROM = loaded
                # Decode/convert only data supplied in the locally selected file.
                import extract_resources
                import extract_music
                import compile_resources
                # US and TH may be prepared consecutively in one launcher process.
                # Clear upstream memoizers which otherwise retain the earlier ROM's
                # data under address-only cache keys.
                for module in (util, extract_resources, compile_resources):
                    for fn in vars(module).values():
                        if callable(getattr(fn, "cache_clear", None)):
                            fn.cache_clear()
                # Suppress internal text output; never log game data or user paths.
                with contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
                    extract_resources.make_directories()
                    if thai:
                        extract_resources.print_all_overworld_areas()
                        extract_resources.print_all_dungeon_rooms()
                        extract_resources.print_overlay_rooms()
                        extract_resources.print_default_rooms()
                        with open("map32_to_map16.txt", "w", encoding="utf8") as table:
                            extract_resources.print_map32_to_map16(table)
                    else:
                        extract_resources.print_all_text_stuff()
                    extract_music.extract_sound_data(util.ROM)
                    compile_resources.ROM = util.ROM
                    compile_resources.assets.clear()
                    compile_resources.main(SimpleNamespace(
                        sprites_from_png=False, languages=None, print_assets_header=False))
                return (Path(tmp) / "zelda3_assets.dat").read_bytes()
            finally:
                # Drop source ROM references and per-ROM caches after extraction.
                for module in (locals().get("util"), locals().get("extract_resources"),
                               locals().get("compile_resources")):
                    if module is not None:
                        for fn in vars(module).values():
                            if callable(getattr(fn, "cache_clear", None)):
                                fn.cache_clear()
                if "compile_resources" in locals():
                    compile_resources.assets.clear()
                    compile_resources.ROM = None
                if "util" in locals():
                    util.ROM = None
                os.chdir(old)
