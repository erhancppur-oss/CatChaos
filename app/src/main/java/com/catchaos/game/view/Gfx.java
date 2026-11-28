package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

/** Small drawing helpers shared by all painters. */
public final class Gfx {
    public static final RectF R = new RectF();

    public static int shade(int c, float f) {
        int a = Color.alpha(c);
        int r = clamp((int) (Color.red(c) * f)), g = clamp((int) (Color.green(c) * f)), b = clamp((int) (Color.blue(c) * f));
        return Color.argb(a, r, g, b);
    }

    public static int mix(int c1, int c2, float t) {
        float u = 1 - t;
        return Color.argb((int) (Color.alpha(c1) * u + Color.alpha(c2) * t), (int) (Color.red(c1) * u + Color.red(c2) * t),
                (int) (Color.green(c1) * u + Color.green(c2) * t), (int) (Color.blue(c1) * u + Color.blue(c2) * t));
    }

    public static int alpha(int c, int a) { return (c & 0x00FFFFFF) | (Math.max(0, Math.min(255, a)) << 24); }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    public static void vgrad(Paint p, float y0, float y1, int c0, int c1) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, y0, 0, y1, c0, c1, Shader.TileMode.CLAMP));
    }

    public static void hgrad(Paint p, float x0, float x1, int c0, int c1) {
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(x0, 0, x1, 0, c0, c1, Shader.TileMode.CLAMP));
    }

    public static void rrect(Canvas c, Paint p, float l, float t, float r, float b, float rad) {
        R.set(l, t, r, b);
        c.drawRoundRect(R, rad, rad, p);
    }

    public static void oval(Canvas c, Paint p, float cx, float cy, float rx, float ry) {
        R.set(cx - rx, cy - ry, cx + rx, cy + ry);
        c.drawOval(R, p);
    }

    /** Soft contact shadow (radial gradient, works with hardware canvases). */
    public static void shadow(Canvas c, Paint p, float cx, float cy, float rx, float ry, int alpha) {
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(cx, cy, Math.max(1, rx), Color.argb(alpha, 0, 0, 0), 0x00000000, Shader.TileMode.CLAMP));
        c.save();
        c.scale(1f, ry / rx, cx, cy);
        c.drawCircle(cx, cy, rx, p);
        c.restore();
        p.setShader(null);
    }

    /** Glossy highlight streak. */
    public static void gloss(Canvas c, Paint p, float l, float t, float r, float b, int alpha) {
        p.setShader(null);
        p.setColor(Color.argb(alpha, 255, 255, 255));
        rrect(c, p, l, t, r, b, (r - l) / 2);
    }

    public static Path poly(float... xy) {
        Path path = new Path();
        path.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
        path.close();
        return path;
    }

    public static void star(Canvas c, Paint p, float x, float y, float r, int points, float inner) {
        Path path = new Path();
        for (int i = 0; i < points * 2; i++) {
            double a = Math.PI / points * i - Math.PI / 2;
            float rr = i % 2 == 0 ? r : r * inner;
            float px = x + (float) Math.cos(a) * rr, py = y + (float) Math.sin(a) * rr;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        c.drawPath(path, p);
    }

    private Gfx() {}
}
