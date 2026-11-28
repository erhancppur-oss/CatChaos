package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import com.catchaos.game.engine.Item;
import com.catchaos.game.engine.ItemType;

import static com.catchaos.game.view.Gfx.*;

/** Draws every item type with gradients and highlights. Shapes are centred on (0,0), bottom at +h/2. */
public final class ItemPainter {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int[] MUGS = {0xFFE53935, 0xFF1E88E5, 0xFFFDD835, 0xFF43A047};
    private static final int[] BOOKS = {0xFF6A1B9A, 0xFF00897B, 0xFFC62828, 0xFF283593};
    private static final int[] VASES = {0xFF1E88E5, 0xFF00ACC1, 0xFFD81B60, 0xFF7CB342};
    private static final int[] GIFTS = {0xFFD32F2F, 0xFF1976D2, 0xFF388E3C, 0xFF7B1FA2};
    private static final int[] ORN = {0xFFD32F2F, 0xFF1E88E5, 0xFFFFC107, 0xFF8E24AA};

    public ItemPainter() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    public static int mainColor(ItemType t, int v) {
        switch (t) {
            case MUG: return MUGS[v % 4];
            case BOOK: return BOOKS[v % 4];
            case VASE: return VASES[v % 4];
            case GIFT: return GIFTS[v % 4];
            case ORNAMENT: return ORN[v % 4];
            default: return t.color;
        }
    }

    /** Draws an item in world coordinates, handling rotation, wobble and the treasure glow. */
    public void draw(Canvas c, Item it, float time) {
        ItemType t = it.type;
        double a = it.angle;
        float hy = (float) (Math.abs(Math.cos(a)) * t.h / 2 + Math.abs(Math.sin(a)) * t.w / 2);
        c.save();
        c.translate(it.x, it.y - hy);
        if (it.treasure) glow(c, t, time);
        float wob = it.wobble > 0 ? (float) Math.sin(time * 40) * it.wobble * 6f : 0f;
        if (it.ringing) wob += (float) Math.sin(time * 70) * 5f;
        c.rotate((float) Math.toDegrees(a) + wob);
        drawShape(c, t, it.variant, time);
        c.restore();
    }

    /** Contact shadow under a resting item. */
    public void shadow(Canvas c, Item it) {
        float hw = it.halfW();
        Gfx.shadow(c, p, it.x, it.y + 2, hw * 1.1f, 7, 70);
    }

    private void glow(Canvas c, ItemType t, float time) {
        float r = Math.max(t.w, t.h) * 0.9f + (float) Math.sin(time * 4) * 6;
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(0, 0, r, 0x88FFE082, 0x00FFE082, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, r, p);
        p.setShader(null);
        p.setColor(0xFFFFFFFF);
        for (int i = 0; i < 3; i++) {
            float ang = time * 1.5f + i * 2.1f;
            float sx = (float) Math.cos(ang) * r * 0.8f, sy = (float) Math.sin(ang) * r * 0.8f;
            Gfx.star(c, p, sx, sy, 6 + 3 * (float) Math.sin(time * 6 + i), 4, 0.35f);
        }
    }

