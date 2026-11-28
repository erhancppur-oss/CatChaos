package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

import com.catchaos.game.engine.Item;
import com.catchaos.game.engine.ItemType;
import com.catchaos.game.engine.Mat;
import com.catchaos.game.engine.Room;

import java.util.ArrayList;
import java.util.Random;

/** Particles (shards, splashes, sparks, coins...), persistent mess on the floor, and floating score texts. */
public final class Fx {
    static final int SHARD = 0, DROP = 1, DUST = 2, SPARK = 3, COIN = 4, PAGE = 5, LEAF = 6, CONFETTI = 7, HEART = 8, FLOUR = 9, GEM = 10, STAR = 11, NOTE = 12;

    static final class P {
        int kind, color;
        float x, y, vx, vy, a, va, size, life, max;
        float floorY;
        boolean settles;
        float[] shape;
    }

    static final class Decal {
        int kind, color;
        float x, y, size, a;
        float[] shape;
    }

    static final class Popup {
        String text;
        float x, y, life;
        int color;
        float size;
    }

    private final ArrayList<P> parts = new ArrayList<>();
    private final ArrayList<Decal> decals = new ArrayList<>();
    private final ArrayList<Popup> pops = new ArrayList<>();
    private final Random rnd = new Random();
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final ArrayList<Room.Surface> surfaces;

    public Fx(ArrayList<Room.Surface> surfaces) {
        this.surfaces = surfaces;
        tp.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        tp.setTextAlign(Paint.Align.CENTER);
    }

    private float rf(float a, float b) { return a + rnd.nextFloat() * (b - a); }

    private P add(int kind, float x, float y, float vx, float vy, int color, float size, float life, float floorY) {
        if (parts.size() > 650) parts.remove(0);
        P q = new P();
        q.kind = kind;
        q.x = x;
        q.y = y;
        q.vx = vx;
        q.vy = vy;
        q.color = color;
        q.size = size;
        q.life = q.max = life;
        q.floorY = floorY;
        q.a = rf(0, 6.28f);
        q.va = rf(-12, 12);
        parts.add(q);
        return q;
    }

