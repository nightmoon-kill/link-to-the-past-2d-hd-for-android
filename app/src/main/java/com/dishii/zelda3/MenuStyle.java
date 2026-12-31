package com.dishii.zelda3;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;

/** Compact, controller-friendly styling shared by the profile and state menus. */
final class MenuStyle {
    static final int BG = 0xff101b17, PANEL = 0xff1c2a25, BORDER = 0xff36483e;
    static final int TEXT = 0xfff4f3e9, MUTED = 0xffaebdb5;
    static final int GOLD = 0xffe9c477, GREEN = 0xffa8d7a8, INK = 0xff17221b;
    static final int ERROR = 0xffffb0a3;
    private MenuStyle() {}
    static int dp(Context c, float n) {
        return Math.round(n * c.getResources().getDisplayMetrics().density);
    }
    static GradientDrawable panel(Context c, int color, int outline, float radius) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(dp(c, radius));
        if (outline != 0) bg.setStroke(dp(c, 1), outline);
        return bg;
    }
    static TextView text(Context c, String value, float size, int color, boolean strong) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(strong ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }
    static Button action(Context c, String value, boolean primary) {
        Button b = new Button(c);
        b.setText(value);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setIncludeFontPadding(false);
        b.setMinHeight(0); b.setMinimumHeight(0);
        b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        b.setStateListAnimator(null);
        b.setFocusable(true);
        b.setTextColor(new ColorStateList(
            new int[][] { new int[]{-android.R.attr.state_enabled}, new int[]{android.R.attr.state_focused}, new int[]{} },
            new int[] {0xff829087, INK, primary ? INK : TEXT}));
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled}, panel(c, 0xff26312c, 0xff34413a, 10));
        states.addState(new int[]{android.R.attr.state_focused}, panel(c, GOLD, 0xffffe7ae, 10));
        states.addState(new int[]{}, panel(c, primary ? GREEN : 0xff293a30, primary ? GREEN : 0xff455d4d, 10));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447e9a88), states, null));
        return b;
    }
}
