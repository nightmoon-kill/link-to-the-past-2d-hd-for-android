package com.dishii.zelda3;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.ImageView;
import android.graphics.Typeface;
import android.content.res.ColorStateList;
import android.widget.TextView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class SetupActivity extends Activity {
    private static final String TAG = "ZeldaProfileSetup";
    private static final String ASSETS_DAT = "zelda3_assets.dat";
    private static final int PICK_US = 1001, PICK_TH = 1002, IMPORT_US = 1003,
            IMPORT_TH = 1004, PICK_BPS = 1005;
    private static final int MAX_INPUT_SIZE = 16 * 1024 * 1024;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Button[] selects = new Button[2], plays = new Button[2];
    private final TextView[] descriptions = new TextView[2], badges = new TextView[2];
    private TextView statusView;
    private ProgressBar spinner;
    private Button patchButton;
    private byte[] selectedPatch;
    private boolean working;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CrashLog.install(this);
        buildUi();
    }

    @Override protected void onResume() {
        super.onResume();
        if (plays[0] != null) refresh();
    }

    private File directory(boolean thai) {
        return ProfileStorage.directory(this, thai);
    }

    private boolean assetsReady(boolean thai) {
        File dir = directory(thai);
        if (dir == null) return false;
        File dat = new File(dir, ASSETS_DAT);
        return dat.isFile() && dat.length() > 1000 && (!thai || AssetFileValidator.isThaiData(dat));
    }

    private void launchGame(boolean thai) {
        if (working || !assetsReady(thai)) return;
        try {
            ProfileStorage.prepare(this, thai);
            LauncherSettings.prepare(this, thai);
            try (InputStream in = new java.io.FileInputStream(new File(directory(thai), ASSETS_DAT))) {
                AssetFileValidator.validateProfile(readFully(in), thai);
            }
        } catch (IOException e) {
            status("Cannot start " + (thai ? "TH" : "US") + ": " + e.getMessage(), true);
            return;
        }
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(ProfileStorage.EXTRA_THAI, thai);
        int display = swapDisplayId(thai);
        if (display != -1 && Build.VERSION.SDK_INT >= 26) {
            try {
                android.app.ActivityOptions options = android.app.ActivityOptions.makeBasic();
                options.setLaunchDisplayId(display);
                startActivity(intent, options.toBundle());
                finish();
                return;
            } catch (RuntimeException e) {
                Log.w(TAG, "Launch on selected display refused", e);
            }
        }
        startActivity(intent);
        finish();
    }

    private int swapDisplayId(boolean thai) {
        File dir = ProfileStorage.directory(this, thai);
        if (dir == null || !readIniBool(new File(dir, "zelda3.ini"), "[General]", "SecondScreenSwap")) {
            return -1;
        }
        android.hardware.display.DisplayManager dm =
                (android.hardware.display.DisplayManager) getSystemService(DISPLAY_SERVICE);
        for (android.view.Display d : dm.getDisplays()) {
            if (d.getDisplayId() != android.view.Display.DEFAULT_DISPLAY) {
                return d.getDisplayId();
            }
        }
        return -1;
    }

    /** Minimal `key = value` lookup inside one [section] of an ini file. */
    private static boolean readIniBool(File ini, String section, String key) {
        try (java.io.BufferedReader in = new java.io.BufferedReader(new java.io.FileReader(ini))) {
            String line, cur = "";
            while ((line = in.readLine()) != null) {
                String t = line.trim();
                if (t.startsWith("[")) {
                    cur = t;
                } else if (cur.equalsIgnoreCase(section)
                        && t.toLowerCase().startsWith(key.toLowerCase())
                        && t.substring(key.length()).trim().startsWith("=")) {
                    String v = t.substring(t.indexOf('=') + 1).trim();
                    return v.equals("1") || v.equalsIgnoreCase("true");
                }
            }
        } catch (IOException ignored) {
        }
        return false;
    }


    private int dp(int size) {
        return Math.round(size * getResources().getDisplayMetrics().density);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        return MenuStyle.text(this, value, size, color, bold);
    }

    private LinearLayout.LayoutParams margins(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return p;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(dp(24), dp(18), dp(24), dp(18));
        android.graphics.drawable.GradientDrawable backdrop = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xff23372a, MenuStyle.BG, 0xff111916});
        root.setBackground(backdrop);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header, margins(-1, -2, 0, 0, 0, 14));
        ImageView mark = new ImageView(this);
        mark.setImageDrawable(getDrawable(R.drawable.app_icon));
        mark.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mark.setBackground(MenuStyle.panel(this, MenuStyle.PANEL, MenuStyle.BORDER, 12));
        mark.setClipToOutline(true);
        header.addView(mark, margins(dp(58), dp(58), 0, 0, 12, 0));
        LinearLayout headings = new LinearLayout(this);
        headings.setOrientation(LinearLayout.VERTICAL);
        header.addView(headings, new LinearLayout.LayoutParams(0, -2, 1));
        headings.addView(text("Zelda LTTPHD2D", 23, MenuStyle.TEXT, true));
        headings.addView(text("Ver 0.5  ·  นักป้ายยา", 12, MenuStyle.GOLD, false), margins(-1, -2, 0, 5, 0, 0));
        Button settings = MenuStyle.action(this, "Settings", false);
        settings.setOnClickListener(v -> { if (!working) LauncherSettings.show(this); });
        header.addView(settings, margins(-2, dp(42), 8, 0, 0, 0));
        TextView choose = text("Choose your profile", 17, MenuStyle.TEXT, true);
        root.addView(choose, margins(-1, -2, 0, 0, 0, 10));

        boolean wide = getResources().getConfiguration().screenWidthDp >= 520;
        LinearLayout profiles = new LinearLayout(this);
        profiles.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        root.addView(profiles, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < 2; i++) {
            final boolean thai = i == 1;
            LinearLayout panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(16), dp(14), dp(16), dp(14));
            panel.setBackground(MenuStyle.panel(this, MenuStyle.PANEL, MenuStyle.BORDER, 17));
            LinearLayout.LayoutParams pp = wide ? new LinearLayout.LayoutParams(0, -2, 1)
                    : new LinearLayout.LayoutParams(-1, -2);
            pp.setMargins(0, 0, wide && i == 0 ? dp(12) : 0, wide ? 0 : dp(10));
            profiles.addView(panel, pp);

            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            panel.addView(top);
            TextView code = text(thai ? "TH" : "US", 29, thai ? MenuStyle.GOLD : MenuStyle.GREEN, true);
            top.addView(code, new LinearLayout.LayoutParams(0, -2, 1));
            badges[i] = text("", 11, MenuStyle.MUTED, true);
            badges[i].setPadding(dp(9), dp(6), dp(9), dp(6));
            top.addView(badges[i]);
            panel.addView(text(thai ? "ภาษาไทย" : "English", 22, MenuStyle.TEXT, true),
                    margins(-1, -2, 0, 10, 0, 0));
            panel.addView(text("ROM ที่รองรับ", 11, MenuStyle.GOLD, true),
                    margins(-1, -2, 0, 5, 0, 3));
            TextView variant = text(thai
                    ? "The Legend of Zelda: Alink to the Past [SNES] ภาษาไทย V2.0 ของ นอนแปล"
                    : "Legend of Zelda, The - A Link to the Past (USA).sfc",
                    13, MenuStyle.MUTED, false);
            panel.addView(variant, margins(-1, -2, 0, 0, 0, 12));
            View line = new View(this);
            line.setBackgroundColor(MenuStyle.BORDER);
            panel.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
            descriptions[i] = text("", 12, MenuStyle.MUTED, false);
            descriptions[i].setMinHeight(dp(32));
            descriptions[i].setGravity(Gravity.CENTER_VERTICAL);
            panel.addView(descriptions[i], margins(-1, -2, 0, 8, 0, 5));

            plays[i] = MenuStyle.action(this, thai ? "Play TH" : "Play US", true);
            plays[i].setOnClickListener(v -> launchGame(thai));
            panel.addView(plays[i], margins(-1, dp(48), 0, 0, 0, 7));
            selects[i] = MenuStyle.action(this, thai ? "Select TH ROM" : "Select US ROM", false);
            selects[i].setOnClickListener(v -> confirmPick(thai, thai ? PICK_TH : PICK_US));
            panel.addView(selects[i], new LinearLayout.LayoutParams(-1, dp(40)));
        }

        LinearLayout footer = new LinearLayout(this);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(footer, margins(-1, -2, 0, 12, 0, 0));
        statusView = text("Your ROMs, saves and settings stay separate.", 12, MenuStyle.MUTED, false);
        footer.addView(statusView, new LinearLayout.LayoutParams(0, -2, 1));
        spinner = new ProgressBar(this);
        spinner.setIndeterminateTintList(ColorStateList.valueOf(MenuStyle.GREEN));
        spinner.setVisibility(View.GONE);
        footer.addView(spinner, margins(dp(23), dp(23), 8, 0, 8, 0));
        patchButton = MenuStyle.action(this, "Advanced", false);
        patchButton.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Advanced import")
                .setItems(new String[]{"Import US assets (.dat)", "Import TH assets (.dat)", "Select US extraction patch (.bps)"},
                        (d, which) -> {
                            if (which == 0) confirmPick(false, IMPORT_US);
                            else if (which == 1) confirmPick(true, IMPORT_TH);
                            else pickFile(PICK_BPS);
                        }).setNegativeButton("Cancel", null).show());
        footer.addView(patchButton, margins(-2, dp(38), 9, 0, 0, 0));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(scroll);
        refresh();
        (assetsReady(false) ? plays[0] : assetsReady(true) ? plays[1] : selects[0]).requestFocus();
    }

    private void refresh() {
        for (int i = 0; i < 2; i++) {
            boolean thai = i == 1, ready = assetsReady(thai);
            boolean oldThai = thai && !ready && directory(true) != null
                    && new File(directory(true), ASSETS_DAT).isFile();
            badges[i].setText(ready ? "READY" : oldThai ? "REIMPORT TH" : "ROM REQUIRED");
            badges[i].setTextColor(ready ? MenuStyle.GREEN : MenuStyle.GOLD);
            badges[i].setBackground(MenuStyle.panel(this, ready ? 0xff284437 : 0xff3b3425,
                    ready ? 0xff436b4d : 0xff635536, 13));
            descriptions[i].setText(ready ? "ROM prepared · Ready to play"
                    : oldThai ? "Thai dialogue updated · Select TH ROM again"
                    : thai ? "Select TH ROM · 2 MiB (.sfc/.smc)"
                    : "Select US ROM · 1 MiB (.sfc/.smc)");
            selects[i].setText(ready ? (thai ? "Replace TH ROM" : "Replace US ROM")
                    : (thai ? "Select TH ROM" : "Select US ROM"));
            selects[i].setEnabled(!working);
            plays[i].setEnabled(!working && ready);
        }
        patchButton.setEnabled(!working);
        spinner.setVisibility(working ? View.VISIBLE : View.GONE);
    }

    private void confirmPick(boolean thai, int request) {
        if (working) return;
        if (!assetsReady(thai)) {
            pickFile(request);
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Replace " + (thai ? "TH" : "US") + " game data?")
                .setMessage("Existing saves are retained. A different ROM can make old states incompatible. Back up your saves first.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Replace", (d, w) -> pickFile(request))
                .show();
    }

    private void pickFile(int request) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try { startActivityForResult(intent, request); }
        catch (android.content.ActivityNotFoundException e) { status("No file picker available.", true); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null || working) return;
        if (request != PICK_US && request != PICK_TH && request != IMPORT_US &&
                request != IMPORT_TH && request != PICK_BPS) return;
        final Uri uri = data.getData();
        final boolean thai = request == PICK_TH || request == IMPORT_TH;
        working = true;
        status("Preparing " + (thai ? "TH" : "US") + " game data locally…", false);
        refresh();
        new Thread(() -> {
            String error = null;
            try {
                byte[] input = readUri(uri);
                if (request == PICK_BPS) {
                    BpsPatcher.validatePatch(input);
                    selectedPatch = input;
                } else {
                    File dir = directory(thai);
                    if (dir == null || (!dir.isDirectory() && !dir.mkdirs()))
                        throw new IOException("Profile storage unavailable.");
                    byte[] dat;
                    if (request == IMPORT_US || request == IMPORT_TH) {
                        dat = input;
                    } else {
                        byte[] rom = stripCopierHeader(input);
                        if (!thai && selectedPatch != null) {
                            if (!BpsPatcher.matchesSource(rom, selectedPatch))
                                throw new IOException("This ROM does not match the selected extraction patch.");
                            dat = BpsPatcher.apply(rom, selectedPatch);
                        } else {
                            dat = RomAssetExtractor.extract(this, rom, thai);
                        }
                    }
                    saveAssets(dir, dat, thai);
                }
            } catch (Exception e) {
                error = e.getMessage() == null ? "Could not prepare the selected file." : e.getMessage();
                Log.w(TAG, "Profile setup failed: " + e.getClass().getSimpleName());
            }
            final String failure = error;
            main.post(() -> {
                if (isFinishing() || isDestroyed()) return;
                working = false;
                refresh();
                if (failure != null) status(failure, true);
                else if (request == PICK_BPS) status("US extraction patch selected. Select the matching ROM.", false);
                else status((thai ? "TH" : "US") + " ready. Tap Play " + (thai ? "TH" : "US") + ".", false);
            });
        }, "profile-extract").start();
    }

    private byte[] stripCopierHeader(byte[] rom) {
        if (rom.length == 1048576 + 512 || rom.length == 2097152 + 512)
            return java.util.Arrays.copyOfRange(rom, 512, rom.length);
        return rom;
    }

    private void saveAssets(File dir, byte[] dat, boolean thai) throws IOException {
        AssetFileValidator.validateProfile(dat, thai);
        File out = new File(dir, ASSETS_DAT), tmp = new File(dir, ASSETS_DAT + ".tmp");
        try (FileOutputStream stream = new FileOutputStream(tmp)) {
            stream.write(dat);
            stream.getFD().sync();
        }
        // Atomic replacement without deleting the previous asset file on failure.
        if (!tmp.renameTo(out)) {
            tmp.delete();
            throw new IOException("Could not store game assets; the old profile was retained.");
        }
    }

    private byte[] readUri(Uri uri) throws IOException {
        InputStream in = getContentResolver().openInputStream(uri);
        if (in == null) {
            throw new IOException("couldn't open the selected file");
        }
        try {
            return readFully(in);
        } finally {
            in.close();
        }
    }

    private byte[] readAsset(String name) throws IOException {
        InputStream in = getAssets().open(name);
        try {
            return readFully(in);
        } finally {
            in.close();
        }
    }

    private static byte[] readFully(InputStream in) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(1 << 20);
        byte[] buf = new byte[16 * 1024];
        int n;
        while ((n = in.read(buf)) != -1) {
            if ((long) bos.size() + n > MAX_INPUT_SIZE)
                throw new IOException("Selected file is too large (16 MiB maximum).");
            bos.write(buf, 0, n);
        }
        return bos.toByteArray();
    }


    private void status(String value, boolean error) {
        statusView.setTextColor(error ? MenuStyle.ERROR : MenuStyle.GREEN);
        statusView.setText(value);
    }
}