    private float[] shardShape(float s) {
        int n = 3 + rnd.nextInt(2);
        float[] xy = new float[n * 2];
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n + rf(-0.4f, 0.4f);
            float r = s * rf(0.5f, 1.1f);
            xy[i * 2] = (float) Math.cos(a) * r;
            xy[i * 2 + 1] = (float) Math.sin(a) * r * rf(0.4f, 1f);
        }
        return xy;
    }

    /** An item smashes on a surface. */
    public void smash(Item it, Room.Surface on, float impact) {
        ItemType t = it.type;
        float x = it.x, y = on.y;
        int shard = ItemPainter.shardColor(t, it.variant);
        int spill = ItemPainter.spillColor(t);
        int n = (int) (10 + t.w * 0.35f);
        float power = Math.min(1.4f, impact / 1100f);
        Mat m = t.mat;
        if (m == Mat.FOOD || m == Mat.EGG || m == Mat.LIQUID) n /= 2;
        for (int i = 0; i < n; i++) {
            P q = add(SHARD, x + rf(-t.w / 3, t.w / 3), y - 6, rf(-420, 420) * power, rf(-700, -200) * power, shard, rf(5, 12) * (t.w > 60 ? 1.3f : 1f), rf(1.2f, 2.2f), y);
            q.shape = shardShape(q.size);
            q.settles = true;
        }
        if (spill != 0) {
            for (int i = 0; i < 14; i++) add(DROP, x, y - 10, rf(-300, 300), rf(-520, -120), spill, rf(4, 8), rf(0.5f, 1f), y);
            puddle(x, y, Math.max(40, t.w * 1.2f), spill, on.floor);
        }
        switch (m) {
            case PLANT:
                for (int i = 0; i < 12; i++) add(DUST, x, y - 8, rf(-260, 260), rf(-300, -60), 0xFF6D4C41, rf(5, 10), rf(0.6f, 1.1f), y);
                for (int i = 0; i < 5; i++) { P q = add(LEAF, x, y - 30, rf(-200, 200), rf(-450, -200), 0xFF43A047, rf(10, 16), 1.6f, y); q.settles = true; }
                break;
            case ELECTRONIC:
                for (int i = 0; i < 26; i++) add(SPARK, x, y - 20, rf(-500, 500), rf(-650, -100), i % 2 == 0 ? 0xFFFFEB3B : 0xFF80D8FF, rf(2, 4), rf(0.3f, 0.7f), y);
                for (int i = 0; i < 6; i++) add(DUST, x, y - 20, rf(-60, 60), rf(-160, -60), 0x66424242, rf(14, 24), rf(0.8f, 1.4f), -1);
                break;
            case COINS:
                for (int i = 0; i < 14; i++) { P q = add(COIN, x, y - 20, rf(-380, 380), rf(-750, -300), 0xFFFFC107, rf(6, 8), 2.5f, y); q.settles = true; }
                break;
            case WOOD:
                if (t == ItemType.JEWELRY) for (int i = 0; i < 12; i++) { P q = add(GEM, x, y - 20, rf(-380, 380), rf(-700, -250), (i % 3 == 0 ? 0xFFE91E63 : i % 3 == 1 ? 0xFF29B6F6 : 0xFFFFD54F), rf(5, 8), 2.5f, y); q.settles = true; }
                break;
            case FLOUR:
                for (int i = 0; i < 26; i++) add(FLOUR, x, y - 30, rf(-260, 260), rf(-420, -60), 0xDDFFFFFF, rf(14, 34), rf(1.0f, 2.0f), -1);
                puddle(x, y, 90, 0xEEFFFFFF, on.floor);
                break;
            case FOOD:
                for (int i = 0; i < 16; i++) add(DROP, x, y - 20, rf(-360, 360), rf(-600, -150), t == ItemType.CAKE ? 0xFFFFFFFF : 0xFFF0C27B, rf(6, 12), rf(0.6f, 1.2f), y);
                if (t == ItemType.CAKE) for (int i = 0; i < 30; i++) add(CONFETTI, x, y - 80, rf(-400, 400), rf(-800, -200), confetti(i), rf(5, 8), 2.2f, y);
                break;
            default:
                break;
        }
        if (t == ItemType.SNOW_GLOBE || t == ItemType.STAR) for (int i = 0; i < 20; i++) add(STAR, x, y - 20, rf(-250, 250), rf(-500, -100), 0xFFFFF59D, rf(4, 7), rf(0.8f, 1.4f), -1);
        // dust puff
        for (int i = 0; i < 6; i++) add(DUST, x + rf(-20, 20), y - 4, rf(-120, 120), rf(-80, -20), 0x55FFFFFF, rf(12, 22), rf(0.4f, 0.7f), -1);
    }

    private int confetti(int i) {
        int[] c = {0xFFFF4081, 0xFFFFEB3B, 0xFF69F0AE, 0xFF40C4FF, 0xFFE040FB};
        return c[i % c.length];
    }

    private void puddle(float x, float y, float size, int color, boolean floor) {
        if (decals.size() > 300) decals.remove(0);
        Decal d = new Decal();
        d.kind = DROP;
        d.color = color;
        d.x = x;
        d.y = y;
        d.size = size;
        decals.add(d);
    }

    public void landPuff(float x, float y, int color) {
        for (int i = 0; i < 5; i++) add(DUST, x + rf(-16, 16), y - 2, rf(-90, 90), rf(-60, -10), color, rf(8, 14), rf(0.3f, 0.5f), -1);
    }

    public void pages(float x, float y) {
        for (int i = 0; i < 4; i++) { P q = add(PAGE, x, y - 20, rf(-160, 160), rf(-380, -160), 0xFFFFFDE7, rf(10, 14), 1.6f, y); q.settles = true; }
    }

    public void hearts(float x, float y) {
        for (int i = 0; i < 5; i++) add(HEART, x + rf(-20, 20), y, rf(-60, 60), rf(-200, -120), 0xFFFF4081, rf(8, 13), rf(0.9f, 1.4f), -1);
    }

    public void notes(float x, float y) {
        for (int i = 0; i < 3; i++) add(NOTE, x + rf(-20, 20), y, rf(-40, 40), rf(-160, -100), 0xFF7E57C2, rf(10, 14), rf(0.8f, 1.2f), -1);
    }

    public void confettiBurst(float x, float y) {
        for (int i = 0; i < 70; i++) add(CONFETTI, x, y, rf(-700, 700), rf(-1100, -300), confetti(i), rf(6, 10), 2.8f, Room.FLOOR);
    }

    public void sparkles(float x, float y) {
        for (int i = 0; i < 10; i++) add(STAR, x, y, rf(-200, 200), rf(-260, -40), 0xFFFFF59D, rf(4, 7), rf(0.5f, 0.9f), -1);
    }

    public void popup(float x, float y, String text, int color, float size) {
        Popup q = new Popup();
        q.text = text;
        q.x = x;
        q.y = y;
        q.life = 1.2f;
        q.color = color;
        q.size = size;
        pops.add(q);
    }

    public void update(float dt) {
        for (int i = parts.size() - 1; i >= 0; i--) {
            P q = parts.get(i);
            q.life -= dt;
            boolean floaty = q.kind == DUST || q.kind == FLOUR || q.kind == HEART || q.kind == STAR || q.kind == NOTE;
            if (floaty) {
                q.vx *= (1 - dt * 3);
                q.vy *= (1 - dt * 3);
                if (q.kind == FLOUR) q.size += dt * 20;
            } else {
                float g = q.kind == PAGE || q.kind == LEAF || q.kind == CONFETTI ? 700 : 2200;
                q.vy += g * dt;
                if (q.kind == PAGE || q.kind == LEAF || q.kind == CONFETTI) {
                    q.vx *= (1 - dt * 1.5f);
                    q.vy = Math.min(q.vy, 220);
                    q.x += (float) Math.sin(q.life * 6) * 40 * dt;
                }
            }
            float y0 = q.y;
            q.x += q.vx * dt;
            q.y += q.vy * dt;
            q.a += q.va * dt;
            if (!floaty && q.vy > 0) {
                // land on the first surface below
                float fy = -1;
                for (Room.Surface s : surfaces) {
                    if (q.x < s.x1 || q.x > s.x2) continue;
                    if (s.y >= y0 && s.y <= q.y && (fy < 0 || s.y < fy)) fy = s.y;
                }
                if (fy >= 0) {
                    q.y = fy;
                    if (Math.abs(q.vy) > 250 && q.kind != PAGE && q.kind != LEAF) {
                        q.vy = -q.vy * 0.3f;
                        q.vx *= 0.6f;
                    } else {
                        if (q.settles && q.kind != SPARK) {
                            settle(q);
                            parts.remove(i);
                            continue;
                        }
                        q.vy = 0;
                        q.vx *= 0.5f;
                    }
                }
            }
            if (q.x < 0 || q.x > Room.W) q.vx = -q.vx * 0.5f;
            if (q.life <= 0) {
                if (q.settles) settle(q);
                parts.remove(i);
            }
        }
        for (int i = pops.size() - 1; i >= 0; i--) {
            Popup q = pops.get(i);
            q.life -= dt;
            q.y -= dt * 90;
            if (q.life <= 0) pops.remove(i);
        }
    }

    private void settle(P q) {
        if (decals.size() > 320) decals.remove(0);
        Decal d = new Decal();
        d.kind = q.kind;
        d.color = q.color;
        d.x = q.x;
        float sy = Room.FLOOR;
        for (Room.Surface s : surfaces) if (q.x >= s.x1 && q.x <= s.x2 && s.y >= q.y - 2 && s.y < sy) sy = s.y;
        d.y = sy;
        d.size = q.size;
        d.a = q.a;
        d.shape = q.shape;
        decals.add(d);
    }

    /** Mess that stays (puddles, shards, coins). Drawn before items. */
    public void drawDecals(Canvas c) {
        for (Decal d : decals) {
            if (d.kind == DROP) {
                p.setColor(d.color);
                Gfx.oval(c, p, d.x, d.y + 3, d.size / 2, Math.max(4, d.size * 0.07f));
                p.setColor(0x33FFFFFF);
                Gfx.oval(c, p, d.x - d.size * 0.12f, d.y + 1, d.size * 0.15f, 2);
            } else {
                c.save();
                c.translate(d.x, d.y - d.size * 0.3f);
                c.rotate((float) Math.toDegrees(d.a));
                c.scale(1f, 0.5f);
                drawPart(c, d.kind, d.color, d.size, d.shape, 1f);
                c.restore();
            }
        }
    }

    public void draw(Canvas c) {
        for (P q : parts) {
            float alpha = q.kind == DUST || q.kind == FLOUR || q.kind == SPARK || q.kind == HEART || q.kind == STAR || q.kind == NOTE ? Math.min(1f, q.life / q.max * 1.5f) : 1f;
            c.save();
            c.translate(q.x, q.y);
            c.rotate((float) Math.toDegrees(q.a));
            drawPart(c, q.kind, q.color, q.size, q.shape, alpha);
            c.restore();
        }
    }

    private void drawPart(Canvas c, int kind, int color, float size, float[] shape, float alpha) {
        p.setColor(Gfx.alpha(color, (int) ((color >>> 24) * alpha)));
        switch (kind) {
            case SHARD:
                if (shape != null) {
                    path.reset();
                    path.moveTo(shape[0], shape[1]);
                    for (int i = 2; i < shape.length; i += 2) path.lineTo(shape[i], shape[i + 1]);
                    path.close();
                    c.drawPath(path, p);
                    p.setColor(Gfx.alpha(0xFFFFFFFF, (int) (90 * alpha)));
                    c.drawLine(shape[0], shape[1], shape[2], shape[3], p);
                }
                break;
            case DROP:
            case DUST:
            case FLOUR:
                c.drawCircle(0, 0, size, p);
                break;
            case SPARK:
                c.drawRect(-size * 2, -size / 2, size * 2, size / 2, p);
                break;
            case COIN:
                Gfx.oval(c, p, 0, 0, size, size * 0.9f);
                p.setColor(Gfx.alpha(0xFFFFF59D, (int) (255 * alpha)));
                Gfx.oval(c, p, -size * 0.2f, -size * 0.2f, size * 0.4f, size * 0.35f);
                break;
            case GEM:
                c.drawPath(Gfx.poly(0, -size, size, 0, 0, size, -size, 0), p);
                break;
            case PAGE:
                c.drawRect(-size, -size * 0.7f, size, size * 0.7f, p);
                p.setColor(Gfx.alpha(0xFF90A4AE, (int) (200 * alpha)));
                for (int i = -1; i <= 1; i++) c.drawRect(-size * 0.7f, i * size * 0.3f, size * 0.7f, i * size * 0.3f + 1.5f, p);
                break;
            case LEAF:
                Gfx.oval(c, p, 0, 0, size * 0.45f, size);
                break;
            case CONFETTI:
                c.drawRect(-size * 0.6f, -size * 0.3f, size * 0.6f, size * 0.3f, p);
                break;
            case HEART:
                c.drawCircle(-size * 0.5f, 0, size * 0.6f, p);
                c.drawCircle(size * 0.5f, 0, size * 0.6f, p);
                c.drawPath(Gfx.poly(-size * 1.05f, size * 0.2f, size * 1.05f, size * 0.2f, 0, size * 1.3f), p);
                break;
            case STAR:
                Gfx.star(c, p, 0, 0, size, 4, 0.35f);
                break;
            case NOTE:
                c.drawCircle(0, size * 0.5f, size * 0.45f, p);
                c.drawRect(size * 0.3f, -size, size * 0.45f, size * 0.5f, p);
                break;
        }
    }

    public void drawPopups(Canvas c) {
        for (Popup q : pops) {
            float k = Math.min(1f, q.life / 1.2f);
            float sc = q.life > 1.0f ? 1f + (q.life - 1.0f) * 2.5f : 1f;
            tp.setTextSize(q.size * sc);
            tp.setStyle(Paint.Style.STROKE);
            tp.setStrokeWidth(q.size * 0.18f);
            tp.setColor(Gfx.alpha(0xFF3E2723, (int) (255 * k)));
            c.drawText(q.text, q.x, q.y, tp);
            tp.setStyle(Paint.Style.FILL);
            tp.setColor(Gfx.alpha(q.color, (int) (255 * k)));
            c.drawText(q.text, q.x, q.y, tp);
        }
    }

    public void clear() {
        parts.clear();
        pops.clear();
    }
}
