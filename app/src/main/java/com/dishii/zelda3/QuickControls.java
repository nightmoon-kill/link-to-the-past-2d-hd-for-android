package com.dishii.zelda3;

import android.app.AlertDialog;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.Date;

/** Tiny touch-only tools above SDL's main surface. The companion screen is untouched. */
final class QuickControls {
    private static final int FIRST_SLOT = 2, SLOT_COUNT = 5;
    private static final String[] CHEATS = {
            "Full health (current heart capacity)",
            "Unlimited magic",
            "999 rupees",
            "Unlimited bombs (current capacity)",
            "Unlimited arrows (current capacity)",
            "Unlimited small keys (dungeons)"
    };

    // JNI methods never run game logic or touch RAM on the Android UI thread.
    private static native boolean nativeReady();
    private static native boolean nativeIsTitleScreen();
    private static native int nativeSetSpeed(int speed);
    private static native int nativeGetSpeed();
    private static native int nativeGetCheats();
    private static native void nativeSetCheats(int mask);
    private static native boolean nativeRequestState(int slot, boolean save);
    private static native int nativeTakeStateResult();

    private final MainActivity activity;
    private final RelativeLayout parent;
    private final LinearLayout strip;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView state, speed, cheat, titleCredit;
    private AlertDialog dialog;
    private boolean closed;
    private int pendingSlot = -1;
    private boolean pendingSave;
    private int polls;

    QuickControls(MainActivity activity, RelativeLayout parent) {
        this.activity = activity;
        this.parent = parent;
        strip = new LinearLayout(activity);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setFocusable(false);
        strip.setClickable(false);
        state = button("State", android.R.drawable.ic_menu_save, "Save State, 5 slots", 49);
        state.setOnClickListener(v -> openStatePicker());
        speed = button("1×", android.R.drawable.ic_media_ff, "Cycle speed (1 to 4 times)", 44);
        speed.setOnClickListener(v -> {
            if (!ready()) return;
            int next = nativeGetSpeed() % 4 + 1;
            speed.setText(nativeSetSpeed(next) + "×");
        });
        cheat = button("Cheat", android.R.drawable.ic_menu_manage, "Cheat options", 49);
        cheat.setOnClickListener(v -> openCheats());

        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
        lp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        lp.addRule(RelativeLayout.ALIGN_PARENT_END);
        lp.setMargins(dp(4), dp(4), dp(8), dp(8));
        parent.addView(strip, lp);
        strip.bringToFront();
        titleCredit = new TextView(activity);
        titleCredit.setText("Ver 0.1 By นักป้ายยา");
        titleCredit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        titleCredit.setTextColor(0xebffffff);
        titleCredit.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        titleCredit.setShadowLayer(dp(2), 0, dp(1), 0xf0000000);
        titleCredit.setFocusable(false);
        titleCredit.setClickable(false);
        titleCredit.setVisibility(View.GONE);
        RelativeLayout.LayoutParams creditLp = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
        creditLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        creditLp.addRule(RelativeLayout.ALIGN_PARENT_START);
        creditLp.setMargins(dp(12), 0, 0, dp(12));
        parent.addView(titleCredit, creditLp);
        titleCredit.bringToFront();
        handler.post(titlePoll);
        // Do not steal hardware controller or keyboard focus from SDL.
        refreshSlots();
    }

    private final Runnable titlePoll = new Runnable() {
        @Override public void run() {
            if (closed) return;
            boolean show = false;
            try { show = nativeIsTitleScreen(); } catch (UnsatisfiedLinkError ignored) {}
            titleCredit.setVisibility(show ? View.VISIBLE : View.GONE);
            handler.postDelayed(this, 200);
        }
    };

    private int dp(float n) {
        return Math.round(n * activity.getResources().getDisplayMetrics().density);
    }

