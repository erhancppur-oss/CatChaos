package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import com.catchaos.game.engine.Breed;
import com.catchaos.game.engine.Hat;

import static com.catchaos.game.view.Gfx.*;

/** Draws the cat in many poses, all from vector shapes. Local coordinates face right, feet at y = 0. */
public final class CatPainter {
    public static final int STAND = 0, WALK = 1, SIT = 2, CROUCH = 3, JUMP = 4, SWAT = 5, SWEEP = 6, MEOW = 7,
            CAUGHT = 8, HAPPY = 9, LOAF = 10, LICK = 11, STARE = 12, PEEK = 13;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint o = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path body = new Path();
    private final Path tmp = new Path();

    // pose inputs
    public float walk, tail, t, jumpK, squash;
    public boolean blink;

    public CatPainter() {
        o.setStyle(Paint.Style.STROKE);
        o.setStrokeJoin(Paint.Join.ROUND);
        o.setStrokeCap(Paint.Cap.ROUND);
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    private int outline(Breed b) { return shade(b.dark, 0.55f); }

    /** Main entry. (x, y) = feet in world coordinates. */
    public void draw(Canvas c, float x, float y, float scale, int facing, int pose, Breed b, Hat hat) {
        c.save();
        c.translate(x, y);
        float sq = squash;
        c.scale(facing * scale * (1 + sq * 0.12f), scale * (1 - sq * 0.12f));
        shadowUnder(c, pose);
        switch (pose) {
            case SIT: case MEOW: case CAUGHT: case HAPPY: case LICK: case STARE:
                sitting(c, pose, b, hat);
                break;
            case LOAF:
                loaf(c, b, hat);
                break;
            case PEEK:
                peek(c, b, hat);
                break;
            default:
                standing(c, pose, b, hat);
                break;
        }
        c.restore();
    }

    private void shadowUnder(Canvas c, int pose) {
        if (pose == JUMP || pose == PEEK) return;
        Gfx.shadow(c, p, 0, 2, 62, 9, 80);
    }

    // ---------------- helpers ----------------

    private void fillBody(Canvas c, Path path, Breed b, float top, float bottom) {
        o.setColor(outline(b));
        o.setStrokeWidth(5f);
        c.drawPath(path, o);
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, top, 0, bottom, shade(b.base, 1.1f), shade(b.base, 0.86f), Shader.TileMode.CLAMP));
        c.drawPath(path, p);
        p.setShader(null);
    }

    private void leg(Canvas c, float x0, float y0, float x1, float y1, float w, int color, Breed b, boolean far, boolean pawLight) {
        int col = far ? shade(color, 0.8f) : color;
        o.setColor(outline(b));
        o.setStrokeWidth(w + 5);
        c.drawLine(x0, y0, x1, y1, o);
        s.setColor(col);
        s.setStrokeWidth(w);
        c.drawLine(x0, y0, x1, y1, s);
        // paw
        int paw = pawLight ? (far ? shade(b.belly, 0.85f) : b.belly) : col;
        if (b.points) paw = far ? shade(b.dark, 0.85f) : b.dark;
        p.setColor(outline(b));
        oval(c, p, x1 + 3, y1 - 2, w * 0.72f + 2.5f, w * 0.45f + 2.5f);
        p.setColor(paw);
        oval(c, p, x1 + 3, y1 - 2, w * 0.72f, w * 0.45f);
    }

    private void tail(Canvas c, Path path, Breed b, float width) {
        float wdt = b.hairless ? width * 0.6f : (b.fluffy ? width * 1.6f : width);
        o.setColor(outline(b));
        o.setStrokeWidth(wdt + 5);
        c.drawPath(path, o);
        s.setColor(b.points || b.pattern == 0 && b == Breed.NINJA ? b.dark : (b.tux ? b.base : b.base));
        if (b.points) s.setColor(b.dark);
        s.setStrokeWidth(wdt);
        c.drawPath(path, s);
        if (b.tabby) {
            // rings
            s.setColor(b.dark);
            s.setStrokeWidth(wdt);
            s.setPathEffect(new android.graphics.DashPathEffect(new float[]{7, 13}, 0));
            c.drawPath(path, s);
            s.setPathEffect(null);
        }
        if (b.patches) {
            s.setColor(b.accent);
            s.setStrokeWidth(wdt);
            s.setPathEffect(new android.graphics.DashPathEffect(new float[]{22, 30}, 0));
            c.drawPath(path, s);
            s.setPathEffect(null);
        }
    }

    /** The cat's head. (hx, hy) centre, r radius. look: 0 profile/three-quarter, 1 facing the camera. */
    private void head(Canvas c, float hx, float hy, float r, Breed b, Hat hat, int mood, float tilt) {
        c.save();
        c.rotate(tilt, hx, hy);
        boolean front = mood == STARE || mood == CAUGHT || mood == HAPPY;
        boolean flat = mood == CAUGHT || b.fold;
        float earScale = b.hairless ? 1.35f : 1f;
        // ears
        int earCol = b.points ? b.dark : b.base;
        if (b.patches) earCol = b.dark;
        float ex1 = front ? hx - r * 0.62f : hx - r * 0.45f;
        float ex2 = front ? hx + r * 0.62f : hx + r * 0.42f;
        for (int k = 0; k < 2; k++) {
            float ex = k == 0 ? ex1 : ex2;
            float dir = k == 0 ? -1 : 1;
            tmp.reset();
            if (flat) {
                tmp.moveTo(ex - r * 0.3f, hy - r * 0.6f);
                tmp.lineTo(ex + dir * r * 0.75f - (front ? 0 : r * 0.3f), hy - r * 0.62f);
                tmp.lineTo(ex + r * 0.3f, hy - r * 0.78f);
            } else {
                tmp.moveTo(ex - r * 0.36f * earScale, hy - r * 0.62f);
                tmp.lineTo(ex + dir * r * 0.08f, hy - r * (1.42f * earScale));
                tmp.lineTo(ex + r * 0.36f * earScale, hy - r * 0.7f);
            }
            tmp.close();
            o.setColor(outline(b));
            o.setStrokeWidth(5);
            c.drawPath(tmp, o);
            p.setColor(k == 0 && !front ? shade(earCol, 0.85f) : earCol);
            c.drawPath(tmp, p);
            if (!flat) {
                tmp.reset();
                tmp.moveTo(ex - r * 0.2f * earScale, hy - r * 0.72f);
                tmp.lineTo(ex + dir * r * 0.06f, hy - r * 1.22f * earScale);
                tmp.lineTo(ex + r * 0.2f * earScale, hy - r * 0.76f);
                tmp.close();
                p.setColor(0xFFF8A5B5);
                c.drawPath(tmp, p);
            }
        }
        // head shape
        body.reset();
        float rx = r * (b.fluffy ? 1.18f : 1.1f), ry = r * (b.fluffy ? 1.0f : 0.95f);
        Gfx.R.set(hx - rx, hy - ry, hx + rx, hy + ry);
        body.addOval(Gfx.R, Path.Direction.CW);
        if (!front) {
            // muzzle sticks out a bit in profile
            Gfx.R.set(hx + r * 0.35f, hy - r * 0.1f, hx + r * 1.25f, hy + r * 0.62f);
            body.addOval(Gfx.R, Path.Direction.CW);
        }
        fillBody(c, body, b, hy - ry, hy + ry);
        c.save();
        c.clipPath(body);
        // markings
        switch (b.pattern) {
            case 1: {
                s.setColor(b.dark);
                s.setStrokeWidth(r * 0.12f);
                float fx = front ? hx : hx + r * 0.15f;
                c.drawLine(fx - r * 0.25f, hy - r * 0.95f, fx - r * 0.18f, hy - r * 0.55f, s);
                c.drawLine(fx, hy - r, fx, hy - r * 0.6f, s);
                c.drawLine(fx + r * 0.25f, hy - r * 0.95f, fx + r * 0.18f, hy - r * 0.55f, s);
                c.drawLine(hx - rx, hy - r * 0.05f, hx - rx * 0.6f, hy, s);
                c.drawLine(hx - rx, hy + r * 0.25f, hx - rx * 0.62f, hy + r * 0.22f, s);
                break;
            }
            case 2: {
                p.setColor(b.belly);
                float mx = front ? hx : hx + r * 0.55f;
                oval(c, p, mx, hy + r * 0.45f, r * 0.6f, r * 0.55f);
                c.drawPath(poly(mx - r * 0.15f, hy + r * 0.1f, mx, hy - r * 0.6f, mx + r * 0.15f, hy + r * 0.1f), p);
                break;
            }
            case 3: {
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(front ? hx : hx + r * 0.55f, hy + r * 0.25f, r * 0.85f, b.dark, alpha(b.dark, 0), Shader.TileMode.CLAMP));
                c.drawCircle(front ? hx : hx + r * 0.55f, hy + r * 0.25f, r * 0.85f, p);
                p.setShader(null);
                break;
            }
            case 4: {
                p.setColor(b.accent);
                oval(c, p, hx - r * 0.55f, hy - r * 0.45f, r * 0.6f, r * 0.55f);
                p.setColor(b.dark);
                oval(c, p, hx + r * 0.5f, hy - r * 0.6f, r * 0.45f, r * 0.4f);
                break;
            }
            case 7: {
                p.setColor(b.dark);
                for (int k = 0; k < 5; k++) oval(c, p, hx - r * 0.6f + k * r * 0.3f, hy - r * (0.7f - (k % 2) * 0.15f), r * 0.09f, r * 0.07f);
                break;
            }
            case 8: {
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(hx - r * 0.3f, hy - r * 0.3f, r * 1.1f, alpha(b.accent, 150), alpha(b.accent, 0), Shader.TileMode.CLAMP));
                c.drawCircle(hx - r * 0.3f, hy - r * 0.3f, r * 1.1f, p);
                p.setShader(null);
                p.setColor(0xFFFFFFFF);
                for (int k = 0; k < 6; k++) Gfx.star(c, p, hx - r * 0.8f + (k * 37 % 17) / 17f * r * 1.6f, hy - r * 0.9f + (k * 23 % 11) / 11f * r * 0.9f, r * 0.07f + (k % 2) * r * 0.04f, 4, 0.35f);
                break;
            }
            case 5: {
                s.setColor(shade(b.base, 0.8f));
                s.setStrokeWidth(2.5f);
                for (int k = 0; k < 3; k++) {
                    tmp.reset();
                    float yy = hy - r * (0.75f - k * 0.16f);
                    tmp.moveTo(hx - r * 0.4f, yy);
                    tmp.quadTo(hx + (front ? 0 : r * 0.2f), yy - r * 0.08f, hx + r * 0.5f, yy);
                    c.drawPath(tmp, s);
                }
                break;
            }
        }
        c.restore();
        // cheeks / muzzle
        float mx = front ? hx : hx + r * 0.82f;
        float my = hy + r * 0.28f;
        p.setColor(b.points ? shade(b.dark, 1.2f) : alpha(b.belly, 235));
        if (!b.tux) {
            oval(c, p, mx - r * 0.2f, my, r * 0.26f, r * 0.2f);
            oval(c, p, mx + r * 0.2f, my, r * 0.26f, r * 0.2f);
        }
        // blush
        p.setColor(0x44FF6F91);
        if (front) {
            oval(c, p, hx - r * 0.6f, hy + r * 0.25f, r * 0.18f, r * 0.11f);
            oval(c, p, hx + r * 0.6f, hy + r * 0.25f, r * 0.18f, r * 0.11f);
        } else oval(c, p, hx + r * 0.35f, hy + r * 0.3f, r * 0.2f, r * 0.12f);
        // nose
        p.setColor(b.pattern == 0 && b == Breed.NINJA ? 0xFF555560 : 0xFFF06292);
        float nx = front ? hx : hx + r * 0.98f, ny = hy + r * 0.08f;
        c.drawPath(poly(nx - r * 0.12f, ny - r * 0.06f, nx + r * 0.12f, ny - r * 0.06f, nx, ny + r * 0.08f), p);
        // mouth
        s.setColor(outline(b));
        s.setStrokeWidth(2.2f);
        if (mood == MEOW || mood == CAUGHT) {
            p.setColor(0xFF7A1F2B);
            oval(c, p, nx - (front ? 0 : r * 0.08f), ny + r * 0.32f, r * 0.17f, r * (mood == MEOW ? 0.22f : 0.12f));
            p.setColor(0xFFFF8A9B);
            oval(c, p, nx - (front ? 0 : r * 0.08f), ny + r * 0.4f, r * 0.1f, r * 0.07f);
            if (mood == CAUGHT) {
                p.setColor(0xFFFFFFFF);
                c.drawPath(poly(nx - r * 0.14f, ny + r * 0.24f, nx - r * 0.08f, ny + r * 0.24f, nx - r * 0.11f, ny + r * 0.34f), p);
                c.drawPath(poly(nx + r * 0.08f, ny + r * 0.24f, nx + r * 0.14f, ny + r * 0.24f, nx + r * 0.11f, ny + r * 0.34f), p);
            }
        } else {
            tmp.reset();
            tmp.moveTo(nx - r * 0.2f, ny + r * 0.22f);
            tmp.quadTo(nx - r * 0.1f, ny + r * 0.3f, nx, ny + r * 0.12f);
            tmp.quadTo(nx + r * 0.1f, ny + r * 0.3f, nx + r * 0.2f, ny + r * 0.22f);
            c.drawPath(tmp, s);
            if (mood == LICK) {
                p.setColor(0xFFFF8A9B);
                oval(c, p, nx + r * 0.05f, ny + r * 0.3f, r * 0.08f, r * 0.12f);
            }
        }
        // eyes
        boolean closed = blink || mood == HAPPY || mood == LICK;
        if (front) {
            eye(c, hx - r * 0.42f, hy - r * 0.2f, r * (mood == STARE ? 0.27f : 0.24f), b, closed, mood);
            eye(c, hx + r * 0.42f, hy - r * 0.2f, r * (mood == STARE ? 0.27f : 0.24f), b, closed, mood);
        } else {
            eye(c, hx + r * 0.12f, hy - r * 0.22f, r * 0.19f, b, closed, mood);
            eye(c, hx + r * 0.66f, hy - r * 0.24f, r * 0.24f, b, closed, mood);
        }
        // whiskers
        s.setColor(0xCCFFFFFF);
        s.setStrokeWidth(1.6f);
        if (b.hairless) s.setStrokeWidth(0.8f);
        for (int k = -1; k <= 1; k++) {
            if (front) {
                c.drawLine(hx - r * 0.35f, my + k * r * 0.08f, hx - r * 1.45f, my + k * r * 0.22f - r * 0.05f, s);
                c.drawLine(hx + r * 0.35f, my + k * r * 0.08f, hx + r * 1.45f, my + k * r * 0.22f - r * 0.05f, s);
            } else {
                c.drawLine(mx, my + k * r * 0.08f, mx + r * 0.95f, my + k * r * 0.2f - r * 0.06f, s);
            }
        }
        if (mood == CAUGHT) {
            // sweat drop
            p.setColor(0xFF81D4FA);
            c.drawPath(poly(hx - r * 1.1f, hy - r * 0.7f, hx - r * 0.95f, hy - r * 0.35f, hx - r * 1.25f, hy - r * 0.35f), p);
            c.drawCircle(hx - r * 1.1f, hy - r * 0.38f, r * 0.15f, p);
        }
        hat(c, hx, hy, r, hat, front);
        c.restore();
    }

    private void eye(Canvas c, float x, float y, float r, Breed b, boolean closed, int mood) {
        if (closed) {
            s.setColor(outline(b));
            s.setStrokeWidth(r * 0.35f);
            tmp.reset();
            tmp.moveTo(x - r, y);
            if (mood == HAPPY) tmp.quadTo(x, y - r * 1.3f, x + r, y);
            else tmp.quadTo(x, y + r * 0.8f, x + r, y);
            c.drawPath(tmp, s);
            return;
        }
        p.setColor(outline(b));
        oval(c, p, x, y, r * 1.12f, r * 1.25f);
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(x, y + r * 0.3f, r * 1.2f, shade(b.eye, 1.25f), shade(b.eye, 0.75f), Shader.TileMode.CLAMP));
        oval(c, p, x, y, r, r * 1.12f);
        p.setShader(null);
        p.setColor(0xFF111111);
        if (mood == STARE || mood == SIT) oval(c, p, x, y + r * 0.05f, r * 0.72f, r * 0.85f);     // big innocent pupils
        else if (mood == CAUGHT) c.drawCircle(x, y, r * 0.28f, p);
        else oval(c, p, x, y, r * 0.22f, r * 0.85f);                                               // slit
        p.setColor(0xEEFFFFFF);
        c.drawCircle(x - r * 0.3f, y - r * 0.38f, r * 0.3f, p);
        c.drawCircle(x + r * 0.28f, y + r * 0.32f, r * 0.13f, p);
    }

    private void hat(Canvas c, float hx, float hy, float r, Hat hat, boolean front) {
        if (hat == null || hat == Hat.NONE) return;
        float top = hy - r * 0.9f;
        switch (hat) {
            case BOW:
                p.setColor(0xFFFF4081);
                float bx = hx - r * 0.55f, by = hy - r * 0.95f;
                c.drawPath(poly(bx, by, bx - r * 0.45f, by - r * 0.3f, bx - r * 0.45f, by + r * 0.3f), p);
                c.drawPath(poly(bx, by, bx + r * 0.45f, by - r * 0.3f, bx + r * 0.45f, by + r * 0.3f), p);
                p.setColor(0xFFC51162);
                c.drawCircle(bx, by, r * 0.13f, p);
                break;
            case PARTY: {
                tmp.reset();
                tmp.moveTo(hx - r * 0.45f, top + r * 0.1f);
                tmp.lineTo(hx + r * 0.45f, top + r * 0.1f);
                tmp.lineTo(hx + r * 0.1f, top - r * 1.2f);
                tmp.close();
                p.setColor(0xFF000000);
                p.setShader(new LinearGradient(hx - r, 0, hx + r, 0, new int[]{0xFF42A5F5, 0xFFFFEB3B, 0xFFEC407A, 0xFF66BB6A}, null, Shader.TileMode.MIRROR));
                c.drawPath(tmp, p);
                p.setShader(null);
                p.setColor(0xFFFFEB3B);
                c.drawCircle(hx + r * 0.1f, top - r * 1.2f, r * 0.15f, p);
                break;
            }
            case CROWN: {
                p.setColor(0xFF000000);
                p.setShader(new LinearGradient(0, top - r * 0.6f, 0, top + r * 0.2f, 0xFFFFF176, 0xFFFFA000, Shader.TileMode.CLAMP));
                c.drawPath(poly(hx - r * 0.55f, top + r * 0.15f, hx - r * 0.6f, top - r * 0.5f, hx - r * 0.3f, top - r * 0.15f, hx, top - r * 0.65f,
                        hx + r * 0.3f, top - r * 0.15f, hx + r * 0.6f, top - r * 0.5f, hx + r * 0.55f, top + r * 0.15f), p);
                p.setShader(null);
                p.setColor(0xFFE53935);
                c.drawCircle(hx, top - r * 0.05f, r * 0.1f, p);
                p.setColor(0xFF1E88E5);
                c.drawCircle(hx - r * 0.33f, top + r * 0.02f, r * 0.07f, p);
                c.drawCircle(hx + r * 0.33f, top + r * 0.02f, r * 0.07f, p);
                break;
            }
            case PIRATE: {
                p.setColor(0xFF212121);
                tmp.reset();
                tmp.moveTo(hx - r * 0.95f, top + r * 0.2f);
                tmp.quadTo(hx, top - r * 1.1f, hx + r * 0.95f, top + r * 0.2f);
                tmp.quadTo(hx, top - r * 0.1f, hx - r * 0.95f, top + r * 0.2f);
                c.drawPath(tmp, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(hx, top - r * 0.3f, r * 0.13f, p);
                s.setColor(0xFFFFFFFF);
                s.setStrokeWidth(2);
                c.drawLine(hx - r * 0.18f, top - r * 0.12f, hx + r * 0.18f, top - r * 0.02f, s);
                c.drawLine(hx + r * 0.18f, top - r * 0.12f, hx - r * 0.18f, top - r * 0.02f, s);
                p.setColor(0xFFFFD54F);
                c.drawRect(hx - r * 0.85f, top + r * 0.1f, hx + r * 0.85f, top + r * 0.18f, p);
                break;
            }
            case NINJA: {
                p.setColor(0xFFD32F2F);
                float y = hy - r * 0.55f;
                Gfx.rrect(c, p, hx - r * 1.08f, y - r * 0.14f, hx + r * 1.08f, y + r * 0.14f, r * 0.1f);
                float wv = (float) Math.sin(t * 9) * r * 0.15f;
                c.drawPath(poly(hx - r * 1.0f, y, hx - r * 1.7f, y - r * 0.3f + wv, hx - r * 1.65f, y + wv), p);
                c.drawPath(poly(hx - r * 1.0f, y + r * 0.05f, hx - r * 1.6f, y + r * 0.35f - wv, hx - r * 1.5f, y + r * 0.5f - wv), p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(hx + (front ? 0 : r * 0.2f), y, r * 0.09f, p);
                break;
            }
            case SANTA: {
                p.setColor(0xFFD32F2F);
                tmp.reset();
                tmp.moveTo(hx - r * 0.75f, top + r * 0.2f);
                tmp.quadTo(hx, top - r * 1.2f, hx - r * 1.05f, top - r * 0.6f);
                tmp.lineTo(hx + r * 0.75f, top + r * 0.2f);
                tmp.close();
                c.drawPath(tmp, p);
                p.setColor(0xFFFFFFFF);
                Gfx.rrect(c, p, hx - r * 0.85f, top + r * 0.05f, hx + r * 0.85f, top + r * 0.35f, r * 0.15f);
                c.drawCircle(hx - r * 1.05f, top - r * 0.6f, r * 0.2f, p);
                break;
            }
            case CHEF: {
                p.setColor(0xFFFFFFFF);
                c.drawRect(hx - r * 0.5f, top - r * 0.5f, hx + r * 0.5f, top + r * 0.2f, p);
                c.drawCircle(hx - r * 0.35f, top - r * 0.65f, r * 0.35f, p);
                c.drawCircle(hx + r * 0.35f, top - r * 0.65f, r * 0.35f, p);
                c.drawCircle(hx, top - r * 0.85f, r * 0.4f, p);
                s.setColor(0x22000000);
                s.setStrokeWidth(2);
                c.drawLine(hx - r * 0.5f, top + r * 0.05f, hx + r * 0.5f, top + r * 0.05f, s);
                break;
            }
            case SHADES: {
                p.setColor(0xFF111111);
                float y = hy - r * 0.2f;
                if (front) {
                    Gfx.rrect(c, p, hx - r * 0.8f, y - r * 0.2f, hx - r * 0.1f, y + r * 0.22f, r * 0.12f);
                    Gfx.rrect(c, p, hx + r * 0.1f, y - r * 0.2f, hx + r * 0.8f, y + r * 0.22f, r * 0.12f);
                    c.drawRect(hx - r * 0.12f, y - r * 0.1f, hx + r * 0.12f, y - r * 0.02f, p);
                } else {
                    Gfx.rrect(c, p, hx - r * 0.05f, y - r * 0.2f, hx + r * 0.95f, y + r * 0.22f, r * 0.12f);
                    c.drawRect(hx - r * 0.8f, y - r * 0.1f, hx, y - r * 0.02f, p);
                }
                p.setColor(0x66FFFFFF);
                c.drawRect(hx + r * 0.15f, y - r * 0.15f, hx + r * 0.3f, y - r * 0.05f, p);
                break;
            }
            case WIZARD: {
                tmp.reset();
                tmp.moveTo(hx - r * 0.9f, top + r * 0.2f);
                tmp.lineTo(hx + r * 0.9f, top + r * 0.2f);
                tmp.lineTo(hx + r * 0.25f, top - r * 1.5f);
                tmp.close();
                p.setColor(0xFF5E35B1);
                c.drawPath(tmp, p);
                p.setColor(0xFF4527A0);
                Gfx.oval(c, p, hx, top + r * 0.2f, r * 1.05f, r * 0.18f);
                p.setColor(0xFFFFEB3B);
                Gfx.star(c, p, hx - r * 0.1f, top - r * 0.4f, r * 0.18f, 5, 0.45f);
                Gfx.star(c, p, hx + r * 0.25f, top - r * 0.95f, r * 0.12f, 5, 0.45f);
                break;
            }
            case BEANIE: {
                p.setColor(0xFF26A69A);
                Gfx.R.set(hx - r * 0.85f, top - r * 0.55f, hx + r * 0.85f, top + r * 0.55f);
                c.drawArc(Gfx.R, 180, 180, true, p);
                p.setColor(0xFF00796B);
                Gfx.rrect(c, p, hx - r * 0.9f, top - r * 0.05f, hx + r * 0.9f, top + r * 0.2f, r * 0.1f);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(hx, top - r * 0.6f, r * 0.17f, p);
                break;
            }
            case FLOWERS: {
                int[] fc = {0xFFFF4081, 0xFFFFEB3B, 0xFF7C4DFF, 0xFFFF7043, 0xFF40C4FF};
                for (int k = 0; k < 5; k++) {
                    float fx = hx - r * 0.8f + k * r * 0.4f, fy = top + r * 0.05f - (float) Math.sin(k * 0.8f) * r * 0.12f;
                    p.setColor(fc[k]);
                    for (int q = 0; q < 5; q++) {
                        double a = q * Math.PI * 2 / 5;
                        c.drawCircle(fx + (float) Math.cos(a) * r * 0.1f, fy + (float) Math.sin(a) * r * 0.1f, r * 0.09f, p);
                    }
                    p.setColor(0xFFFFF59D);
                    c.drawCircle(fx, fy, r * 0.06f, p);
                }
                break;
            }
            case HEADPHONES: {
                s.setColor(0xFF263238);
                s.setStrokeWidth(r * 0.14f);
                Gfx.R.set(hx - r * 0.95f, top - r * 0.6f, hx + r * 0.95f, top + r * 1.0f);
                c.drawArc(Gfx.R, 190, 160, false, s);
                p.setColor(0xFFE53935);
                Gfx.oval(c, p, hx - r * 0.95f, hy - r * 0.05f, r * 0.2f, r * 0.3f);
                Gfx.oval(c, p, hx + r * 0.95f, hy - r * 0.05f, r * 0.2f, r * 0.3f);
                break;
            }
            case COWBOY: {
                p.setColor(0xFF8D6E63);
                Gfx.oval(c, p, hx, top + r * 0.12f, r * 1.25f, r * 0.2f);
                p.setColor(0xFF795548);
                Gfx.rrect(c, p, hx - r * 0.55f, top - r * 0.6f, hx + r * 0.55f, top + r * 0.12f, r * 0.25f);
                p.setColor(0xFF4E342E);
                c.drawRect(hx - r * 0.56f, top - r * 0.08f, hx + r * 0.56f, top + r * 0.04f, p);
                break;
            }
            case TOP_HAT: {
                p.setColor(0xFF212121);
                Gfx.oval(c, p, hx, top + r * 0.1f, r * 0.95f, r * 0.16f);
                c.drawRect(hx - r * 0.55f, top - r * 1.0f, hx + r * 0.55f, top + r * 0.1f, p);
                p.setColor(0xFFC62828);
                c.drawRect(hx - r * 0.56f, top - r * 0.15f, hx + r * 0.56f, top + r * 0.02f, p);
                break;
            }
            case HALO: {
                float fl = (float) Math.sin(t * 3) * r * 0.06f;
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(hx, top - r * 0.55f + fl, r * 1.1f, 0x66FFF59D, 0x00FFF59D, Shader.TileMode.CLAMP));
                c.drawCircle(hx, top - r * 0.55f + fl, r * 1.1f, p);
                p.setShader(null);
                s.setColor(0xFFFFD54F);
                s.setStrokeWidth(r * 0.12f);
                Gfx.oval(c, s, hx, top - r * 0.55f + fl, r * 0.6f, r * 0.16f);
                break;
            }
            case DEVIL: {
                p.setColor(0xFFD50000);
                c.drawPath(poly(hx - r * 0.65f, top + r * 0.1f, hx - r * 0.35f, top + r * 0.05f, hx - r * 0.75f, top - r * 0.55f), p);
                c.drawPath(poly(hx + r * 0.65f, top + r * 0.1f, hx + r * 0.35f, top + r * 0.05f, hx + r * 0.75f, top - r * 0.55f), p);
                break;
            }
            case UNICORN: {
                p.setColor(0xFF000000);
                p.setShader(new LinearGradient(hx, top + r * 0.1f, hx, top - r * 1.1f, 0xFFF8BBD0, 0xFFFFF59D, Shader.TileMode.CLAMP));
                c.drawPath(poly(hx - r * 0.18f, top + r * 0.12f, hx + r * 0.18f, top + r * 0.12f, hx + r * 0.05f, top - r * 1.05f), p);
                p.setShader(null);
                s.setColor(0xFFE1BEE7);
                s.setStrokeWidth(r * 0.04f);
                for (int k = 1; k < 4; k++) c.drawLine(hx - r * 0.17f + k * r * 0.04f, top - k * r * 0.25f + r * 0.1f, hx + r * 0.17f - k * r * 0.04f, top - k * r * 0.25f, s);
                break;
            }
            default:
                break;
        }
    }

    /** Stripes / patches clipped to a body path. */
    private void bodyPattern(Canvas c, Path path, Breed b, float l, float t, float r, float btm, boolean sit) {
        c.save();
        c.clipPath(path);
        // belly
        p.setColor(b.belly);
        if (b.tux) {
            if (sit) oval(c, p, r - (r - l) * 0.3f, btm - (btm - t) * 0.35f, (r - l) * 0.32f, (btm - t) * 0.55f);
            else oval(c, p, (l + r) / 2 + (r - l) * 0.15f, btm, (r - l) * 0.38f, (btm - t) * 0.45f);
        } else if (!b.patches && !b.fluffy && b.pattern != 0) {
            p.setColor(alpha(b.belly, 200));
            if (sit) oval(c, p, r - (r - l) * 0.25f, btm - (btm - t) * 0.3f, (r - l) * 0.25f, (btm - t) * 0.45f);
            else oval(c, p, (l + r) / 2, btm + (btm - t) * 0.1f, (r - l) * 0.42f, (btm - t) * 0.42f);
        }
        switch (b.pattern) {
            case 1:
                s.setColor(alpha(b.dark, 210));
                s.setStrokeWidth((r - l) * 0.07f);
                for (int k = 0; k < 5; k++) {
                    float x = l + (r - l) * (0.15f + k * 0.17f);
                    tmp.reset();
                    tmp.moveTo(x - 6, t - 4);
                    tmp.quadTo(x + 8, (t + btm) / 2, x - 2, t + (btm - t) * 0.65f);
                    c.drawPath(tmp, s);
                }
                break;
            case 3:
                p.setColor(0xFF000000);
                p.setShader(new LinearGradient(l, 0, r, 0, alpha(b.dark, 120), 0x00000000, Shader.TileMode.CLAMP));
                c.drawRect(l, t, l + (r - l) * 0.4f, btm, p);
                p.setShader(null);
                break;
            case 4:
                p.setColor(b.accent);
                oval(c, p, l + (r - l) * 0.25f, t + (btm - t) * 0.3f, (r - l) * 0.28f, (btm - t) * 0.4f);
                p.setColor(b.dark);
                oval(c, p, l + (r - l) * 0.7f, t + (btm - t) * 0.2f, (r - l) * 0.2f, (btm - t) * 0.35f);
                oval(c, p, l + (r - l) * 0.5f, btm, (r - l) * 0.12f, (btm - t) * 0.2f);
                break;
            case 7: {
                // leopard-like rosettes
                for (int k = 0; k < 14; k++) {
                    float x = l + (r - l) * ((k * 0.137f + 0.05f) % 0.95f);
                    float y = t + (btm - t) * ((k * 0.291f + 0.12f) % 0.85f);
                    float rr = (r - l) * 0.045f;
                    p.setColor(alpha(b.dark, 220));
                    oval(c, p, x, y, rr * 1.3f, rr);
                    p.setColor(shade(b.base, 0.85f));
                    oval(c, p, x, y, rr * 0.55f, rr * 0.45f);
                }
                break;
            }
            case 8: {
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(l + (r - l) * 0.35f, t + (btm - t) * 0.4f, (r - l) * 0.6f, alpha(b.accent, 170), alpha(b.accent, 0), Shader.TileMode.CLAMP));
                c.drawRect(l, t, r, btm, p);
                p.setShader(new RadialGradient(l + (r - l) * 0.75f, t + (btm - t) * 0.6f, (r - l) * 0.45f, 0x8840C4FF, 0x0040C4FF, Shader.TileMode.CLAMP));
                c.drawRect(l, t, r, btm, p);
                p.setShader(null);
                for (int k = 0; k < 16; k++) {
                    float x = l + (r - l) * ((k * 0.173f + 0.07f) % 0.95f);
                    float y = t + (btm - t) * ((k * 0.317f + 0.1f) % 0.9f);
                    p.setColor(k % 3 == 0 ? 0xFFFFF59D : 0xFFFFFFFF);
                    Gfx.star(c, p, x, y, (r - l) * (k % 3 == 0 ? 0.03f : 0.016f), 4, 0.35f);
                }
                break;
            }
            case 5:
                s.setColor(shade(b.base, 0.82f));
                s.setStrokeWidth(2.5f);
                for (int k = 0; k < 3; k++) {
                    float x = l + (r - l) * (0.55f + k * 0.08f);
                    tmp.reset();
                    tmp.moveTo(x, t + 6);
                    tmp.quadTo(x + 6, (t + btm) / 2, x, btm - 10);
                    c.drawPath(tmp, s);
                }
                break;
        }
        // soft rim light on the back
        p.setColor(0xFF000000);
        p.setShader(new LinearGradient(0, t, 0, t + (btm - t) * 0.4f, 0x33FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
        c.drawRect(l, t, r, btm, p);
        p.setShader(null);
        c.restore();
    }

    private void fluff(Canvas c, Breed b, float cx, float cy, float rx, float ry) {
        if (!b.fluffy) return;
        p.setColor(b.base);
        for (int k = 0; k < 14; k++) {
            double a = k * Math.PI * 2 / 14;
            c.drawCircle(cx + (float) Math.cos(a) * rx, cy + (float) Math.sin(a) * ry, Math.min(rx, ry) * 0.28f, p);
        }
    }

    // ---------------- poses ----------------

    private void standing(Canvas c, int pose, Breed b, Hat hat) {
        boolean walking = pose == WALK;
        float sw = walking ? (float) Math.sin(walk) : 0f;
        float sw2 = walking ? (float) Math.sin(walk + Math.PI) : 0f;
        float bob = walking ? Math.abs((float) Math.sin(walk)) * 3f : 0f;
        float low = pose == CROUCH ? 12f : 0f;
        float tilt = 0f;
        float legLen = 40f - low * 0.6f;
        float stretch = 1f;
        if (pose == JUMP) {
            tilt = jumpK < 0.5f ? -18f * (1 - jumpK * 2) : 22f * (jumpK - 0.5f) * 2;
            stretch = 1.12f;
        }
        c.save();
        c.rotate(tilt, 0, -50);
        float by = -58 + low - bob;
        // tail
        float tw = (float) Math.sin(tail) * 10;
        tmp.reset();
        if (pose == SWEEP) {
            float k = Math.min(1f, t / 0.5f);
            float ang = (float) (Math.PI * (0.1 + 1.0 * Math.sin(k * Math.PI)));
            tmp.moveTo(-52, by - 4);
            tmp.quadTo(-80, by - 10, -52 - (float) Math.cos(ang) * 90, by + 10 - (float) Math.sin(ang) * -30);
        } else if (pose == JUMP) {
            tmp.moveTo(-52, by - 4);
            tmp.quadTo(-100, by - 10, -130, by + 6 + tw);
        } else {
            tmp.moveTo(-52, by - 4);
            tmp.cubicTo(-92, by - 6, -96 + tw, by - 70, -76 + tw * 1.5f, by - 92);
        }
        Path tailPath = new Path(tmp);
        tail(c, tailPath, b, 13);
        // far legs
        int legCol = b.points ? shade(b.base, 0.95f) : b.base;
        boolean light = b.tux || b.fluffy || b.patches;
        if (pose == JUMP) {
            float k = jumpK;
            float ext = k < 0.5f ? 1 : 0.6f;
            leg(c, -34, by + 10, -70 * ext, by + 34 * ext, 13, legCol, b, true, light);
            leg(c, 30, by + 10, 62 + (k > 0.6f ? -10 : 10), by + 30 + (k > 0.6f ? 18 : 0), 12, legCol, b, true, light);
        } else {
            leg(c, -30, by + 14, -30 + sw2 * 12, -legLen * 0.0f, 13, legCol, b, true, light);
            leg(c, 34, by + 12, 34 + sw * 12, 0, 12, legCol, b, true, light);
        }
        // body
        body.reset();
        float bl = -60 * stretch, br = 52 * stretch;
        Gfx.R.set(bl, by - 26, br, by + 26);
        body.addOval(Gfx.R, Path.Direction.CW);
        Gfx.R.set(14, by - 30, 64, by + 22);
        body.addOval(Gfx.R, Path.Direction.CW);
        fluff(c, b, -4, by, 56, 26);
        fillBody(c, body, b, by - 30, by + 26);
        bodyPattern(c, body, b, bl, by - 30, br, by + 26, false);
        // near legs
        if (pose == JUMP) {
            float k = jumpK;
            leg(c, -40, by + 12, -84 * (k < 0.5f ? 1 : 0.7f), by + 30, 14, legCol, b, false, light);
            leg(c, 40, by + 8, 78, by + 22 + (k > 0.6f ? 22 : 0), 13, legCol, b, false, light);
        } else if (pose == SWAT) {
            float k = Math.min(1f, t / 0.18f);
            float back = t > 0.18f ? Math.max(0, 1 - (t - 0.18f) / 0.16f) : k;
            leg(c, -40, by + 14, -40 + sw * 12, 0, 14, legCol, b, false, light);
            leg(c, 44, by + 4, 44 + 46 * back, by + 18 - 30 * back, 13, legCol, b, false, light);
        } else {
            leg(c, -40, by + 14, -40 + sw * 12, 0, 14, legCol, b, false, light);
            leg(c, 40, by + 10, 40 + sw2 * 12, 0, 13, legCol, b, false, light);
        }
        // head
        float hx = 66 * stretch, hy = by - 34;
        int mood = pose == JUMP ? STAND : (pose == SWAT ? SWAT : STAND);
        head(c, hx, hy, 27, b, hat, mood, pose == SWAT ? 8 : (pose == CROUCH ? 6 : 0));
        c.restore();
    }

    private void sitting(Canvas c, int pose, Breed b, Hat hat) {
        float puff = pose == CAUGHT ? 1.12f : 1f;
        float breathe = (float) Math.sin(t * 2.2f) * 1.2f;
        // tail curled on the floor in front
        float tw = (float) Math.sin(tail) * 6;
        tmp.reset();
        if (pose == CAUGHT) {
            tmp.moveTo(-40, -30);
            tmp.cubicTo(-80, -40, -70, -110, -64 + tw, -140);
        } else {
            tmp.moveTo(-42, -14);
            tmp.cubicTo(-70, 0, -10, 6, 34 + tw, -4);
        }
        Path tailPath = new Path(tmp);
        if (pose == CAUGHT) tail(c, tailPath, b, 20);
        int legCol = b.points ? shade(b.base, 0.95f) : b.base;
        boolean light = b.tux || b.fluffy || b.patches;
        // far front leg
        leg(c, 12, -50, 12, 0, 12, legCol, b, true, light);
        body.reset();
        Gfx.R.set(-50 * puff, -72 * puff, 24 * puff, 0);
        body.addOval(Gfx.R, Path.Direction.CW);
        Gfx.R.set(-10 * puff, (-112 + breathe) * puff, 38 * puff, -22);
        body.addOval(Gfx.R, Path.Direction.CW);
        fluff(c, b, -6, -50, 44, 42);
        fillBody(c, body, b, -112, 0);
        bodyPattern(c, body, b, -50 * puff, -112 * puff, 38 * puff, 0, true);
        // haunch line
        s.setColor(alpha(outline(b), 90));
        s.setStrokeWidth(3);
        tmp.reset();
        tmp.moveTo(-36, -8);
        tmp.quadTo(-38, -56, -4, -58);
        c.drawPath(tmp, s);
        if (pose != CAUGHT) tail(c, tailPath, b, 13);
        // near front leg (or licking paw)
        if (pose == LICK) {
            float k = (float) Math.sin(t * 7) * 3;
            leg(c, 26, -66, 46, -96 + k, 13, legCol, b, false, light);
        } else {
            leg(c, 26, -58, 26, 0, 13, legCol, b, false, light);
        }
        float hx = 22, hy = (-128 + breathe) * puff;
        float tilt = pose == MEOW ? -16 : (pose == LICK ? 14 : (pose == STARE ? (float) Math.sin(t * 1.5f) * 6 : 0));
        int mood = pose == SIT ? SIT : pose;
        head(c, hx, hy, 28, b, hat, mood, tilt);
        if (pose == HAPPY) {
            p.setColor(0xFFFF4081);
            float hy2 = -180 - (t * 30) % 40;
            heart(c, 50, hy2, 9);
            heart(c, 74, hy2 + 22, 6);
        }
    }

    private void heart(Canvas c, float x, float y, float r) {
        c.drawCircle(x - r * 0.5f, y, r * 0.6f, p);
        c.drawCircle(x + r * 0.5f, y, r * 0.6f, p);
        c.drawPath(poly(x - r * 1.05f, y + r * 0.2f, x + r * 1.05f, y + r * 0.2f, x, y + r * 1.3f), p);
    }

    private void loaf(Canvas c, Breed b, Hat hat) {
        float breathe = (float) Math.sin(t * 2f) * 1.5f;
        body.reset();
        Gfx.R.set(-58, -52 + breathe, 50, 0);
        body.addOval(Gfx.R, Path.Direction.CW);
        fluff(c, b, -4, -26, 54, 26);
        fillBody(c, body, b, -52, 0);
        bodyPattern(c, body, b, -58, -52, 50, 0, false);
        tmp.reset();
        tmp.moveTo(-50, -10);
        tmp.cubicTo(-70, 4, 0, 6, 30, -2);
        tail(c, new Path(tmp), b, 12);
        p.setColor(b.tux || b.fluffy ? b.belly : b.base);
        oval(c, p, 40, -4, 12, 6);
        blink = blink || ((int) (t * 0.5f)) % 3 == 0;
        head(c, 46, -58, 27, b, hat, LICK == 0 ? SIT : HAPPY, 0);
    }

    /** Only ears and eyes visible above a box edge. */
    private void peek(Canvas c, Breed b, Hat hat) {
        head(c, 0, -76, 28, b, hat, STARE, (float) Math.sin(t * 1.2f) * 5);
    }

    /** Colour sample for UI previews. */
    public static int previewBg(Breed b) {
        return Color.argb(255, 255, 248, 225);
    }
}
