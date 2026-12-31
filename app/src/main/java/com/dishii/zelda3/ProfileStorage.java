package com.dishii.zelda3;

import android.content.Context;
import java.io.File;
import java.io.InputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/** The US profile keeps the legacy directory; the Thai profile has its own
 * assets, configuration, SRAM, save states, map pins and settings. */
final class ProfileStorage {
    static final String EXTRA_THAI = "com.ooc.zelda3hd2d.PROFILE_THAI";
    private static volatile boolean activeThai;
    private ProfileStorage() {}
    static void activate(boolean thai) { activeThai = thai; }
    static File directory(Context context, boolean thai) {
        File root = context.getExternalFilesDir(null);
        if (root == null) return null;
        return thai ? new File(root, "profiles/th") : root;
    }
    static void prepare(Context context, boolean thai) throws IOException {
        File dir = directory(context, thai);
        if (dir == null || (!dir.isDirectory() && !dir.mkdirs()))
            throw new IOException("Profile storage unavailable.");
        File saves = new File(dir, "saves");
        if (!saves.isDirectory() && !saves.mkdirs())
            throw new IOException("Cannot create profile saves folder.");
        File ini = new File(dir, "zelda3.ini");
        if (!ini.isFile() || ini.length() == 0) {
            File tmp = new File(dir, "zelda3.ini.setup.tmp");
            try (InputStream in = context.getAssets().open("zelda3.ini");
                 FileOutputStream out = new FileOutputStream(tmp)) {
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) != -1) out.write(b, 0, n);
                out.getFD().sync();
            }
            if (!tmp.renameTo(ini)) {
                tmp.delete();
                throw new IOException("Cannot prepare profile configuration.");
            }
        }
    }
    static File activeDirectory(Context context) {
        return directory(context, activeThai);
    }
}
