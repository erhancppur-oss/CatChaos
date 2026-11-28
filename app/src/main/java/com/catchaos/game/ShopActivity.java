package com.catchaos.game;

import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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
import com.catchaos.game.audio.SoundBank;
import com.catchaos.game.engine.Breed;
import com.catchaos.game.engine.Hat;
import com.catchaos.game.view.CatPreview;

public class ShopActivity extends AppCompatActivity {
    private static final long FREE_FISH_GAP = 5 * 60 * 1000L;
    private TextView balance;
    private GridLayout grid;
    private boolean hatsTab;
    private android.widget.Button freeBtn, tabCats, tabHats;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView title = Ui.title(this, getString(R.string.shop), 34);
        title.setPadding(0, Ui.dp(this, 10), 0, 0);
        col.addView(title);
        balance = Ui.title(this, "", 24);
        col.addView(balance);
        freeBtn = Ui.button(this, getString(R.string.free_fish), R.drawable.btn_ad, v -> freeFish());
        col.addView(freeBtn);
        LinearLayout tabs = new LinearLayout(this);
        tabs.setGravity(Gravity.CENTER);
        tabCats = Ui.button(this, getString(R.string.shop_cats), v -> { hatsTab = false; build(); });
        tabHats = Ui.button(this, getString(R.string.shop_hats), R.drawable.btn_alt, v -> { hatsTab = true; build(); });
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMargins(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        tabs.addView(tabCats, tlp);
        tabs.addView(tabHats, new LinearLayout.LayoutParams(tlp));
        col.addView(tabs, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ScrollView sc = new ScrollView(this);
        grid = new GridLayout(this);
        grid.setColumnCount(2);
        int p = Ui.dp(this, 10);
        grid.setPadding(p, p, p, p);
        sc.addView(grid);
        col.addView(sc, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        col.addView(Ui.button(this, getString(R.string.back), R.drawable.btn_alt, v -> finish()));
        FrameLayout banner = new FrameLayout(this);
        col.addView(banner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(col);
        Ui.padForSystemBars(col);
        AdManager.loadBanner(this, banner);
        build();
    }

    private void refreshTop() {
        balance.setText("🐟 " + Prefs.fish());
        long wait = FREE_FISH_GAP - (System.currentTimeMillis() - Prefs.lastFreeFish());
        if (wait > 0) {
            freeBtn.setText(getString(R.string.free_fish_wait, (int) Math.ceil(wait / 60000.0)));
            freeBtn.setAlpha(0.6f);
        } else {
            freeBtn.setText(getString(R.string.free_fish));
            freeBtn.setAlpha(1f);
        }
        tabCats.setBackgroundResource(hatsTab ? R.drawable.btn_alt : R.drawable.btn_main);
        tabHats.setBackgroundResource(hatsTab ? R.drawable.btn_main : R.drawable.btn_alt);
    }

    private void freeFish() {
        if (System.currentTimeMillis() - Prefs.lastFreeFish() < FREE_FISH_GAP) return;
        if (!AdManager.rewardedReady()) {
            Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show();
            return;
        }
        AdManager.showRewarded(this, () -> {
            Prefs.addFish(100);
            Prefs.setLastFreeFish(System.currentTimeMillis());
            AudioEngine.get().play(Sfx.CASH, 1f);
            build();
        }, () -> {});
    }

    private void build() {
        refreshTop();
        grid.removeAllViews();
        if (!hatsTab) {
            String[] names = getResources().getStringArray(R.array.cat_names);
            String[] desc = getResources().getStringArray(R.array.cat_desc);
            for (Breed br : Breed.values()) {
                int i = br.ordinal();
                boolean owned = Prefs.ownsCat(i), sel = Prefs.cat() == i;
                grid.addView(card(br, Hat.of(Prefs.hat()), names[i], desc[i], br.price, owned, sel, () -> {
                    if (owned) { Prefs.setCat(i); SoundBank.get(this).play(SoundBank.MEOW, 0.9f); build(); }
                    else buy(br.price, () -> { Prefs.buyCat(i); Prefs.setCat(i); });
                }));
            }
        } else {
            String[] names = getResources().getStringArray(R.array.hat_names);
            for (Hat h : Hat.values()) {
                int i = h.ordinal();
                boolean owned = Prefs.ownsHat(i), sel = Prefs.hat() == i;
                grid.addView(card(Breed.of(Prefs.cat()), h, names[i], "", h.price, owned, sel, () -> {
                    if (owned) { Prefs.setHat(i); AudioEngine.get().play(Sfx.STAR, 0.8f); build(); }
                    else buy(h.price, () -> { Prefs.buyHat(i); Prefs.setHat(i); });
                }));
            }
        }
    }

    private void buy(int price, Runnable onBought) {
        if (Prefs.spend(price)) {
            onBought.run();
            AudioEngine.get().play(Sfx.CASH, 1f);
            SoundBank.get(this).play(SoundBank.MEOW_CUTE, 0.9f);
            build();
        } else {
            Toast.makeText(this, R.string.not_enough, Toast.LENGTH_SHORT).show();
        }
    }

    private LinearLayout card(Breed br, Hat hat, String name, String desc, int price, boolean owned, boolean selected, Runnable click) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{selected ? 0xFFFFF59D : 0xFFFFF8E1, selected ? 0xFFFFCA28 : 0xFFFFE0B2});
        bg.setCornerRadius(Ui.dp(this, 20));
        bg.setStroke(Ui.dp(this, selected ? 4 : 2), Ui.INK);
        card.setBackground(bg);
        int p = Ui.dp(this, 8);
        card.setPadding(p, p, p, p);
        CatPreview pv = new CatPreview(this);
        pv.set(br, hat, !owned);
        card.addView(pv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 130)));
        card.addView(Ui.ink(this, name, 17));
        if (!desc.isEmpty()) {
            TextView d = Ui.ink(this, desc, 12);
            d.setTypeface(null);
            card.addView(d);
        }
        TextView status = Ui.ink(this, selected ? getString(R.string.selected) : (owned ? getString(R.string.owned) : "🐟 " + price), 16);
        status.setTextColor(selected ? 0xFF2E7D32 : (owned ? 0xFF00897B : (Prefs.fish() >= price ? 0xFFE65100 : 0xFF9E9E9E)));
        card.addView(status);
        card.setOnClickListener(v -> {
            AudioEngine.get().play(Sfx.CLICK);
            click.run();
        });
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        int m = Ui.dp(this, 6);
        lp.setMargins(m, m, m, m);
        card.setLayoutParams(lp);
        return card;
    }
}
