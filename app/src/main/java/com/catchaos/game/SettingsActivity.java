package com.catchaos.game;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.os.LocaleListCompat;

import com.catchaos.game.audio.AudioEngine;
import com.catchaos.game.audio.OwnerVoice;
import com.catchaos.game.audio.SoundBank;

public class SettingsActivity extends AppCompatActivity {
    private static final String[] LANG_TAGS = {"", "en", "tr", "es", "de", "fr", "pt"};
    private static final String[] LANG_NAMES = {"System", "English", "Türkçe", "Español", "Deutsch", "Français", "Português"};
    public static final String PRIVACY_URL = "https://erhancppur-oss.github.io/CatChaos/privacy.html";

    private OwnerVoice testVoice;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        FrameLayout root = new FrameLayout(this);
        ScrollView scroll = new ScrollView(this);
        LinearLayout col = Ui.panel(this);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        int m = Ui.dp(this, 16);
        plp.setMargins(m, Ui.dp(this, 24), m, Ui.dp(this, 24));
        scroll.addView(col, plp);
        root.addView(scroll);
        setContentView(root);
        Ui.padForSystemBars(scroll);

        col.addView(Ui.ink(this, getString(R.string.settings), 30));
        col.addView(toggle(getString(R.string.set_music), Prefs.music(), v -> { Prefs.setMusic(v); AudioEngine.get().setMusicOn(v); }));
        col.addView(toggle(getString(R.string.set_sfx), Prefs.sfx(), v -> { Prefs.setSfx(v); AudioEngine.get().setSfxOn(v); SoundBank.get(this).setSfxOn(v); }));
        col.addView(toggle(getString(R.string.set_voice), Prefs.voice(), Prefs::setVoice));
        col.addView(toggle(getString(R.string.set_bubbles), Prefs.bubbles(), Prefs::setBubbles));
        col.addView(toggle(getString(R.string.set_vibration), Prefs.vibration(), Prefs::setVibration));

        col.addView(label(getString(R.string.set_language)));
        Spinner sp = new Spinner(this);
        String[] names = LANG_NAMES.clone();
        names[0] = getString(R.string.lang_system);
        sp.setAdapter(Ui.spinnerAdapter(this, names));
        String cur = AppCompatDelegate.getApplicationLocales().toLanguageTags();
        int sel = 0;
        for (int i = 1; i < LANG_TAGS.length; i++) if (cur.startsWith(LANG_TAGS[i])) sel = i;
        sp.setSelection(sel, false);
        sp.setBackgroundColor(0xFFFFFFFF);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                AppCompatDelegate.setApplicationLocales(pos == 0 ? LocaleListCompat.getEmptyLocaleList()
                        : LocaleListCompat.forLanguageTags(LANG_TAGS[pos]));
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        col.addView(sp, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 48)));

        col.addView(Ui.button(this, getString(R.string.test_voice), R.drawable.btn_alt, v -> {
            if (testVoice == null) testVoice = new OwnerVoice(this, getResources().getConfiguration().getLocales().get(0));
            String[] lines = getResources().getStringArray(R.array.say_caught);
            v.postDelayed(() -> testVoice.say(lines[0], false, 0.95f, 1.05f, true), testVoice.isReady() ? 0 : 900);
            SoundBank.get(this).play(SoundBank.MEOW, 0.9f);
        }));
        col.addView(Ui.button(this, getString(R.string.install_voice), R.drawable.btn_alt, v -> {
            try { startActivity(new Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); } catch (Exception ignored) {}
        }));

        if (AdManager.privacyOptionsRequired()) {
            col.addView(Ui.button(this, getString(R.string.set_privacy_options), R.drawable.btn_alt, v -> AdManager.showPrivacyOptions(this)));
        }
        col.addView(Ui.button(this, getString(R.string.set_privacy_policy), R.drawable.btn_alt, v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))); } catch (Exception ignored) {}
        }));
        col.addView(Ui.button(this, getString(R.string.set_credits), R.drawable.btn_alt, v ->
                new AlertDialog.Builder(this).setTitle(R.string.set_credits).setMessage(R.string.credits_text).setPositiveButton(android.R.string.ok, null).show()));
        col.addView(Ui.button(this, getString(R.string.back), v -> finish()));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (testVoice != null) testVoice.shutdown();
    }

    private TextView label(String s) {
        TextView t = Ui.ink(this, s, 18);
        t.setGravity(android.view.Gravity.START);
        t.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
        return t;
    }

    interface BoolSetter { void set(boolean v); }

    private View toggle(String text, boolean value, BoolSetter setter) {
        SwitchCompat sw = new SwitchCompat(this);
        sw.setText(text);
        sw.setTextColor(Ui.INK);
        sw.setTypeface(Ui.bold());
        sw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        sw.setChecked(value);
        sw.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        sw.setOnCheckedChangeListener((bb, v) -> setter.set(v));
        sw.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return sw;
    }
}
