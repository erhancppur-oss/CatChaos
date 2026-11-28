package com.catchaos.game;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.catchaos.game.audio.AudioEngine;
import com.catchaos.game.audio.Sfx;

/** Helpers to build the cartoon UI in code. */
public final class Ui {
    public static final int INK = 0xFF5D2E0C;

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static Typeface bold() { return Typeface.create("sans-serif-black", Typeface.BOLD); }

    public static Button button(Context c, String text, View.OnClickListener l) { return button(c, text, R.drawable.btn_main, l); }

    public static Button button(Context c, String text, int bg, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setShadowLayer(4, 0, 3, 0xAA3E1A05);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
        b.setTypeface(bold());
        b.setBackgroundResource(bg);
        b.setStateListAnimator(null);
        b.setPadding(dp(c, 22), dp(c, 8), dp(c, 22), dp(c, 12));
        b.setOnClickListener(v -> {
            AudioEngine.get().play(Sfx.CLICK);
            v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(60)
                    .withEndAction(() -> v.animate().scaleX(1f).scaleY(1f).setDuration(90).start()).start();
            l.onClick(v);
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 270), ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 7);
        lp.bottomMargin = dp(c, 7);
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        b.setLayoutParams(lp);
        return b;
    }

    public static TextView title(Context c, String text, float sp) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(bold());
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(10, 0, 5, 0xCC3E1A05);
        return t;
    }

    public static TextView ink(Context c, String text, float sp) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextColor(INK);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTypeface(bold());
        t.setGravity(Gravity.CENTER);
        return t;
    }

    public static LinearLayout panel(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_HORIZONTAL);
        l.setBackgroundResource(R.drawable.panel);
        int p = dp(c, 22);
        l.setPadding(p, p, p, p);
        return l;
    }

    /** Keep content clear of the status bar, camera cut-out and navigation bar (edge-to-edge on Android 15+). */
    public static void padForSystemBars(View v) {
        final int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(v, (view, insets) -> {
            androidx.core.graphics.Insets i = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()
                    | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            view.setPadding(l + i.left, t + i.top, r + i.right, b + i.bottom);
            return insets;
        });
        androidx.core.view.ViewCompat.requestApplyInsets(v);
    }

    public static android.widget.ArrayAdapter<String> spinnerAdapter(Context c, String[] items) {
        return new android.widget.ArrayAdapter<String>(c, android.R.layout.simple_spinner_dropdown_item, items) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                View v = super.getView(pos, convert, parent);
                ((TextView) v).setTextColor(INK);
                return v;
            }
            @Override public View getDropDownView(int pos, View convert, ViewGroup parent) {
                View v = super.getDropDownView(pos, convert, parent);
                ((TextView) v).setTextColor(INK);
                v.setBackgroundColor(Color.WHITE);
                return v;
            }
        };
    }

    public static String worldName(Context c, int world) {
        String[] names = c.getResources().getStringArray(R.array.world_names);
        return names[Math.min(world, names.length - 1)];
    }

    public static String money(int v) { return "$" + String.format(java.util.Locale.US, "%,d", v); }

    private Ui() {}
}
