package com.catchaos.game;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.catchaos.game.audio.AudioEngine;
import com.catchaos.game.audio.Sfx;
import com.catchaos.game.engine.LevelSpec;

public class LevelSelectActivity extends AppCompatActivity {
    private static final int[] WORLD_COLORS = {0xFFE57373, 0xFF4DB6AC, 0xFF7986CB, 0xFF9575CD, 0xFF81C784, 0xFFA1887F, 0xFFF48FB1, 0xFFC62828};
    private LinearLayout list;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        FrameLayout root = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView title = Ui.title(this, getString(R.string.levels), 34);
        title.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
        col.addView(title);
        scroll = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 14);
        list.setPadding(pad, 0, pad, Ui.dp(this, 20));
        scroll.addView(list);
        col.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(Ui.button(this, getString(R.string.back), R.drawable.btn_alt, v -> finish()));
        FrameLayout banner = new FrameLayout(this);
        col.addView(banner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(col);
        setContentView(root);
        Ui.padForSystemBars(col);
        AdManager.loadBanner(this, banner);
    }

    @Override
    protected void onResume() {
        super.onResume();
        build();
    }

    private void build() {
        list.removeAllViews();
        int unlocked = Prefs.unlocked();
        int focusWorld = (Math.min(unlocked, LevelSpec.COUNT) - 1) / LevelSpec.PER_WORLD;
        String[] names = getResources().getStringArray(R.array.world_names);
        for (int w = 0; w < LevelSpec.WORLDS; w++) {
            int first = w * LevelSpec.PER_WORLD + 1;
            boolean open = unlocked >= first;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{open ? WORLD_COLORS[w] : 0xFF9E9E9E, open ? darker(WORLD_COLORS[w]) : 0xFF616161});
            bg.setCornerRadius(Ui.dp(this, 22));
            bg.setStroke(Ui.dp(this, 3), Ui.INK);
            card.setBackground(bg);
            int p = Ui.dp(this, 12);
            card.setPadding(p, p, p, p);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.topMargin = Ui.dp(this, 12);
            TextView head = Ui.title(this, (w + 1) + ". " + names[w] + (open ? "" : "  🔒"), 22);
            head.setGravity(Gravity.START);
            card.addView(head);
            TextView st = Ui.title(this, "★ " + Prefs.worldStars(w) + " / " + (LevelSpec.PER_WORLD * 3), 15);
            st.setGravity(Gravity.START);
            card.addView(st);
            GridLayout grid = new GridLayout(this);
            grid.setColumnCount(5);
            for (int i = 0; i < LevelSpec.PER_WORLD; i++) {
                int lvl = first + i;
                grid.addView(levelButton(lvl, lvl <= unlocked));
            }
            card.addView(grid);
            list.addView(card, clp);
            if (w == focusWorld) {
                final LinearLayout target = card;
                scroll.post(() -> scroll.smoothScrollTo(0, Math.max(0, target.getTop() - Ui.dp(this, 10))));
            }
        }
    }

    private static int darker(int c) {
        return Color.rgb((int) (Color.red(c) * 0.7f), (int) (Color.green(c) * 0.7f), (int) (Color.blue(c) * 0.7f));
    }

    private TextView levelButton(int lvl, boolean open) {
        TextView t = new TextView(this);
        int stars = Prefs.stars(lvl);
        boolean boss = (lvl - 1) % LevelSpec.PER_WORLD == LevelSpec.PER_WORLD - 1;
        String starTxt = stars == 0 ? "☆☆☆" : ("★★★".substring(0, stars) + "☆☆☆".substring(stars));
        t.setText(open ? (lvl + (boss ? " 👑" : "") + "\n" + starTxt) : "🔒\n" + lvl);
        t.setGravity(Gravity.CENTER);
        t.setTextColor(open ? Ui.INK : 0xFF757575);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(this, 14));
        bg.setColor(open ? (lvl == Prefs.unlocked() ? 0xFFFFF176 : 0xFFFFF8E1) : 0xFFE0E0E0);
        bg.setStroke(Ui.dp(this, 2), Ui.INK);
        t.setBackground(bg);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.height = Ui.dp(this, 62);
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        int m = Ui.dp(this, 4);
        lp.setMargins(m, m, m, m);
        t.setLayoutParams(lp);
        t.setOnClickListener(v -> {
            AudioEngine.get().play(Sfx.CLICK);
            if (!open) {
                Toast.makeText(this, R.string.level_locked, Toast.LENGTH_SHORT).show();
                return;
            }
            GameActivity.start(this, lvl);
        });
        return t;
    }
}
