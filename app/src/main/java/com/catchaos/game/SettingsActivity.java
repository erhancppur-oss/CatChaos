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

        // owner voice: which voice and how lively
        col.addView(label(getString(R.string.set_voice_style)));
        col.addView(spinner(getResources().getStringArray(R.array.voice_styles), Prefs.voiceStyle(), pos -> {
            if (pos != Prefs.voiceStyle()) { Prefs.setVoiceStyle(pos); rebuildTestVoice(null); }
        }));
        col.addView(label(getString(R.string.set_voice_pick)));
        voiceSlot = new LinearLayout(this);
        voiceSlot.setOrientation(LinearLayout.VERTICAL);
        col.addView(voiceSlot);
        col.addView(Ui.button(this, getString(R.string.test_voice), R.drawable.btn_alt, v -> speakTest()));
        col.addView(Ui.button(this, getString(R.string.install_voice), R.drawable.btn_alt, v -> {
            try { startActivity(new Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)); } catch (Exception ignored) {}
        }));
        rebuildTestVoice(tv -> runOnUiThread(this::fillVoices));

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

    private LinearLayout voiceSlot;
    private int testLine;

    private void rebuildTestVoice(OwnerVoice.ReadyListener l) {
        if (testVoice != null) testVoice.shutdown();
        testVoice = new OwnerVoice(this, getResources().getConfiguration().getLocales().get(0), Prefs.ownerVoice(), Prefs.voiceStyle(), l);
    }

    private void fillVoices() {
        if (isFinishing() || testVoice == null) return;
        voiceSlot.removeAllViews();
        java.util.List<android.speech.tts.Voice> vs = testVoice.voices();
        String[] names = new String[vs.size() + 1];
        names[0] = getString(R.string.voice_auto);
        int sel = 0;
        for (int i = 0; i < vs.size(); i++) {
            android.speech.tts.Voice vo = vs.get(i);
            Boolean f = OwnerVoice.isFemale(vo);
            String g = f == null ? "" : (f ? " ♀" : " ♂");
            String country = vo.getLocale().getDisplayCountry(getResources().getConfiguration().getLocales().get(0));
            names[i + 1] = getString(R.string.voice_n, i + 1) + g + (country.isEmpty() ? "" : " (" + country + ")");
            if (vo.getName().equals(Prefs.ownerVoice())) sel = i + 1;
        }
        voiceSlot.addView(spinner(names, sel, pos -> {
            String name = pos == 0 ? "" : vs.get(pos - 1).getName();
            if (!name.equals(Prefs.ownerVoice())) {
                Prefs.setOwnerVoice(name);
                rebuildTestVoice(tv -> runOnUiThread(this::speakTest));
            }
        }));
    }

    private void speakTest() {
        if (testVoice == null || !testVoice.isReady()) return;
        String[] calm = getResources().getStringArray(R.array.say_innocent);
        String[] panic = getResources().getStringArray(R.array.say_panic);
        // alternate a calm line and a panicked one so both moods can be heard
        if (testLine++ % 2 == 0) testVoice.say(calm[0], false, 1f, 1f, true, 0f);
        else testVoice.say(panic[panic.length - 1], false, 1f, 1f, true, 1f);
        SoundBank.get(this).play(SoundBank.MEOW, 0.7f);
    }

    interface PosListener { void picked(int pos); }

    private Spinner spinner(String[] items, int sel, PosListener l) {
        Spinner sp = new Spinner(this);
        sp.setAdapter(Ui.spinnerAdapter(this, items));
        sp.setSelection(Math.max(0, Math.min(items.length - 1, sel)), false);
        sp.setBackgroundColor(0xFFFFFFFF);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) { l.picked(pos); }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        sp.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 48)));
        return sp;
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
