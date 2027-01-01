package com.dishii.zelda3;

import android.app.Dialog;
import android.graphics.Color;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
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
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Date;

/** Tiny touch-only tools above SDL's main surface. The companion screen is untouched. */
final class QuickControls {
    private static final int FIRST_SLOT = 2, SLOT_COUNT = 5;
    private static final class CheatSpec {
        final String label, code;
        final int group, section;
        CheatSpec(String label, String code, int group, int section) {
            this.label=label; this.code=code; this.group=group; this.section=section;
        }
    }
    private static final String[] CHEAT_SECTIONS = {
            "Health & resources", "Movement & world", "Items & abilities", "Pendants", "Equipment"
    };
    // Keep this order in sync with quick_cheats.h (the host test checks it).
    private static final CheatSpec[] CHEATS = {
            new CheatSpec("Full health · current capacity", "Adaptive", 1, 0), // QC_HEALTH_AUTO
            new CheatSpec("Unlimited magic", "7EF36E80", 0, 0), // QC_MAGIC
            new CheatSpec("999 rupees", "7EF360E7 + 7EF36103", 0, 0), // QC_RUPEES
            new CheatSpec("Unlimited bombs · current capacity", "Adaptive", 2, 0), // QC_BOMBS_AUTO
            new CheatSpec("Unlimited arrows · current capacity", "Adaptive", 3, 0), // QC_ARROWS_AUTO
            new CheatSpec("Unlimited dungeon keys (9)", "7EF36F09", 0, 0), // QC_KEYS
            new CheatSpec("Current health · 20 hearts", "7EF36DA0", 1, 0), // QC_HEALTH20
            new CheatSpec("Current health · 10 hearts", "7EF36D50", 1, 0), // QC_HEALTH10
            new CheatSpec("Always 50 bombs", "7EF34332", 2, 0), // QC_BOMBS50
            new CheatSpec("Always 70 arrows", "7EF37746", 3, 0), // QC_ARROWS70
            new CheatSpec("Ignore enemy contact damage", "7E037B01", 0, 1), // QC_NO_COLLISION
            new CheatSpec("Reset dungeon chest flags", "7E040300", 0, 1), // QC_RESTOCK
            new CheatSpec("Faster movement", "7E005E10", 0, 1), // QC_MOVE_FAST
            new CheatSpec("Three lit torches in dark rooms", "7E045A03", 0, 1), // QC_TORCHES
            new CheatSpec("Force Magic Cape mode (experimental)", "7E005501", 0, 1), // QC_CAPE_MODE
            new CheatSpec("Pegasus Boots", "7EF35501", 0, 2), // QC_BOOTS
            new CheatSpec("Cane of Somaria", "7EF35001", 0, 2), // QC_SOMARIA
            new CheatSpec("Cane of Byrna", "7EF35101", 0, 2), // QC_BYRNA
            new CheatSpec("Magic Cape", "7EF35201", 0, 2), // QC_CAPE
            new CheatSpec("Ice Rod", "7EF34601", 0, 2), // QC_ICE
            new CheatSpec("Fire Rod", "7EF34501", 0, 2), // QC_FIRE
            new CheatSpec("Hookshot", "7EF34201", 0, 2), // QC_HOOKSHOT
            new CheatSpec("Bow", "7EF34001", 4, 2), // QC_BOW
            new CheatSpec("Bombos Medallion", "7EF34701", 0, 2), // QC_BOMBOS
            new CheatSpec("Ether Medallion", "7EF34801", 0, 2), // QC_ETHER
            new CheatSpec("Quake Medallion", "7EF34901", 0, 2), // QC_QUAKE
            new CheatSpec("Power Glove", "7EF35401", 5, 2), // QC_GLOVE
            new CheatSpec("Zora’s Flippers", "7EF35601", 0, 2), // QC_FLIPPERS
            new CheatSpec("Moon Pearl", "7EF35701", 0, 2), // QC_PEARL
            new CheatSpec("Pendant of Wisdom", "7EF37401", 6, 3), // QC_WISDOM
            new CheatSpec("Pendant of Power", "7EF37402", 6, 3), // QC_POWER
            new CheatSpec("Pendant of Courage", "7EF37404", 6, 3), // QC_COURAGE
            new CheatSpec("All three pendants", "7EF37407", 6, 3), // QC_PENDANTS
            new CheatSpec("Titan’s Mitt", "7EF35402", 5, 2), // QC_MITT
            new CheatSpec("Bow + Silver Arrows", "7EF34004", 4, 2), // QC_SILVER
            new CheatSpec("Magic Mirror", "7EF35302", 0, 2), // QC_MIRROR
            new CheatSpec("Master Sword", "7EF35902", 7, 4), // QC_MASTER
            new CheatSpec("Tempered Sword", "7EF35903", 7, 4), // QC_TEMPERED
            new CheatSpec("Golden Sword", "7EF35904", 7, 4), // QC_GOLDEN
            new CheatSpec("Red Shield", "7EF35A02", 8, 4), // QC_RED_SHIELD
            new CheatSpec("Mirror Shield", "7EF35A03", 8, 4), // QC_MIRROR_SHIELD
            new CheatSpec("Blue Mail", "7EF35B01", 9, 4), // QC_BLUE_MAIL
            new CheatSpec("Red Mail", "7EF35B02", 9, 4), // QC_RED_MAIL
    };