    public void drawShape(Canvas c, ItemType t, int v, float time) {
        float w = t.w, h = t.h, top = -h / 2, bot = h / 2, l = -w / 2, r = w / 2;
        int col = mainColor(t, v);
        p.setShader(null);
        switch (t) {
            case MUG: {
                s.setStrokeWidth(7);
                s.setColor(shade(col, 0.8f));
                oval(c, s, r - 2, 0, 12, 12);
                hgrad(p, l, r, shade(col, 1.2f), shade(col, 0.75f));
                rrect(c, p, l, top, r - 6, bot, 8);
                p.setShader(null);
                p.setColor(0xFF4E342E);
                oval(c, p, -3, top + 3, w / 2 - 6, 4);
                gloss(c, p, l + 6, top + 8, l + 12, bot - 10, 90);
                // little heart on the mug
                p.setColor(0xCCFFFFFF);
                c.drawCircle(-6, 2, 4, p);
                c.drawCircle(1, 2, 4, p);
                c.drawPath(poly(-10, 4, 5, 4, -2.5f, 12), p);
                break;
            }
            case GLASS:
            case JAR: {
                boolean jar = t == ItemType.JAR;
                p.setColor(0x55E1F5FE);
                rrect(c, p, l, top, r, bot, jar ? 8 : 4);
                // contents
                p.setColor(jar ? 0xFFC62828 : 0x9981D4FA);
                rrect(c, p, l + 3, top + h * (jar ? 0.25f : 0.35f), r - 3, bot - 3, 4);
                if (jar) {
                    p.setColor(0xFFFFFFFF);
                    rrect(c, p, l - 2, top - 2, r + 2, top + 10, 3);
                    p.setColor(0xFFE53935);
                    for (float x = l; x < r; x += 8) c.drawRect(x, top - 2, x + 4, top + 10, p);
                    p.setColor(0xFFFFF8E1);
                    c.drawRect(l + 6, top + 22, r - 6, top + 38, p);
                }
                s.setStrokeWidth(2.5f);
                s.setColor(0xAAFFFFFF);
                rrect(c, s, l, top, r, bot, jar ? 8 : 4);
                gloss(c, p, l + 4, top + 6, l + 9, bot - 6, 140);
                break;
            }
            case WINE_GLASS:
            case CHAMPAGNE: {
                boolean ch = t == ItemType.CHAMPAGNE;
                s.setColor(0xCCFFFFFF);
                s.setStrokeWidth(4);
                c.drawLine(0, top + h * 0.5f, 0, bot - 3, s);
                oval(c, p, 0, bot - 2, w / 2, 4);
                p.setColor(0x66E1F5FE);
                Path bowl = new Path();
                if (ch) {
                    bowl.moveTo(l + 6, top);
                    bowl.lineTo(r - 6, top);
                    bowl.lineTo(r - 9, top + h * 0.48f);
                    bowl.quadTo(0, top + h * 0.56f, l + 9, top + h * 0.48f);
                } else {
                    bowl.moveTo(l, top);
                    bowl.lineTo(r, top);
                    bowl.quadTo(r + 2, top + h * 0.5f, 0, top + h * 0.52f);
                    bowl.quadTo(l - 2, top + h * 0.5f, l, top);
                }
                bowl.close();
                c.drawPath(bowl, p);
                p.setColor(ch ? 0xDDFFE082 : 0xDD8E1B3A);
                c.save();
                c.clipPath(bowl);
                c.drawRect(l - 4, top + h * (ch ? 0.12f : 0.25f), r + 4, bot, p);
                if (ch) {
                    p.setColor(0xCCFFFFFF);
                    for (int i = 0; i < 4; i++) c.drawCircle(-3 + (i % 2) * 6, top + 10 + ((time * 30 + i * 7) % 20), 1.6f, p);
                }
                c.restore();
                s.setStrokeWidth(2);
                s.setColor(0xAAFFFFFF);
                c.drawPath(bowl, s);
                break;
            }
            case PLATES: {
                for (int k = 0; k < 4; k++) {
                    float py = bot - 6 - k * 8;
                    vgrad(p, py - 5, py + 5, 0xFFFFFFFF, 0xFFCFD8DC);
                    oval(c, p, 0, py, w / 2, 6);
                    p.setShader(null);
                    s.setStrokeWidth(2);
                    s.setColor(0xFF64B5F6);
                    c.drawLine(l + 6, py + 2, r - 6, py + 2, s);
                }
                break;
            }
            case VASE:
            case GOLD_VASE:
            case ANTIQUE_VASE: {
                int base = t == ItemType.GOLD_VASE ? 0xFFFFC107 : (t == ItemType.ANTIQUE_VASE ? 0xFFFAFAFA : col);
                Path vp = new Path();
                vp.moveTo(-w * 0.22f, top);
                vp.lineTo(w * 0.22f, top);
                vp.quadTo(w * 0.14f, top + h * 0.18f, w * 0.5f, top + h * 0.55f);
                vp.quadTo(w * 0.42f, bot, w * 0.2f, bot);
                vp.lineTo(-w * 0.2f, bot);
                vp.quadTo(-w * 0.42f, bot, -w * 0.5f, top + h * 0.55f);
                vp.quadTo(-w * 0.14f, top + h * 0.18f, -w * 0.22f, top);
                vp.close();
                hgrad(p, l, r, shade(base, 1.25f), shade(base, 0.7f));
                c.drawPath(vp, p);
                p.setShader(null);
                if (t == ItemType.ANTIQUE_VASE) {
                    // blue Ming pattern
                    s.setColor(0xFF1A3A8C);
                    s.setStrokeWidth(3);
                    c.save();
                    c.clipPath(vp);
                    for (int k = 0; k < 3; k++) {
                        float yy = top + h * (0.35f + k * 0.2f);
                        Path wv = new Path();
                        wv.moveTo(l, yy);
                        for (float x = l; x < r; x += 12) {
                            wv.quadTo(x + 3, yy - 7, x + 6, yy);
                            wv.quadTo(x + 9, yy + 7, x + 12, yy);
                        }
                        c.drawPath(wv, s);
                    }
                    p.setColor(0xFF1A3A8C);
                    c.drawCircle(0, top + h * 0.55f, 9, p);
                    c.restore();
                } else if (t == ItemType.GOLD_VASE) {
                    s.setColor(0xFFB8860B);
                    s.setStrokeWidth(3);
                    c.drawLine(-w * 0.45f, top + h * 0.6f, w * 0.45f, top + h * 0.6f, s);
                    p.setColor(0xFFE53935);
                    c.drawCircle(0, top + h * 0.6f, 6, p);
                } else {
                    // flowers
                    s.setStrokeWidth(3);
                    s.setColor(0xFF388E3C);
                    c.drawLine(-6, top, -14, top - 30, s);
                    c.drawLine(4, top, 10, top - 38, s);
                    c.drawLine(0, top, 0, top - 22, s);
                    int[] fc = {0xFFFFEB3B, 0xFFFF4081, 0xFFFFFFFF};
                    float[][] fp = {{-14, -30}, {10, -38}, {0, -22}};
                    for (int i = 0; i < 3; i++) {
                        p.setColor(fc[(i + v) % 3]);
                        for (int k = 0; k < 5; k++) {
                            double an = k * Math.PI * 2 / 5;
                            c.drawCircle(fp[i][0] + (float) Math.cos(an) * 6, top + fp[i][1] + (float) Math.sin(an) * 6, 5, p);
                        }
                        p.setColor(0xFFFF9800);
                        c.drawCircle(fp[i][0], top + fp[i][1], 3.5f, p);
                    }
                }
                gloss(c, p, -w * 0.32f, top + h * 0.4f, -w * 0.22f, top + h * 0.8f, 110);
                break;
            }
            case PLANT_POT: {
                // leaves first
                for (int k = 0; k < 6; k++) {
                    c.save();
                    c.rotate(-50 + k * 20 + (float) Math.sin(time * 1.5f + k) * 3, 0, top + h * 0.45f);
                    p.setColor(k % 2 == 0 ? 0xFF43A047 : 0xFF2E7D32);
                    oval(c, p, 0, top + h * 0.45f - 26, 9, 26);
                    c.restore();
                }
                vgrad(p, top + h * 0.45f, bot, 0xFFE07A4F, 0xFFA84320);
                c.drawPath(poly(l, top + h * 0.45f, r, top + h * 0.45f, r - 8, bot, l + 8, bot), p);
                p.setShader(null);
                p.setColor(0xFFBF5530);
                c.drawRect(l - 3, top + h * 0.45f, r + 3, top + h * 0.45f + 10, p);
                break;
            }
            case BOOK: {
                hgrad(p, l, r, shade(col, 1.2f), shade(col, 0.75f));
                rrect(c, p, l, top, r, bot, 3);
                p.setShader(null);
                p.setColor(0xFFFFF8E1);
                c.drawRect(r - 4, top + 3, r - 1, bot - 3, p);
                p.setColor(0xFFFFD54F);
                c.drawRect(l + 4, top + 12, r - 6, top + 16, p);
                c.drawRect(l + 4, bot - 16, r - 6, bot - 12, p);
                break;
            }
            case LAMP: {
                p.setColor(0xFF5D4037);
                oval(c, p, 0, bot - 4, w * 0.35f, 5);
                s.setColor(0xFF6D4C41);
                s.setStrokeWidth(6);
                c.drawLine(0, bot - 6, 0, top + h * 0.45f, s);
                vgrad(p, top, top + h * 0.48f, 0xFFFFF9C4, 0xFFFFE082);
                c.drawPath(poly(-w * 0.28f, top, w * 0.28f, top, r, top + h * 0.48f, l, top + h * 0.48f), p);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(0, top + h * 0.5f, w * 1.2f, 0x55FFF59D, 0x00FFF59D, Shader.TileMode.CLAMP));
                c.drawCircle(0, top + h * 0.5f, w * 1.2f, p);
                p.setShader(null);
                break;
            }
            case FRAME: {
                vgrad(p, top, bot, 0xFFD4A64A, 0xFF9C7420);
                rrect(c, p, l, top, r, bot - 4, 3);
                p.setShader(null);
                p.setColor(0xFFB3E5FC);
                c.drawRect(l + 6, top + 6, r - 6, bot - 10, p);
                // a photo of the owner and the cat :)
                p.setColor(0xFFFFCC80);
                c.drawCircle(-6, top + 22, 7, p);
                p.setColor(0xFFF0943A);
                c.drawCircle(9, top + 32, 6, p);
                c.drawPath(poly(5, top + 28, 7, top + 22, 9, top + 27), p);
                c.drawPath(poly(10, top + 27, 12, top + 22, 14, top + 28), p);
                p.setColor(0xFF5D4037);
                c.drawPath(poly(-4, bot - 4, 4, bot - 4, 10, bot + 4, -10, bot + 4), p);
                break;
            }
            case CLOCK: {
                p.setColor(0xFF4E342E);
                c.drawRect(l + 6, bot - 8, l + 14, bot, p);
                c.drawRect(r - 14, bot - 8, r - 6, bot, p);
                vgrad(p, top, bot, 0xFF8D6E63, 0xFF4E342E);
                c.drawCircle(0, -2, w / 2, p);
                p.setShader(null);
                p.setColor(0xFFFFF8E1);
                c.drawCircle(0, -2, w / 2 - 6, p);
                s.setColor(0xFF3E2723);
                s.setStrokeWidth(2);
                for (int k = 0; k < 12; k++) {
                    double an = k * Math.PI / 6;
                    c.drawLine((float) Math.cos(an) * (w / 2 - 9), -2 + (float) Math.sin(an) * (w / 2 - 9), (float) Math.cos(an) * (w / 2 - 13), -2 + (float) Math.sin(an) * (w / 2 - 13), s);
                }
                s.setStrokeWidth(3);
                float m = time * 0.5f;
                c.drawLine(0, -2, (float) Math.cos(m) * 15, -2 + (float) Math.sin(m) * 15, s);
                s.setColor(0xFFD32F2F);
                s.setStrokeWidth(1.5f);
                c.drawLine(0, -2, (float) Math.cos(time * 6) * 18, -2 + (float) Math.sin(time * 6) * 18, s);
                p.setColor(0x44FFFFFF);
                c.drawCircle(-8, -12, 8, p);
                break;
            }
            case REMOTE: {
                vgrad(p, top, bot, 0xFF455A64, 0xFF1C262B);
                rrect(c, p, l, top, r, bot, 6);
                p.setShader(null);
                p.setColor(0xFFE53935);
                c.drawCircle(l + 8, 0, 3.5f, p);
                p.setColor(0xFFB0BEC5);
                for (int k = 0; k < 4; k++) c.drawCircle(l + 18 + k * 7, 0, 2.2f, p);
                break;
            }
            case CANDLE: {
                p.setColor(0xFFFFD54F);
                oval(c, p, 0, bot - 3, w * 0.7f, 5);
                vgrad(p, top + 10, bot, 0xFFFFFDE7, 0xFFFFE0B2);
                rrect(c, p, l + 3, top + 14, r - 3, bot - 3, 5);
                p.setShader(null);
                s.setColor(0xFF3E2723);
                s.setStrokeWidth(2);
                c.drawLine(0, top + 14, 0, top + 8, s);
                float fl = (float) Math.sin(time * 12) * 1.5f;
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(fl, top + 2, 18, 0x88FFCA28, 0x00FFCA28, Shader.TileMode.CLAMP));
                c.drawCircle(fl, top + 2, 18, p);
                p.setShader(null);
                p.setColor(0xFFFFB300);
                oval(c, p, fl, top + 2, 4, 8);
                p.setColor(0xFFFFFDE7);
                oval(c, p, fl, top + 4, 2, 4);
                break;
            }
            case TROPHY: {
                p.setColor(0xFF5D4037);
                c.drawRect(l + 6, bot - 14, r - 6, bot, p);
                vgrad(p, top, bot, 0xFFFFE082, 0xFFB8860B);
                c.drawRect(-5, top + h * 0.5f, 5, bot - 14, p);
                Path cup = new Path();
                cup.moveTo(l + 2, top);
                cup.lineTo(r - 2, top);
                cup.quadTo(r - 4, top + h * 0.52f, 0, top + h * 0.55f);
                cup.quadTo(l + 4, top + h * 0.52f, l + 2, top);
                c.drawPath(cup, p);
                p.setShader(null);
                s.setStrokeWidth(4);
                s.setColor(0xFFD4A017);
                oval(c, s, l + 2, top + 14, 8, 10);
                oval(c, s, r - 2, top + 14, 8, 10);
                p.setColor(0xFFFFF59D);
                Gfx.star(c, p, 0, top + 16, 8, 5, 0.45f);
                gloss(c, p, l + 8, top + 4, l + 13, top + 24, 130);
                break;
            }
            case SNOW_GLOBE: {
                p.setColor(0xFF6D4C41);
                c.drawPath(poly(l + 4, bot, r - 4, bot, r - 10, bot - 14, l + 10, bot - 14), p);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(-6, -10, w / 2, 0xCCE1F5FE, 0x8881D4FA, Shader.TileMode.CLAMP));
                c.drawCircle(0, -6, w / 2 - 2, p);
                p.setShader(null);
                p.setColor(0xFFFFFFFF);
                oval(c, p, 0, 6, 15, 5);
                p.setColor(0xFF2E7D32);
                c.drawPath(poly(-4, 4, 6, -16, 14, 4), p);
                p.setColor(0xFFFFFFFF);
                for (int k = 0; k < 7; k++) c.drawCircle(-14 + (k * 37 % 28), -22 + ((time * 8 + k * 9) % 30), 1.6f, p);
                gloss(c, p, -14, -20, -8, -6, 150);
                break;
            }
            case PIGGY: {
                vgrad(p, top, bot, 0xFFF8BBD0, 0xFFEC6F9A);
                oval(c, p, 0, 2, w / 2, h / 2 - 6);
                p.setShader(null);
                p.setColor(0xFFEC6F9A);
                c.drawRect(l + 10, bot - 10, l + 18, bot, p);
                c.drawRect(r - 18, bot - 10, r - 10, bot, p);
                oval(c, p, r - 2, 0, 8, 9);
                c.drawPath(poly(r - 20, top + 8, r - 12, top - 2, r - 8, top + 10), p);
                p.setColor(0xFFAD1457);
                c.drawCircle(r - 4, -2, 1.8f, p);
                c.drawCircle(r - 4, 3, 1.8f, p);
                p.setColor(0xFF3E2723);
                c.drawCircle(r - 16, -6, 2.5f, p);
                c.drawRect(-8, top + 5, 8, top + 8, p);
                gloss(c, p, -14, top + 8, 4, top + 13, 110);
                break;
            }
            case EGGS: {
                vgrad(p, 0, bot, 0xFFE0C9A6, 0xFFB79A72);
                c.drawPath(poly(l, -2, r, -2, r - 4, bot, l + 4, bot), p);
                p.setShader(null);
                for (int k = 0; k < 3; k++) {
                    vgrad(p, top, 0, 0xFFFFFBF2, 0xFFF1DCC0);
                    oval(c, p, l + 10 + k * 16, -4, 8, 11);
                }
                p.setShader(null);
                break;
            }
            case MILK: {
                vgrad(p, top, bot, 0xFFFFFFFF, 0xFFE0E0E0);
                c.drawPath(poly(l, top + 12, 0, top, r, top + 12, r, bot, l, bot), p);
                p.setShader(null);
                p.setColor(0xFF1E88E5);
                c.drawRect(l, top + 30, r, top + 50, p);
                p.setColor(0xFFFFFFFF);
                p.setTextSize(11);
                p.setFakeBoldText(true);
                c.drawText("MILK", l + 3, top + 44, p);
                p.setFakeBoldText(false);
                break;
            }
            case TEAPOT:
            case TEACUP: {
                boolean cup = t == ItemType.TEACUP;
                int base = cup ? 0xFFFFFFFF : (v % 2 == 0 ? 0xFFFFFFFF : 0xFFFFE0E9);
                s.setStrokeWidth(cup ? 4 : 6);
                s.setColor(0xFFE0E0E0);
                if (cup) oval(c, s, r - 4, -2, 7, 7);
                else {
                    oval(c, s, l + 6, -4, 12, 14);
                    // spout
                    p.setColor(base);
                    c.drawPath(poly(r - 14, 0, r + 6, top + 6, r + 10, top + 8, r - 6, 12), p);
                }
                vgrad(p, top, bot, base, shade(base, 0.82f));
                if (cup) c.drawPath(poly(l, top, r - 6, top, r - 14, bot - 4, l + 8, bot - 4), p);
                else oval(c, p, 0, 4, w * 0.36f, h * 0.42f);
                p.setShader(null);
                if (cup) {
                    p.setColor(0xFFE0E0E0);
                    oval(c, p, -2, bot - 2, w * 0.45f, 4);
                    p.setColor(0xFF8D5524);
                    oval(c, p, -3, top + 3, w * 0.36f, 3);
                } else {
                    p.setColor(0xFFF8BBD0);
                    oval(c, p, 0, top + 6, 10, 6);
                    p.setColor(base);
                    c.drawCircle(0, top + 2, 4, p);
                }
                // rose decoration
                p.setColor(0xFFE91E63);
                c.drawCircle(cup ? -4 : -6, cup ? 0 : 6, cup ? 4 : 7, p);
                p.setColor(0xFF66BB6A);
                oval(c, p, cup ? 2 : 4, cup ? 2 : 9, cup ? 3 : 5, cup ? 1.8f : 3);
                s.setStrokeWidth(2);
                s.setColor(0xFFFFC107);
                if (!cup) c.drawLine(-w * 0.3f, -12, w * 0.3f, -12, s);
                gloss(c, p, -w * 0.25f, -10, -w * 0.18f, 10, 120);
                break;
            }
            case BOTTLE: {
                vgrad(p, top, bot, 0xDD43A047, 0xDD1B5E20);
                Path bp = new Path();
                bp.moveTo(-5, top);
                bp.lineTo(5, top);
                bp.lineTo(5, top + h * 0.3f);
                bp.quadTo(r, top + h * 0.36f, r, top + h * 0.48f);
                bp.lineTo(r, bot - 2);
                bp.lineTo(l, bot - 2);
                bp.lineTo(l, top + h * 0.48f);
                bp.quadTo(l, top + h * 0.36f, -5, top + h * 0.3f);
                bp.close();
                c.drawPath(bp, p);
                p.setShader(null);
                p.setColor(0xFFFFF8E1);
                c.drawRect(l + 2, top + h * 0.58f, r - 2, top + h * 0.82f, p);
                p.setColor(0xFFD32F2F);
                c.drawRect(-5, top - 2, 5, top + 8, p);
                gloss(c, p, l + 4, top + h * 0.45f, l + 8, bot - 8, 120);
                break;
            }
            case PIE:
            case COOKIES: {
                boolean ck = t == ItemType.COOKIES;
                p.setColor(0xFFE0E0E0);
                oval(c, p, 0, bot - 4, w / 2, 6);
                if (ck) {
                    for (int k = 0; k < 4; k++) {
                        float cx = -22 + k * 15, cy = bot - 12 - (k % 2) * 6;
                        p.setColor(0xFFC98B4B);
                        c.drawCircle(cx, cy, 10, p);
                        p.setColor(0xFF4E342E);
                        c.drawCircle(cx - 3, cy - 2, 1.8f, p);
                        c.drawCircle(cx + 3, cy + 2, 1.8f, p);
                    }
                    // glass of milk for Santa
                    p.setColor(0x88E1F5FE);
                    c.drawRect(r - 14, top - 10, r - 2, bot - 6, p);
                    p.setColor(0xFFFFFFFF);
                    c.drawRect(r - 13, top - 2, r - 3, bot - 7, p);
                } else {
                    vgrad(p, top, bot, 0xFFF0C27B, 0xFFB7752E);
                    Path pie = new Path();
                    pie.moveTo(l + 4, bot - 6);
                    pie.quadTo(l + 6, top - 6, 0, top);
                    pie.quadTo(r - 6, top - 6, r - 4, bot - 6);
                    pie.close();
                    c.drawPath(pie, p);
                    p.setShader(null);
                    s.setStrokeWidth(3);
                    s.setColor(0xFF9C5A1E);
                    for (int k = -2; k <= 2; k++) c.drawLine(k * 12, top + 4, k * 12 + 4, bot - 8, s);
                    p.setColor(0xFFB71C1C);
                    c.drawCircle(-14, top + 8, 3, p);
                    c.drawCircle(10, top + 6, 3, p);
                }
                break;
            }
            case FLOUR: {
                vgrad(p, top, bot, 0xFFF5F0E6, 0xFFD7CCC8);
                c.drawPath(poly(l + 4, top + 8, r - 4, top + 8, r, bot, l, bot), p);
                p.setShader(null);
                p.setColor(0xFFEFEBE9);
                c.drawPath(poly(l + 4, top + 8, l + 10, top - 2, r - 10, top - 2, r - 4, top + 8), p);
                p.setColor(0xFFFFB300);
                Gfx.star(c, p, 0, 6, 10, 8, 0.6f);
                p.setColor(0xFF6D4C41);
                p.setTextSize(10);
                p.setFakeBoldText(true);
                c.drawText("FLOUR", l + 8, bot - 10, p);
                p.setFakeBoldText(false);
                break;
            }
            case POT: {
                s.setStrokeWidth(5);
                s.setColor(0xFF37474F);
                c.drawLine(r - 4, top + 10, r + 16, top + 6, s);
                c.drawLine(l + 4, top + 10, l - 16, top + 6, s);
                vgrad(p, top, bot, 0xFFCFD8DC, 0xFF607D8B);
                rrect(c, p, l, top + 4, r, bot, 8);
                p.setShader(null);
                p.setColor(0xFF455A64);
                rrect(c, p, l - 3, top, r + 3, top + 8, 4);
                c.drawRect(-6, top - 8, 6, top, p);
                gloss(c, p, l + 8, top + 14, l + 14, bot - 8, 120);
                break;
            }
            case COFFEE: {
                vgrad(p, top, bot, 0xFFFFFFFF, 0xFFE0E0E0);
                c.drawPath(poly(l, top + 6, r, top + 6, r - 5, bot, l + 5, bot), p);
                p.setShader(null);
                p.setColor(0xFF2E7D32);
                c.drawCircle(0, 4, 8, p);
                p.setColor(0xFF6D4C41);
                rrect(c, p, l - 2, top, r + 2, top + 8, 3);
                p.setColor(0xFF8D6E63);
                c.drawRect(l + 2, top + 14, r - 2, top + 24, p);
                break;
            }
            case PENCILS: {
                int[] pc = {0xFFFFEB3B, 0xFFE53935, 0xFF1E88E5, 0xFF43A047};
                for (int k = 0; k < 4; k++) {
                    c.save();
                    c.rotate(-14 + k * 9, 0, top + h * 0.4f);
                    p.setColor(pc[k]);
                    c.drawRect(-3, top - 6, 3, top + h * 0.45f, p);
                    p.setColor(0xFFFFCC80);
                    c.drawPath(poly(-3, top - 6, 3, top - 6, 0, top - 14), p);
                    c.restore();
                }
                hgrad(p, l, r, shade(col, 1.2f), shade(col, 0.75f));
                rrect(c, p, l, top + h * 0.35f, r, bot, 5);
                p.setShader(null);
                break;
            }
            case STAPLER: {
                vgrad(p, top, bot, 0xFF616161, 0xFF212121);
                rrect(c, p, l, bot - 8, r, bot, 3);
                p.setColor(0xFFD32F2F);
                Path st = new Path();
                st.moveTo(l + 2, bot - 8);
                st.quadTo(l, top, l + 12, top);
                st.lineTo(r, top + 4);
                st.lineTo(r, bot - 10);
                st.close();
                c.drawPath(st, p);
                p.setShader(null);
                break;
            }
            case LAPTOP: {
                // screen
                p.setColor(0xFF90A4AE);
                c.save();
                c.skew(-0.12f, 0);
                rrect(c, p, l + 10, top, r - 4, bot - 8, 6);
                p.setColor(0xFF263238);
                rrect(c, p, l + 15, top + 5, r - 9, bot - 13, 4);
                p.setColor(0xFF4FC3F7);
                c.drawRect(l + 18, top + 8, r - 12, top + 18, p);
                p.setColor(0xFF81C784);
                for (int k = 0; k < 4; k++) c.drawRect(l + 20, top + 24 + k * 7, l + 20 + 20 + (k * 13 % 30), top + 28 + k * 7, p);
                c.restore();
                vgrad(p, bot - 10, bot, 0xFFCFD8DC, 0xFF90A4AE);
                rrect(c, p, l, bot - 10, r + 4, bot, 3);
                p.setShader(null);
                break;
            }
            case PHONE: {
                vgrad(p, top, bot, 0xFF424242, 0xFF111111);
                rrect(c, p, l, top, r, bot, 6);
                p.setShader(null);
                p.setColor(0xFF1565C0);
                rrect(c, p, l + 3, top + 6, r - 3, bot - 6, 3);
                p.setColor(0x66FFFFFF);
                c.drawPath(poly(l + 3, top + 20, r - 3, top + 6, r - 3, top + 14, l + 3, top + 28), p);
                break;
            }
            case GLOBE: {
                p.setColor(0xFF5D4037);
                oval(c, p, 0, bot - 4, w * 0.35f, 5);
                c.drawRect(-3, bot - 18, 3, bot - 4, p);
                s.setColor(0xFFB8860B);
                s.setStrokeWidth(3);
                Gfx.R.set(l, top, r, bot - 14);
                c.drawArc(Gfx.R, -60, 220, false, s);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(-8, top + 20, w * 0.5f, 0xFF4FC3F7, 0xFF0277BD, Shader.TileMode.CLAMP));
                c.drawCircle(0, top + h * 0.42f, w * 0.4f, p);
                p.setShader(null);
                p.setColor(0xFF66BB6A);
                float sp = (time * 6) % 40 - 20;
                oval(c, p, sp, top + h * 0.38f, 9, 6);
                oval(c, p, sp + 16, top + h * 0.5f, 6, 8);
                break;
            }
            case PERFUME: {
                p.setColor(0xFFFFD54F);
                c.drawRect(-5, top, 5, top + 10, p);
                oval(c, p, 0, top - 2, 7, 5);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(-4, 0, w * 0.6f, 0xDDF8BBD0, 0xDDEC407A, Shader.TileMode.CLAMP));
                rrect(c, p, l, top + 10, r, bot, 10);
                p.setShader(null);
                gloss(c, p, l + 5, top + 16, l + 10, bot - 8, 150);
                break;
            }
            case ALARM: {
                s.setStrokeWidth(4);
                s.setColor(0xFF424242);
                c.drawLine(l + 8, bot - 6, l + 2, bot, s);
                c.drawLine(r - 8, bot - 6, r - 2, bot, s);
                p.setColor(0xFFFFC107);
                c.drawCircle(l + 8, top + 6, 8, p);
                c.drawCircle(r - 8, top + 6, 8, p);
                vgrad(p, top, bot, 0xFFEF5350, 0xFFB71C1C);
                c.drawCircle(0, 2, w / 2 - 3, p);
                p.setShader(null);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(0, 2, w / 2 - 9, p);
                s.setColor(0xFF212121);
                s.setStrokeWidth(2.5f);
                c.drawLine(0, 2, 0, -8, s);
                c.drawLine(0, 2, 7, 4, s);
                break;
            }
            case JEWELRY: {
                vgrad(p, top, bot, 0xFF8D6E63, 0xFF4E342E);
                rrect(c, p, l, top + 12, r, bot, 4);
                p.setShader(null);
                p.setColor(0xFF6D4C41);
                Path lid = new Path();
                lid.moveTo(l - 2, top + 14);
                lid.quadTo(0, top - 6, r + 2, top + 14);
                lid.close();
                c.drawPath(lid, p);
                p.setColor(0xFFFFD54F);
                c.drawRect(-5, top + 12, 5, top + 22, p);
                p.setColor(0xFFE91E63);
                c.drawCircle(-14, top + 26, 3, p);
                p.setColor(0xFF29B6F6);
                c.drawCircle(14, top + 26, 3, p);
                break;
            }
            case STATUE: {
                boolean gold = true;
                int base = gold ? 0xFFFFD54F : 0xFFECEFF1;
                vgrad(p, bot - 16, bot, shade(base, 0.9f), shade(base, 0.6f));
                c.drawRect(l, bot - 16, r, bot, p);
                vgrad(p, top, bot, shade(base, 1.2f), shade(base, 0.7f));
                // a cat statue, naturally
                oval(c, p, 0, bot - 40, w * 0.36f, 26);
                c.drawCircle(0, top + 22, 16, p);
                c.drawPath(poly(-14, top + 14, -10, top - 4, -2, top + 10), p);
                c.drawPath(poly(14, top + 14, 10, top - 4, 2, top + 10), p);
                c.drawRect(-10, top + 30, 10, bot - 50, p);
                p.setShader(null);
                s.setStrokeWidth(6);
                s.setColor(shade(base, 0.8f));
                Path tail = new Path();
                tail.moveTo(w * 0.3f, bot - 30);
                tail.quadTo(r + 8, bot - 70, w * 0.2f, top + 40);
                c.drawPath(tail, s);
                p.setColor(0xFF00C853);
                c.drawCircle(-6, top + 20, 2.5f, p);
                c.drawCircle(6, top + 20, 2.5f, p);
                gloss(c, p, -12, bot - 60, -6, bot - 26, 120);
                break;
            }
            case CAKE: {
                // three tiers
                float[] tw = {w, w * 0.74f, w * 0.48f};
                float th = (h - 26) / 3f;
                p.setColor(0xFFE0E0E0);
                oval(c, p, 0, bot - 3, w * 0.55f, 6);
                for (int k = 0; k < 3; k++) {
                    float tb = bot - 6 - k * th, tt = tb - th;
                    vgrad(p, tt, tb, 0xFFFFFFFF, 0xFFF3E5F5);
                    rrect(c, p, -tw[k] / 2, tt, tw[k] / 2, tb, 6);
                    p.setShader(null);
                    s.setStrokeWidth(4);
                    s.setColor(0xFFF8BBD0);
                    Path sw = new Path();
                    sw.moveTo(-tw[k] / 2 + 4, tt + 10);
                    for (float x = -tw[k] / 2 + 4; x < tw[k] / 2 - 10; x += 18) sw.quadTo(x + 9, tt + 22, x + 18, tt + 10);
                    c.drawPath(sw, s);
                    p.setColor(0xFFFFFFFF);
                    for (float x = -tw[k] / 2 + 6; x < tw[k] / 2; x += 12) c.drawCircle(x, tb - 3, 4, p);
                }
                // toppers: two little figures and roses
                float tt = bot - 6 - 3 * th;
                p.setColor(0xFF212121);
                rrect(c, p, -14, tt - 26, -4, tt, 3);
                c.drawCircle(-9, tt - 30, 5, p);
                p.setColor(0xFFFFFFFF);
                c.drawPath(poly(4, tt, 16, tt, 12, tt - 22, 8, tt - 22), p);
                p.setColor(0xFFFFCC80);
                c.drawCircle(10, tt - 26, 5, p);
                p.setColor(0xFFE91E63);
                c.drawCircle(-tw[1] / 2 + 10, bot - 6 - th - 4, 6, p);
                c.drawCircle(tw[1] / 2 - 10, bot - 6 - th - 4, 6, p);
                break;
            }
            case GIFT: {
                vgrad(p, top, bot, shade(col, 1.15f), shade(col, 0.8f));
                c.drawRect(l, top + 10, r, bot, p);
                p.setShader(null);
                p.setColor(shade(col, 1.25f));
                c.drawRect(l - 3, top + 8, r + 3, top + 18, p);
                p.setColor(0xFFFFD54F);
                c.drawRect(-5, top + 8, 5, bot, p);
                oval(c, p, -10, top + 4, 10, 7);
                oval(c, p, 10, top + 4, 10, 7);
                break;
            }
            case ORNAMENT: {
                s.setStrokeWidth(2);
                s.setColor(0xFFBDBDBD);
                c.drawLine(0, top - 6, 0, top + 2, s);
                p.setColor(0xFFFFD54F);
                c.drawRect(-5, top, 5, top + 6, p);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(-5, -2, w * 0.6f, shade(col, 1.5f), shade(col, 0.7f), Shader.TileMode.CLAMP));
                c.drawCircle(0, 2, w / 2 - 1, p);
                p.setShader(null);
                s.setColor(0xCCFFFFFF);
                s.setStrokeWidth(2);
                c.drawLine(l + 2, 2, r - 2, 2, s);
                p.setColor(0xAAFFFFFF);
                c.drawCircle(-5, -4, 3.5f, p);
                break;
            }
            case STAR: {
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(0, 0, w, 0x88FFF59D, 0x00FFF59D, Shader.TileMode.CLAMP));
                c.drawCircle(0, 0, w, p);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(-6, -6, w * 0.6f, 0xFFFFF9C4, 0xFFFFB300, Shader.TileMode.CLAMP));
                Gfx.star(c, p, 0, 0, w / 2, 5, 0.45f);
                p.setShader(null);
                p.setColor(0xFF2E7D32);
                c.drawRect(-5, bot - 8, 5, bot, p);
                break;
            }
        }
        p.setShader(null);
    }

    /** Colour of the pieces when it breaks. */
    public static int shardColor(ItemType t, int v) {
        switch (t) {
            case GLASS: case WINE_GLASS: case CHAMPAGNE: case SNOW_GLOBE: case LAMP: case FRAME: return 0xCCE1F5FE;
            case JAR: return 0xFFC62828;
            case BOTTLE: return 0xCC43A047;
            case PERFUME: return 0xDDF48FB1;
            case PLANT_POT: return 0xFFBF5530;
            case ANTIQUE_VASE: case TEACUP: case TEAPOT: case PLATES: case COOKIES: return 0xFFFAFAFA;
            case LAPTOP: case PHONE: return 0xFF37474F;
            case STATUE: case GOLD_VASE: case STAR: return 0xFFFFD54F;
            default: return mainColor(t, v);
        }
    }

    /** Colour of a spill (or 0 for none). */
    public static int spillColor(ItemType t) {
        switch (t) {
            case GLASS: case SNOW_GLOBE: return 0x8881D4FA;
            case WINE_GLASS: return 0xBB8E1B3A;
            case CHAMPAGNE: case BOTTLE: return 0x99FFE082;
            case JAR: return 0xDDC62828;
            case MILK: return 0xEEFFFFFF;
            case COFFEE: case MUG: return 0xCC6D4C41;
            case EGGS: return 0xEEFFC107;
            case PIE: return 0xEE8E2424;
            case CAKE: return 0xFFFFFFFF;
            case PERFUME: return 0x88F48FB1;
            case TEAPOT: case TEACUP: return 0xAA8D5524;
            case PLANT_POT: return 0xFF5D4037;
            default: return 0;
        }
    }

    public static boolean isGlass(ItemType t) {
        return t.mat == com.catchaos.game.engine.Mat.GLASS;
    }

    @SuppressWarnings("unused")
    private static int c(int col) { return Color.rgb(Color.red(col), Color.green(col), Color.blue(col)); }
}
