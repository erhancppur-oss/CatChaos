package com.catchaos.game;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Bundle;
import android.widget.TextView;

import com.catchaos.game.engine.Breed;
import com.catchaos.game.engine.Hat;
import com.catchaos.game.engine.ItemType;
import com.catchaos.game.view.CatPainter;
import com.catchaos.game.view.Gfx;
import com.catchaos.game.view.ItemPainter;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Debug-only tool: renders the app icon (launcher layers for every density + 512px store icon)
 * and the 1024x500 feature graphic with the game's own painters, into the app's files dir.
 */
public class IconExportActivity extends Activity {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final CatPainter cat = new CatPainter();
    private final ItemPainter items = new ItemPainter();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        File dir = new File(getFilesDir(), "icons");
        dir.mkdirs();
        StringBuilder log = new StringBuilder();
        try {
            save(full(512, false), new File(dir, "store-icon-512.png"));
            save(feature(), new File(dir, "feature-1024x500.png"));
            String[] dens = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
            float[] mul = {1f, 1.5f, 2f, 3f, 4f};
            for (int i = 0; i < dens.length; i++) {
                int fg = Math.round(108 * mul[i]);
                save(background(fg), new File(dir, "bg-" + dens[i] + ".png"));
                save(foreground(fg), new File(dir, "fg-" + dens[i] + ".png"));
                save(full(Math.round(48 * mul[i]), true), new File(dir, "legacy-" + dens[i] + ".png"));
            }
            log.append("OK ").append(dir.getAbsolutePath());
        } catch (Exception e) {
            log.append("FAIL ").append(e);
        }
        TextView tv = new TextView(this);
        tv.setText(log);
        setContentView(tv);
    }

    private void save(Bitmap bmp, File f) throws Exception {
        try (FileOutputStream out = new FileOutputStream(f)) {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private void backdrop(Canvas c, float w, float h, float cx, float cy) {
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(cx, cy, Math.max(w, h) * 0.8f, new int[]{0xFFFFE082, 0xFFFF9800, 0xFFD84315}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(null);
        p.setColor(Color.WHITE);
        p.setAlpha(40);
        Path ray = new Path();
        float R = Math.max(w, h) * 1.3f;
        for (int i = 0; i < 18; i++) {
            double a0 = Math.toRadians(i * 20), a1 = Math.toRadians(i * 20 + 9);
            ray.reset();
            ray.moveTo(cx, cy);
            ray.lineTo(cx + (float) Math.cos(a0) * R, cy + (float) Math.sin(a0) * R);
            ray.lineTo(cx + (float) Math.cos(a1) * R, cy + (float) Math.sin(a1) * R);
            ray.close();
            c.drawPath(ray, p);
        }
        p.setAlpha(255);
    }

    /** The hero: an innocent-looking cat on a shelf edge, a vase tumbling off. Unit: s = size of the canvas. */
    private void hero(Canvas c, float cx, float cy, float s) {
        // shelf
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, cy, 0, cy + s * 0.06f, 0xFFA1887F, 0xFF5D4037, Shader.TileMode.CLAMP));
        Gfx.rrect(c, p, cx - s * 0.4f, cy, cx + s * 0.14f, cy + s * 0.055f, s * 0.015f);
        p.setShader(null);
        // tumbling vase with motion arcs
        float vx = cx + s * 0.27f, vy = cy + s * 0.0f;
        Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setStrokeWidth(s * 0.018f);
        arc.setColor(0xCCFFFFFF);
        RectF r = new RectF(vx - s * 0.2f, vy - s * 0.2f, vx + s * 0.06f, vy + s * 0.06f);
        c.drawArc(r, 200, 70, false, arc);
        r.inset(s * 0.04f, s * 0.04f);
        c.drawArc(r, 205, 60, false, arc);
        c.save();
        c.translate(vx, vy);
        float k = s / 290f;
        c.scale(k, k);
        c.rotate(38);
        items.drawShape(c, ItemType.VASE, 3, 0f);
        c.restore();
        // cat
        cat.t = 0.4f;
        cat.tail = 1.2f;
        cat.blink = false;
        cat.squash = 0;
        cat.draw(c, cx - s * 0.12f, cy, s / 330f, 1, CatPainter.STARE, Breed.GINGER, Hat.NONE);
    }

    private Bitmap background(int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        backdrop(new Canvas(b), size, size, size * 0.5f, size * 0.45f);
        return b;
    }

    /** Adaptive icon foreground: keep it inside the 66dp safe zone of the 108dp layer. */
    private Bitmap foreground(int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        hero(new Canvas(b), size * 0.48f, size * 0.68f, size * 0.58f);
        return b;
    }

    private Bitmap full(int size, boolean rounded) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        backdrop(c, size, size, size * 0.5f, size * 0.45f);
        hero(c, size * 0.47f, size * 0.74f, size * 0.9f);
        if (rounded) {
            Bitmap m = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas mc = new Canvas(m);
            Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG);
            mc.drawRoundRect(new RectF(0, 0, size, size), size * 0.22f, size * 0.22f, mp);
            mp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
            mc.drawBitmap(b, 0, 0, mp);
            return m;
        }
        return b;
    }

    private Bitmap feature() {
        int w = 1024, h = 500;
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        backdrop(c, w, h, w * 0.25f, h * 0.45f);
        hero(c, w * 0.19f, h * 0.76f, 400);
        // falling extras
        float[][] extra = {{0.5f, 0.16f, -25}, {0.92f, 0.8f, 40}, {0.6f, 0.84f, 15}};
        ItemType[] types = {ItemType.MUG, ItemType.TEACUP, ItemType.PLANT_POT};
        for (int i = 0; i < 3; i++) {
            c.save();
            c.translate(w * extra[i][0], h * extra[i][1]);
            c.scale(1.1f, 1.1f);
            c.rotate(extra[i][2]);
            items.drawShape(c, types[i], i, 0f);
            c.restore();
        }
        Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
        t.setTypeface(Typeface.create("sans-serif-black", Typeface.BOLD));
        t.setTextSize(112);
        t.setTextAlign(Paint.Align.CENTER);
        float tx = w * 0.66f, ty = h * 0.47f;
        t.setColor(0xFF3E1A05);
        c.drawText("Cat Chaos", tx + 6, ty + 9, t);
        t.setColor(0xFF000000);
        t.setShader(new LinearGradient(0, ty - 100, 0, ty, 0xFFFFF59D, 0xFFFFB300, Shader.TileMode.CLAMP));
        c.drawText("Cat Chaos", tx, ty, t);
        t.setShader(null);
        t.setTextSize(33);
        t.setColor(0xFF3E1A05);
        c.drawText("Knock it off… when nobody's looking!", tx + 3, ty + 74, t);
        t.setColor(Color.WHITE);
        c.drawText("Knock it off… when nobody's looking!", tx, ty + 70, t);
        return b;
    }
}
