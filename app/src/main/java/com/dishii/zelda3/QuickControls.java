package com.dishii.zelda3;

import android.app.AlertDialog;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Window;
import android.text.TextUtils;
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
    private Dialog dialog;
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
        titleCredit.setText("Ver 0.5 By นักป้ายยา");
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

    private void present(Dialog next) {
        dialog = next;
        next.setOnDismissListener(d -> {
            if (dialog == next) dialog = null;
            refreshSlots();
        });
        next.show();
    }

    private LinearLayout.LayoutParams gap(int width, int height, int left, int top, int right, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(width, height);
        p.setMargins(dp(left), dp(top), dp(right), dp(bottom));
        return p;
    }

    private Dialog createMenu(LinearLayout root) {
        Dialog menu = new Dialog(activity);
        menu.requestWindowFeature(Window.FEATURE_NO_TITLE);
        menu.setContentView(root);
        menu.setCanceledOnTouchOutside(true);
        Window w = menu.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            w.setDimAmount(.72f);
        }
        return menu;
    }

    private LinearLayout menuPanel() {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(14), dp(16), dp(14));
        root.setBackground(MenuStyle.panel(activity, MenuStyle.BG, MenuStyle.BORDER, 20));
        return root;
    }

    private void openStatePicker() {
        if (!ready() || dialog != null) return;
        if (pendingSlot >= 0) {
            toast("Previous state operation is waiting");
            return;
        }
        LinearLayout root = menuPanel();
        Dialog menu = createMenu(root);
        LinearLayout header = new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header, gap(-1, -2, 0, 0, 0, 10));
        LinearLayout heading = new LinearLayout(activity);
        heading.setOrientation(LinearLayout.VERTICAL);
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        heading.addView(MenuStyle.text(activity, "Save States", 22, MenuStyle.TEXT, true));
        int count = 0;
        for (int i = 0; i < SLOT_COUNT; i++) if (exists(file(i))) count++;
        TextView sub = MenuStyle.text(activity, count + " / " + SLOT_COUNT + " slots used", 12, MenuStyle.MUTED, false);
        heading.addView(sub, gap(-1, -2, 0, 5, 0, 0));
        Button close = MenuStyle.action(activity, "Close", false);
        close.setOnClickListener(v -> menu.dismiss());
        header.addView(close, gap(dp(76), dp(37), 8, 0, 0, 0));

        ScrollView scroll = new ScrollView(activity);
        scroll.setClipToPadding(false);
        scroll.setFillViewport(false);
        scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list, new ScrollView.LayoutParams(-1, -2));
        Button focus = null;
        for (int i = 0; i < SLOT_COUNT; i++) {
            final int idx = i;
            File f = file(idx);
            boolean filled = exists(f);
            String stamp = filled ? DateFormat.getDateFormat(activity).format(new Date(f.lastModified())) + " · "
                    + DateFormat.getTimeFormat(activity).format(new Date(f.lastModified())) : "Empty slot";
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(9), dp(7), dp(9), dp(7));
            row.setBackground(MenuStyle.panel(activity, MenuStyle.PANEL, MenuStyle.BORDER, 13));
            list.addView(row, gap(-1, -2, 0, 0, 0, 6));
            TextView number = MenuStyle.text(activity, String.format(java.util.Locale.ROOT, "%02d", idx + 1),
                    19, filled ? MenuStyle.GREEN : MenuStyle.MUTED, true);
            number.setGravity(Gravity.CENTER);
            number.setBackground(MenuStyle.panel(activity, filled ? 0xff284437 : 0xff26312c, 0, 10));
            row.addView(number, gap(dp(44), dp(44), 0, 0, 10, 0));

            LinearLayout label = new LinearLayout(activity);
            label.setOrientation(LinearLayout.VERTICAL);
            label.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
            TextView title = MenuStyle.text(activity, "Slot " + (idx + 1), 15, MenuStyle.TEXT, true);
            title.setSingleLine(true);
            label.addView(title);
            TextView time = MenuStyle.text(activity, stamp, 11, filled ? MenuStyle.MUTED : 0xff8b9b90, false);
            time.setMaxLines(2);
            time.setEllipsize(TextUtils.TruncateAt.END);
            label.addView(time, gap(-1, -2, 0, 5, 0, 0));

            Button save = MenuStyle.action(activity, "Save", false);
            save.setContentDescription("Save slot " + (idx + 1));
            save.setOnClickListener(v -> {
                menu.dismiss();
                if (exists(file(idx))) confirmOverwrite(idx);
                else request(idx, true);
            });
            row.addView(save, gap(dp(68), dp(40), 8, 0, 0, 0));
            Button load = MenuStyle.action(activity, "Load", true);
            load.setContentDescription("Load slot " + (idx + 1));
            load.setEnabled(filled);
            load.setOnClickListener(v -> {
                menu.dismiss();
                request(idx, false);
            });
            row.addView(load, gap(dp(68), dp(40), 6, 0, 0, 0));
            if (focus == null) focus = save;
        }
        TextView note = MenuStyle.text(activity, "Saving over an occupied slot requires confirmation.",
                11, MenuStyle.MUTED, false);
        root.addView(note, gap(-1, -2, 2, 6, 0, 0));
        present(menu);
        Window w = menu.getWindow();
        if (w != null) {
            int usableW = activity.getResources().getDisplayMetrics().widthPixels - dp(24);
            int usableH = activity.getResources().getDisplayMetrics().heightPixels - dp(24);
            w.setLayout(Math.min(dp(630), usableW), Math.min(dp(422), usableH));
        }
        if (focus != null) focus.requestFocus();
    }

    private void confirmOverwrite(int idx) {
        handler.post(() -> {
            if (closed || activity.isFinishing()) return;
            LinearLayout root = menuPanel();
            Dialog confirm = createMenu(root);
            root.addView(MenuStyle.text(activity, "Overwrite slot " + (idx + 1) + "?", 21, MenuStyle.TEXT, true));
            root.addView(MenuStyle.text(activity, "The existing state in this slot will be replaced.",
                    14, MenuStyle.MUTED, false), gap(-1, -2, 0, 10, 0, 17));
            LinearLayout row = new LinearLayout(activity);
            row.setGravity(Gravity.END);
            root.addView(row);
            Button cancel = MenuStyle.action(activity, "Cancel", false);
            cancel.setOnClickListener(v -> confirm.dismiss());
            row.addView(cancel, gap(dp(110), dp(43), 0, 0, 8, 0));
            Button overwrite = MenuStyle.action(activity, "Overwrite", true);
            overwrite.setOnClickListener(v -> {
                confirm.dismiss();
                request(idx, true);
            });
            row.addView(overwrite, gap(dp(116), dp(43), 0, 0, 0, 0));
            present(confirm);
            Window w = confirm.getWindow();
            if (w != null) w.setLayout(Math.min(dp(412),
                    activity.getResources().getDisplayMetrics().widthPixels - dp(24)), -2);
            cancel.requestFocus();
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

