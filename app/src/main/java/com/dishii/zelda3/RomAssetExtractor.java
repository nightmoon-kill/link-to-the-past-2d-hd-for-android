package com.dishii.zelda3;

import android.content.Context;
import com.chaquo.python.Python;
import com.chaquo.python.PyObject;
import com.chaquo.python.android.AndroidPlatform;
import java.io.IOException;
import java.security.MessageDigest;

// Local user-ROM conversion only. No ROM, extraction patch or game content
// is included; the pinned upstream extraction tools read the selected input.
final class RomAssetExtractor {
    private static final String US_SHA256 =
            "66871d66be19ad2c34c927d6b14cd8eb6fc3181965b6e517cb361f7316009cfb";

    private RomAssetExtractor() {}

    static boolean isOriginalUsRom(byte[] rom) {
        return matches(rom, 1048576, US_SHA256);
    }

    static boolean isThaiRom(byte[] rom) {
        // The Python bridge validates the header and every expanded dialogue
        // pointer and glyph. The Java gate only checks the expected file size.
        return rom != null && rom.length == 2097152;
    }

    private static boolean matches(byte[] rom, int size, String sha) {
        if (rom == null || rom.length != size) return false;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rom);
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest) hex.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
            return sha.equals(hex.toString());
        } catch (java.security.NoSuchAlgorithmException e) {
            return false;
        }
    }

    static synchronized byte[] extract(Context context, byte[] rom, boolean thai) throws IOException {
        if (thai ? !isThaiRom(rom) : !isOriginalUsRom(rom)) {
            throw new IOException(thai ? "Select the expanded Thai ROM (2 MiB), ภาษาไทย V2.0 ของ นอนแปล."
                    : "Select Legend of Zelda, The - A Link to the Past (USA).sfc (1 MiB).");
        }
        try {
            if (!Python.isStarted()) Python.start(new AndroidPlatform(context.getApplicationContext()));
            Python py = Python.getInstance();
            byte[] dat = py.getModule("ooc_rom_extract")
                    .callAttr("extract", rom, context.getCacheDir().getAbsolutePath(), thai)
                    .toJava(byte[].class);
            AssetFileValidator.validate(dat);
            return dat;
        } catch (Exception ex) {
            // The underlying extractor may include temporary input paths in an
            // exception. Never echo them or the game's data to logcat.
            throw new IOException(thai
                    ? "Could not prepare TH ROM. Check that it uses the supported Thai V2.0 expanded layout (2 MiB), and that storage is available."
                    : "Could not prepare the USA ROM. Check the original file and available storage.");
        }
    }
}
