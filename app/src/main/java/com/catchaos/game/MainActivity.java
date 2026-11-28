package com.catchaos.game;

import android.content.Intent;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.catchaos.game.audio.AudioEngine;
import com.catchaos.game.audio.MusicStyle;
import com.catchaos.game.engine.Breed;
import com.catchaos.game.engine.Hat;
import com.catchaos.game.engine.LevelSpec;
import com.catchaos.game.view.GameView;

public class MainActivity extends AppCompatActivity {
    private TextView info;
    private GameView demo;
    private int demoCat = -1, demoHat = -1;
    private FrameLayout root;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        root = new FrameLayout(this);

        demo = new GameView(this);
        root.addView(demo, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        // darken the top so the title reads well
        View shade = new View(this);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xCC3E1A05, 0x553E1A05, 0x00000000, 0x00000000, 0x883E1A05});
        shade.setBackground(g);
        root.addView(shade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(0, Ui.dp(this, 36), 0, 0);

        TextView title = Ui.title(this, getString(R.string.app_name), 60);
        title.getPaint().setShader(new LinearGradient(0, 0, 0, Ui.dp(this, 70), 0xFFFFF176, 0xFFFF8F00, Shader.TileMode.CLAMP));
        title.setRotation(-3f);
        col.addView(title);
        TextView sub = Ui.title(this, getString(R.string.tagline), 17);
        sub.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
        col.addView(sub);
        info = Ui.title(this, "", 17);
        info.setPadding(0, Ui.dp(this, 8), 0, 0);
        col.addView(info);
        title.animate().scaleX(1.04f).scaleY(1.04f).setDuration(900).withEndAction(new Runnable() {
            boolean up = true;
            @Override public void run() {
                up = !up;
                title.animate().scaleX(up ? 1.04f : 1f).scaleY(up ? 1.04f : 1f).setDuration(900).withEndAction(this).start();
            }
        }).start();

        View spacer = new View(this);
        col.addView(spacer, new LinearLayout.LayoutParams(1, 0, 1f));

        col.addView(Ui.button(this, getString(R.string.play), v -> {
            int lvl = Math.min(Prefs.unlocked(), LevelSpec.COUNT);
            GameActivity.start(this, lvl);
        }));
        col.addView(Ui.button(this, getString(R.string.levels), R.drawable.btn_alt, v -> startActivity(new Intent(this, LevelSelectActivity.class))));
        col.addView(Ui.button(this, getString(R.string.shop), R.drawable.btn_alt, v -> startActivity(new Intent(this, ShopActivity.class))));
        col.addView(Ui.button(this, getString(R.string.settings), R.drawable.btn_alt, v -> startActivity(new Intent(this, SettingsActivity.class))));
        View bottom = new View(this);
        col.addView(bottom, new LinearLayout.LayoutParams(1, Ui.dp(this, 70)));

        root.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        FrameLayout banner = new FrameLayout(this);
        root.addView(banner, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        setContentView(root);
        Ui.padForSystemBars(col);
        Ui.padForSystemBars(banner);

        AdManager.gatherConsent(this);
        AdManager.loadBanner(this, banner);
    }

    @Override
    protected void onResume() {
        super.onResume();
        AudioEngine.get().playMusic(MusicStyle.MENU);
        info.setText("★ " + Prefs.totalStars() + " / " + (LevelSpec.COUNT * 3) + "     🐟 " + Prefs.fish());
        if (demoCat != Prefs.cat() || demoHat != Prefs.hat()) {
            demoCat = Prefs.cat();
            demoHat = Prefs.hat();
            synchronized (demo) { demo.setDemo(Breed.of(demoCat), Hat.of(demoHat)); }
        }
        demo.setPaused(false);
    }

    @Override
    protected void onPause() {
        super.onPause();
        demo.setPaused(true);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        demo.release();
    }
}
