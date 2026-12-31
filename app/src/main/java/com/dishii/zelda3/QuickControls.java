package com.dishii.zelda3;

import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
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
    private final TextView[] slots = new TextView[SLOT_COUNT];
    private final TextView speed, cheat;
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
        for (int i = 0; i < SLOT_COUNT; i++) {
            final int index = i;
            slots[i] = button(String.valueOf(i + 1), android.R.drawable.ic_menu_save,
                    "Save State " + (i + 1), 40);
            slots[i].setOnClickListener(v -> openSlot(index));
        }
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
        // Do not steal hardware controller or keyboard focus from SDL.
        refreshSlots();
    }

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
        File base = activity.getExternalFilesDir(null);
        return base == null ? null : new File(base, "saves/save" + (FIRST_SLOT + i) + ".sav");
    }

    private static boolean exists(File f) {
        return f != null && f.isFile() && f.length() > 32;
    }

    private void refreshSlots() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            boolean filled = exists(file(i));
            slots[i].setBackground(background(filled));
            slots[i].setContentDescription("Save State " + (i + 1) + (filled ? ", saved" : ", empty"));
        }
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

    private void openSlot(int idx) {
        if (!ready() || dialog != null) return;
        if (pendingSlot >= 0) {
            toast("Previous state operation is waiting");
            return;
        }
        final File f = file(idx);
        final boolean filled = exists(f);
        String stamp = filled
                ? DateFormat.getDateFormat(activity).format(new Date(f.lastModified())) + "  "
                    + DateFormat.getTimeFormat(activity).format(new Date(f.lastModified()))
                : "Empty slot";
        AlertDialog menu = new AlertDialog.Builder(activity)
                .setTitle("Save State " + (idx + 1))
                .setMessage(stamp)
                .setPositiveButton(filled ? "Overwrite" : "Save", (d, w) -> {
                    if (!filled) request(idx, true);
                    else confirmOverwrite(idx);
                })
                .setNeutralButton("Load", (d, w) -> request(idx, false))
                .setNegativeButton("Cancel", null)
                .create();
        present(menu);
        menu.getButton(AlertDialog.BUTTON_NEUTRAL).setEnabled(filled);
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
        slots[idx].setText("…");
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
            slots[finished].setText(String.valueOf(finished + 1));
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
    }
}
