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
    private final Button[] selects = new Button[2], plays = new Button[2], imports = new Button[2];
    private final TextView[] descriptions = new TextView[2];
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
        return dat.isFile() && dat.length() > 1000;
    }

    private void launchGame(boolean thai) {
        if (working || !assetsReady(thai)) return;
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

    private TextView text(String value, int size, int color) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        view.setTextColor(color);
        return view;
    }

    private Button button(String value) {
        Button b = new Button(this);
        b.setText(value);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        return b;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(24), dp(18), dp(24), dp(18));
        root.setBackgroundColor(0xff101814);

        TextView title = text("Zelda LTTPHD2D", 26, Color.WHITE);
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        TextView subtitle = text("Ver 0.1 By นักป้ายยา", 14, 0xffb0c6b7);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        LinearLayout profiles = new LinearLayout(this);
        profiles.setOrientation(LinearLayout.VERTICAL);
        root.addView(profiles);
        for (int i = 0; i < 2; i++) {
            final boolean thai = i == 1;
            final int idx = i;
            LinearLayout panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(dp(14), dp(10), dp(14), dp(10));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setColor(0xff1b2922);
            bg.setCornerRadius(dp(12));
            panel.setBackground(bg);
            LinearLayout.LayoutParams panelParams = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            panelParams.topMargin = dp(10);
            profiles.addView(panel, panelParams);

            TextView label = text(thai ? "TH — ภาษาไทย (Minish Cap Link)" : "US — English", 18, Color.WHITE);
            label.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
            panel.addView(label);
            descriptions[i] = text("", 13, 0xffb7c5ba);
            panel.addView(descriptions[i]);

            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            panel.addView(row);
            selects[i] = button(thai ? "Select TH ROM" : "Select US ROM");
            selects[i].setOnClickListener(v -> confirmPick(thai, thai ? PICK_TH : PICK_US));
            row.addView(selects[i], new LinearLayout.LayoutParams(0, -2, 1));
            plays[i] = button(thai ? "Play TH" : "Play US");
            plays[i].setOnClickListener(v -> launchGame(thai));
            row.addView(plays[i], new LinearLayout.LayoutParams(0, -2, 1));
            imports[i] = button("Import .dat");
            imports[i].setOnClickListener(v -> confirmPick(thai, thai ? IMPORT_TH : IMPORT_US));
            panel.addView(imports[i], new LinearLayout.LayoutParams(-2, -2));
        }

        patchButton = button("Advanced: select US extraction patch (.bps)");
        patchButton.setOnClickListener(v -> pickFile(PICK_BPS));
        root.addView(patchButton);
        spinner = new ProgressBar(this);
        spinner.setVisibility(View.GONE);
        root.addView(spinner, new LinearLayout.LayoutParams(dp(30), dp(30)));
        statusView = text("Choose your own ROM once for each profile. Saves and settings are separate.", 14, 0xffb9f6ca);
        root.addView(statusView);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(root);
        setContentView(scroll);
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < 2; i++) {
            boolean thai = i == 1, ready = assetsReady(thai);
            descriptions[i].setText(ready ? "Ready to play · separate saves"
                    : thai ? "Choose the supported 2 MiB Thai ROM (.sfc/.smc)"
                    : "Choose the original USA 1 MiB ROM (.sfc/.smc)");
            selects[i].setText(ready ? (thai ? "Replace TH ROM" : "Replace US ROM")
                    : (thai ? "Select TH ROM" : "Select US ROM"));
            selects[i].setEnabled(!working);
            plays[i].setEnabled(!working && ready);
            imports[i].setEnabled(!working);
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
                    saveAssets(dir, dat);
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

    private void saveAssets(File dir, byte[] dat) throws IOException {
        AssetFileValidator.validate(dat);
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
        statusView.setTextColor(error ? 0xffffa49d : 0xffb9f6ca);
        statusView.setText(value);
    }
}
