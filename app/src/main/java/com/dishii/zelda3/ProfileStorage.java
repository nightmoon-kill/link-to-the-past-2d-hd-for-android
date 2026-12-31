package com.dishii.zelda3;

import android.content.Context;
import java.io.File;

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
    static File activeDirectory(Context context) {
        return directory(context, activeThai);
    }
}