    // JNI methods never run game logic or touch RAM on the Android UI thread.
    private static native boolean nativeReady();
    private static native boolean nativeIsTitleScreen();
    private static native int nativeSetSpeed(int speed);
    private static native int nativeGetSpeed();
    private static native long nativeGetCheats();
    private static native void nativeSetCheats(long mask);
    private static native boolean nativeRequestState(int slot, boolean save);
    private static native int nativeTakeStateResult();
    private static native int[] nativeTakeStateThumbnail();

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
        state.setAlpha(.46f); // leave the touch target unchanged
        speed = button("1×", android.R.drawable.ic_media_ff, "Cycle speed (1 to 4 times)", 44);
        speed.setOnClickListener(v -> {
            if (!ready()) return;
            int next = nativeGetSpeed() % 4 + 1;
            speed.setText(nativeSetSpeed(next) + "×");
        });
        cheat = button("Cheat", android.R.drawable.ic_menu_manage, "Cheat options", 49);
        cheat.setOnClickListener(v -> openCheats());
        cheat.setAlpha(.46f);

        RelativeLayout.LayoutParams lp = new RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT, RelativeLayout.LayoutParams.WRAP_CONTENT);
        lp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        lp.addRule(RelativeLayout.ALIGN_PARENT_END);
        lp.setMargins(dp(4), dp(4), dp(8), dp(8));
        parent.addView(strip, lp);
        strip.bringToFront();
        titleCredit = new TextView(activity);
        titleCredit.setText("Ver 0.6 By นักป้ายยา");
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

    private static File previewFile(File stateFile) {
        if (stateFile == null) return null;
        String name = stateFile.getName();
        return new File(stateFile.getParentFile(), name.substring(0, name.length() - 4) + ".png");
    }

    private Bitmap readPreview(File stateFile) {
        File image = previewFile(stateFile);
        if (!exists(stateFile) || image == null || !image.isFile()
                || image.lastModified() < stateFile.lastModified()) return null;
        // Old companion-screen PNGs work too. Bound decoding for imported files.
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(image.getAbsolutePath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0
                || options.outWidth > 4096 || options.outHeight > 4096) return null;
        options.inSampleSize = 1;
        while (options.outWidth / options.inSampleSize > 640
                || options.outHeight / options.inSampleSize > 640) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(image.getAbsolutePath(), options);
    }

    private boolean savePreview(int idx) {
        int[] frame = nativeTakeStateThumbnail();
        if (frame == null || frame.length < 3 || frame[0] < 1 || frame[0] > 480
                || frame[1] < 1 || frame[1] > 270 || frame.length != frame[0] * frame[1] + 2) return false;
        File stateFile = file(idx);
        File image = previewFile(stateFile);
        if (!exists(stateFile) || image == null) return false;
        File tmp = new File(image.getParentFile(), image.getName() + ".quick.tmp");
        Bitmap bitmap = null;
        try {
            bitmap = Bitmap.createBitmap(frame, 2, frame[0], frame[0], frame[1], Bitmap.Config.ARGB_8888);
            try (FileOutputStream out = new FileOutputStream(tmp)) {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException("PNG encoding failed");
                out.getFD().sync();
            }
            return tmp.renameTo(image);
        } catch (IOException | RuntimeException e) {
            android.util.Log.w("ZeldaQuickControls", "Cannot save state preview", e);
            return false;
        } finally {
            if (tmp.isFile()) tmp.delete();
            if (bitmap != null) bitmap.recycle();
        }
    }

    private View previewCard(File stateFile, boolean filled) {
        FrameLayout panel = new FrameLayout(activity);
        panel.setBackground(MenuStyle.panel(activity, 0xff111b17, MenuStyle.BORDER, 8));
        panel.setClipToOutline(true);
        Bitmap image = filled ? readPreview(stateFile) : null;
        if (image != null) {
            ImageView display = new ImageView(activity);
            display.setScaleType(ImageView.ScaleType.FIT_CENTER);
            display.setImageBitmap(image);
            display.setContentDescription("Saved game screenshot");
            panel.addView(display, new FrameLayout.LayoutParams(-1, -1));
        } else {
            TextView placeholder = MenuStyle.text(activity, filled ? "No preview" : "Empty", 11, MenuStyle.MUTED, false);
            placeholder.setGravity(Gravity.CENTER);
            panel.addView(placeholder, new FrameLayout.LayoutParams(-1,-1));
        }
        return panel;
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
        boolean compact = activity.getResources().getConfiguration().screenWidthDp < 480;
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
            row.addView(previewCard(f, filled), gap(dp(compact ? 80 : 132),
                    dp(compact ? 54 : 74), 0, 0, 10, 0));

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
            row.addView(save, gap(dp(compact ? 56 : 68), dp(40), 6, 0, 0, 0));
            Button load = MenuStyle.action(activity, "Load", true);
            load.setContentDescription("Load slot " + (idx + 1));
            load.setEnabled(filled);
            load.setOnClickListener(v -> {
                menu.dismiss();
                request(idx, false);
            });
            row.addView(load, gap(dp(compact ? 56 : 68), dp(40), 6, 0, 0, 0));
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
            w.setLayout(Math.min(dp(700), usableW), Math.min(dp(580), usableH));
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
            boolean previewSaved = !pendingSave || !success || savePreview(finished);
            state.setText("State");
            pendingSlot = -1;
            refreshSlots();
            toast(success ? (pendingSave ? "Saved slot " : "Loaded slot ") + (finished + 1)
                    + (previewSaved ? "" : " (preview unavailable)") : "State operation failed");
        }
    };

    private void openCheats() {
        if (!ready() || dialog != null) return;
        final long[] selected = { nativeGetCheats() };
        final CheckBox[] choices = new CheckBox[CHEATS.length];
        final boolean[] updating = { false };
        LinearLayout root=menuPanel();
        Dialog menu=createMenu(root);
        LinearLayout header=new LinearLayout(activity);
        header.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(header,gap(-1,-2,0,0,0,7));
        LinearLayout heading=new LinearLayout(activity);
        heading.setOrientation(LinearLayout.VERTICAL);
        header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        heading.addView(MenuStyle.text(activity,"Cheats",22,MenuStyle.TEXT,true));
        TextView count=MenuStyle.text(activity,Long.bitCount(selected[0])+" selected · "+CHEATS.length+" options",
                12,MenuStyle.MUTED,false);
        heading.addView(count,gap(-1,-2,0,4,0,0));
        Button close=MenuStyle.action(activity,"Cancel",false);
        close.setOnClickListener(v->menu.dismiss());
        header.addView(close,gap(dp(84),dp(38),8,0,0,0));
        TextView note=MenuStyle.text(activity,
                "Use with a backup. Item, chest and story changes may remain after disabling. Fixed hearts may exceed capacity; sword and Cape codes can cause glitches.",
                12,MenuStyle.GOLD,false);
        root.addView(note,gap(-1,-2,0,0,0,8));
        ScrollView scroll=new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(true);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout list=new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
        boolean wide=activity.getResources().getConfiguration().screenWidthDp>=590;
        for(int section=0;section<CHEAT_SECTIONS.length;section++) {
            list.addView(MenuStyle.text(activity,CHEAT_SECTIONS[section],15,MenuStyle.GREEN,true),
                    gap(-1,-2,2,section==0?0:10,0,4));
            LinearLayout row=null;
            int inRow=0;
            // Within each section, keep variants grouped in the same order.
            int[] order=section==0?new int[]{0,6,7,1,2,3,8,4,9,5}:
                    section==2?new int[]{15,22,34,21,19,20,16,17,18,23,24,25,26,33,27,28,35}:null;
            java.util.ArrayList<Integer> ids=new java.util.ArrayList<>();
            if(order!=null){for(int i:order)ids.add(i);}
            else for(int i=0;i<CHEATS.length;i++)if(CHEATS[i].section==section)ids.add(i);
            for(int idx:ids) {
                final int i=idx;
                CheatSpec spec=CHEATS[i];
                if(row==null||inRow==(wide?2:1)){
                    row=new LinearLayout(activity);list.addView(row,gap(-1,-2,0,0,0,5));inRow=0;
                }
                CheckBox box=new CheckBox(activity);
                box.setText(spec.label+"\n"+spec.code);
                box.setTextSize(TypedValue.COMPLEX_UNIT_SP,13);
                box.setTextColor(MenuStyle.TEXT);
                box.setButtonTintList(ColorStateList.valueOf(MenuStyle.GREEN));
                box.setMinHeight(dp(54));
                box.setPadding(dp(5),dp(6),dp(5),dp(6));
                box.setBackground(MenuStyle.panel(activity,MenuStyle.PANEL,MenuStyle.BORDER,9));
                box.setChecked((selected[0]&(1L<<i))!=0);
                box.setFocusable(true);
                choices[i]=box;
                box.setOnCheckedChangeListener((v,on)->{
                    if(updating[0])return;
                    updating[0]=true;
                    if(on){
                        if(spec.group!=0)for(int j=0;j<CHEATS.length;j++)
                            if(j!=i&&CHEATS[j].group==spec.group){
                                selected[0]&=~(1L<<j);
                                if(choices[j]!=null)choices[j].setChecked(false);
                            }
                        selected[0]|=1L<<i;
                    }else selected[0]&=~(1L<<i);
                    updating[0]=false;
                    count.setText(Long.bitCount(selected[0])+" selected · "+CHEATS.length+" options");
                });
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                if(inRow>0)lp.leftMargin=dp(6);
                row.addView(box,lp);inRow++;
            }
            if(wide&&row!=null&&inRow==1)row.addView(new View(activity),new LinearLayout.LayoutParams(0,1,1));
        }
        LinearLayout actions=new LinearLayout(activity);
        root.addView(actions,gap(-1,dp(44),0,9,0,0));
        Button clear=MenuStyle.action(activity,"Disable all",false);
        clear.setOnClickListener(v->{if(ready()){nativeSetCheats(0);cheat.setBackground(background(false));menu.dismiss();}});
        actions.addView(clear,new LinearLayout.LayoutParams(0,-1,1));
        Button apply=MenuStyle.action(activity,"Apply",true);
        apply.setOnClickListener(v->{if(ready()){nativeSetCheats(selected[0]);cheat.setBackground(background(selected[0]!=0));menu.dismiss();}});
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,-1,1);ap.leftMargin=dp(8);actions.addView(apply,ap);
        present(menu);
        Window w=menu.getWindow();
        if(w!=null)w.setLayout(Math.min(dp(780),activity.getResources().getDisplayMetrics().widthPixels-dp(24)),
                Math.min(dp(650),activity.getResources().getDisplayMetrics().heightPixels-dp(24)));
    }

    void close() {
        closed = true;
        handler.removeCallbacksAndMessages(null);
        if (dialog != null) dialog.dismiss();
        parent.removeView(strip);
        parent.removeView(titleCredit);
    }
}