    private TextView button(String label, int iconRes, String description, int width) {
        TextView b = new TextView(activity);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setGravity(Gravity.CENTER);
        b.setTextColor(0xcaffffff);
        b.setContentDescription(description);
        b.setIncludeFontPadding(false);
        b.setFocusable(false);
        b.setFocusableInTouchMode(false);
        b.setClickable(true);
        b.setPadding(dp(1), dp(3), dp(1), dp(2));
        Drawable icon = activity.getDrawable(iconRes);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(0xbfffffff);
            icon.setBounds(0, 0, dp(17), dp(17));
            b.setCompoundDrawables(null, icon, null, null);
        }
        b.setCompoundDrawablePadding(dp(1));
        b.setBackground(background(false));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(width), dp(42));
        lp.setMarginStart(dp(2));
        strip.addView(b, lp);
        return b;
    }

    private GradientDrawable background(boolean marked) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(marked ? 0x593a6d53 : 0x47000000);
        d.setCornerRadius(dp(9));
        d.setStroke(dp(1), marked ? 0x688fdfaf : 0x38ffffff);
        return d;
    }

    private File file(int i) {
        File base = ProfileStorage.activeDirectory(activity);
        return base == null ? null : new File(base, "saves/save" + (FIRST_SLOT + i) + ".sav");
    }

    private static boolean exists(File f) {
        return f != null && f.isFile() && f.length() > 32;
    }

    private void refreshSlots() {
        boolean filled = false;
        for (int i = 0; i < SLOT_COUNT; i++) filled |= exists(file(i));
        state.setBackground(background(filled));
        state.setContentDescription("Save State, 5 slots" + (filled ? ", saved states available" : ""));
    }

    private boolean ready() {
        if (closed || activity.isFinishing()) return false;
        try {
            if (nativeReady()) return true;
        } catch (UnsatisfiedLinkError ignored) {
            toast("Quick Controls native module unavailable");
            return false;
        }
        toast("Game is still starting");
        return false;
    }

    private void toast(String message) {
        if (!closed) Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }

    private void present(AlertDialog next) {
        dialog = next;
        next.setOnDismissListener(d -> {
            if (dialog == next) dialog = null;
            refreshSlots();
        });
        next.show();
    }

    private void openStatePicker() {
        if (!ready() || dialog != null) return;
        if (pendingSlot >= 0) {
            toast("Previous state operation is waiting");
            return;
        }
        // One small HUD icon opens a single scrollable list of all five states.
        // Every row exposes Save and Load directly, with Load disabled when empty.
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(dp(16), dp(4), dp(12), dp(4));
        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(false);
        scroll.addView(list, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        AlertDialog menu = new AlertDialog.Builder(activity)
                .setTitle("Save States")
                .setView(scroll)
                .setNegativeButton("Close", null)
                .create();
        for (int i = 0; i < SLOT_COUNT; i++) {
            final int idx = i;
            File f = file(idx);
            boolean filled = exists(f);
            String stamp = filled
                    ? DateFormat.getDateFormat(activity).format(new Date(f.lastModified())) + "  "
                        + DateFormat.getTimeFormat(activity).format(new Date(f.lastModified()))
                    : "Empty slot";
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, dp(3), 0, dp(3));
            TextView label = new TextView(activity);
            label.setText("Slot " + (idx + 1) + "\n" + stamp);
            label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            label.setPadding(0, dp(4), dp(6), dp(4));
            row.addView(label, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button save = new Button(activity);
            save.setText("Save");
            save.setAllCaps(false);
            save.setContentDescription("Save slot " + (idx + 1));
            save.setMinWidth(dp(64));
            save.setMinimumWidth(dp(64));
            save.setOnClickListener(v -> {
                menu.dismiss();
                if (exists(file(idx))) confirmOverwrite(idx);
                else request(idx, true);
            });
            row.addView(save, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            Button load = new Button(activity);
            load.setText("Load");
            load.setAllCaps(false);
            load.setContentDescription("Load slot " + (idx + 1));
            load.setMinWidth(dp(64));
            load.setMinimumWidth(dp(64));
            load.setEnabled(filled);
            load.setOnClickListener(v -> {
                menu.dismiss();
                request(idx, false);
            });
            row.addView(load, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            list.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        present(menu);
    }

    private void confirmOverwrite(int idx) {
        // The first dialog dismisses automatically after the button click.
        // Post the second one so focus and dialog lifecycle don't overlap.
        handler.post(() -> {
            if (closed || activity.isFinishing()) return;
            AlertDialog confirm = new AlertDialog.Builder(activity)
                    .setTitle("Overwrite State " + (idx + 1) + "?")
                    .setMessage("Replace the existing state in this slot.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Overwrite", (d, w) -> request(idx, true))
                    .create();
            present(confirm);
        });
    }

    private void request(int idx, boolean save) {
        if (!ready() || pendingSlot >= 0) return;
        if (!save && !exists(file(idx))) {
            toast("This slot is empty");
            return;
        }
        if (!nativeRequestState(FIRST_SLOT + idx, save)) {
            toast("State operation busy; try again");
            return;
        }
        pendingSlot = idx;
        pendingSave = save;
        polls = 0;
        state.setText("…");
        handler.postDelayed(poll, 150);
    }

    private final Runnable poll = new Runnable() {
        @Override public void run() {
            if (closed || pendingSlot < 0) return;
            int result = nativeTakeStateResult();
            if (result == 0) {
                if (++polls == 40) toast("Waiting for the game to resume");
                handler.postDelayed(this, 150);
                return;
            }
            boolean success = result == (pendingSave ? 1 : 2);
            int finished = pendingSlot;
            state.setText("State");
            pendingSlot = -1;
            refreshSlots();
            toast(success ? (pendingSave ? "Saved slot " : "Loaded slot ") + (finished + 1)
                    : "State operation failed");
        }
    };

    private void openCheats() {
        if (!ready() || dialog != null) return;
        int mask = nativeGetCheats();
        boolean[] selected = new boolean[CHEATS.length];
        for (int i = 0; i < selected.length; i++) selected[i] = (mask & (1 << i)) != 0;
        AlertDialog menu = new AlertDialog.Builder(activity)
                .setTitle("Cheats")
                .setMultiChoiceItems(CHEATS, selected, (d, which, checked) -> selected[which] = checked)
                .setPositiveButton("Apply", (d, w) -> {
                    int value = 0;
                    for (int i = 0; i < selected.length; i++) if (selected[i]) value |= 1 << i;
                    if (ready()) {
                        nativeSetCheats(value);
                        cheat.setBackground(background(value != 0));
                    }
                })
                .setNeutralButton("Disable all", (d, w) -> {
                    if (ready()) {
                        nativeSetCheats(0);
                        cheat.setBackground(background(false));
                    }
                })
                .setNegativeButton("Cancel", null)
                .create();
        present(menu);
    }

    void close() {
        closed = true;
        handler.removeCallbacksAndMessages(null);
        if (dialog != null) dialog.dismiss();
        parent.removeView(strip);
        parent.removeView(titleCredit);
    }
}
