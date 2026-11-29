package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

import com.catchaos.game.engine.Cctv;
import com.catchaos.game.engine.Dog;
import com.catchaos.game.engine.Room;

import static com.catchaos.game.view.Gfx.*;

/** A sleepy golden dog on its cushion, and the wall-mounted security camera with its sweeping cone. */
public final class DogPainter {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private static final int FUR = 0xFFD9A35B, FUR_DARK = 0xFFA8722F, FUR_LIGHT = 0xFFF2D19C, INK = 0xFF4E2E12;

    public DogPainter() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        t.setTextAlign(Paint.Align.CENTER);
    }

    public void draw(Canvas c, Dog d, float time) {
        float x = d.x, f = Room.FLOOR;
        c.save();
        c.translate(x, f);
        c.scale(d.facing, 1);
        // cushion
        shadow(c, p, 0, 4, 120, 14, 90);
        vgrad(p, -34, 0, 0xFFEF5350, 0xFFB71C1C);
        oval(c, p, 0, -12, 118, 22);
        p.setShader(null);
        p.setColor(0x33FFFFFF);
        oval(c, p, -10, -22, 90, 8);
        boolean up = d.state == Dog.AWAKE || d.state == Dog.BARK;
        float stir = d.state == Dog.STIR ? Math.min(1f, d.t / Math.max(0.01f, d.dur)) : (up ? 1f : 0f);
        float breathe = (float) Math.sin(time * (up ? 4f : 1.6f)) * 3;
        // tail (wags when awake)
        float wag = up ? (float) Math.sin(time * 14) * 18 : (float) Math.sin(time * 1.2f) * 3;
        s.setColor(FUR_DARK);
        s.setStrokeWidth(16);
        path.reset();
        path.moveTo(-78, -40);
        path.quadTo(-118, -50 + wag, -130, -24 + wag);
        c.drawPath(path, s);
        // body lying down
        vgrad(p, -80, -10, FUR_LIGHT, FUR_DARK);
        oval(c, p, -10, -42 - breathe * 0.3f, 82, 34 + breathe * 0.2f);
        p.setShader(null);
        // back leg
        p.setColor(FUR);
        oval(c, p, -50, -26, 30, 18);
        // front paws
        p.setColor(FUR_LIGHT);
        oval(c, p, 72, -12, 26, 10);
        oval(c, p, 58, -8, 24, 9);
        // head: resting on paws when asleep, raised when awake
        float hx = 78, hy = -40 - stir * 42;
        c.save();
        c.rotate(-stir * 8, hx, hy);
        // ear (back)
        p.setColor(FUR_DARK);
        oval(c, p, hx - 22, hy + 6, 14, 26);
        vgrad(p, hy - 30, hy + 30, FUR_LIGHT, FUR);
        oval(c, p, hx, hy, 34, 28);
        p.setShader(null);
        // snout
        p.setColor(FUR_LIGHT);
        oval(c, p, hx + 34, hy + 8, 24, 16);
        p.setColor(0xFF2B1A0E);
        oval(c, p, hx + 54, hy + 2, 8, 6);
        // mouth
        if (d.state == Dog.BARK) {
            p.setColor(0xFF7A1F2B);
            oval(c, p, hx + 40, hy + 22, 14, 10 + (float) Math.abs(Math.sin(time * 18)) * 6);
            p.setColor(0xFFFF8A9B);
            oval(c, p, hx + 40, hy + 28, 8, 5);
        } else if (up) {
            p.setColor(0xFFFF8A9B);
            oval(c, p, hx + 40, hy + 26, 7, 10 + (float) Math.sin(time * 8) * 2);
        }
        // eye
        if (stir > 0.3f) {
            p.setColor(0xFF2B1A0E);
            c.drawCircle(hx + 14, hy - 6, 6, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(hx + 16, hy - 8, 2, p);
            s.setColor(INK);
            s.setStrokeWidth(3);
            c.drawLine(hx + 6, hy - 18, hx + 22, hy - 15, s);
        } else {
            s.setColor(INK);
            s.setStrokeWidth(3);
            c.drawLine(hx + 8, hy - 4, hx + 20, hy - 4, s);
        }
        // front ear (floppy, perks up when awake)
        p.setColor(FUR_DARK);
        c.save();
        c.rotate(-stir * 30, hx - 6, hy - 18);
        oval(c, p, hx - 8, hy + 2, 13, 26);
        c.restore();
        // collar
        p.setColor(0xFF1E88E5);
        c.drawRect(hx - 30, hy + 18, hx - 14, hy + 30, p);
        p.setColor(0xFFFFD54F);
        c.drawCircle(hx - 22, hy + 34, 5, p);
        c.restore();
        c.restore();

        // indicators (not mirrored)
        float ix = x + d.facing * 80, iy = f - 150 - stir * 30;
        if (d.state == Dog.SLEEP) {
            t.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < 3; i++) {
                float ph = (time * 0.6f + i * 0.33f) % 1f;
                t.setTextSize(22 + ph * 20);
                t.setColor(alpha(0xFFFFFFFF, (int) (230 * (1 - ph))));
                c.drawText("z", ix + ph * 40 * d.facing, iy + 30 - ph * 70, t);
            }
        } else if (d.state == Dog.STIR) {
            p.setColor(0xFFFFD600);
            c.drawCircle(ix, iy, 26, p);
            t.setTextSize(40);
            t.setColor(0xFF3E2723);
            c.drawText("?", ix, iy + 14, t);
        } else if (d.state == Dog.AWAKE) {
            // bark meter
            float w = 120;
            p.setColor(0x88000000);
            rrect(c, p, ix - w / 2, iy - 8, ix + w / 2, iy + 8, 8);
            p.setColor(d.meter > 0.6f ? 0xFFFF5252 : 0xFFFFB300);
            rrect(c, p, ix - w / 2, iy - 8, ix - w / 2 + w * Math.min(1, d.meter), iy + 8, 8);
        } else if (d.state == Dog.BARK) {
            float k = 1f + (float) Math.sin(time * 20) * 0.08f;
            t.setTextSize(58 * k);
            t.setStyle(Paint.Style.STROKE);
            t.setStrokeWidth(9);
            t.setColor(0xFF3E2723);
            c.drawText("WOOF!", ix, iy, t);
            t.setStyle(Paint.Style.FILL);
            t.setColor(0xFFFFD600);
            c.drawText("WOOF!", ix, iy, t);
        }
    }

    public void drawCctv(Canvas c, Cctv cam, float time) {
        // cone
        float a = cam.angle, half = cam.fov / 2, r = cam.range;
        path.reset();
        path.moveTo(cam.x, cam.y);
        path.lineTo(cam.x + (float) Math.cos(a - half) * r, cam.y + (float) Math.sin(a - half) * r);
        path.lineTo(cam.x + (float) Math.cos(a + half) * r, cam.y + (float) Math.sin(a + half) * r);
        path.close();
        p.setColor(cam.sees ? 0x44FF1744 : 0x26FFF59D);
        c.drawPath(path, p);
        s.setStrokeWidth(3);
        s.setColor(cam.sees ? 0x88FF1744 : 0x55FFF59D);
        c.drawPath(path, s);
        // bracket + body
        int dir = cam.x > Room.W / 2 ? 1 : -1;
        p.setColor(0xFF455A64);
        c.drawRect(cam.x + dir * 6 - 6, cam.y - 70, cam.x + dir * 6 + 6, cam.y, p);
        c.drawRect(Math.min(cam.x, cam.x + dir * 50), cam.y - 76, Math.max(cam.x, cam.x + dir * 50), cam.y - 64, p);
        c.save();
        c.rotate((float) Math.toDegrees(a), cam.x, cam.y);
        vgrad(p, cam.y - 20, cam.y + 20, 0xFFECEFF1, 0xFF90A4AE);
        rrect(c, p, cam.x - 30, cam.y - 20, cam.x + 34, cam.y + 20, 8);
        p.setShader(null);
        p.setColor(0xFF263238);
        c.drawCircle(cam.x + 34, cam.y, 13, p);
        p.setColor(0xFF4FC3F7);
        c.drawCircle(cam.x + 36, cam.y - 2, 5, p);
        c.restore();
        // blinking REC light
        if (((int) (time * 2)) % 2 == 0 || cam.sees) {
            p.setColor(0xFFFF1744);
            c.drawCircle(cam.x - dir * 16, cam.y - 26, 7, p);
        }
    }

    /** Little icon of the sneaky device above the owner: mirror, phone camera, webcam, reflection. */
    public void drawDevice(Canvas c, int device, float x, float y, float time, boolean active) {
        float k = 1f + (active ? (float) Math.sin(time * 20) * 0.06f : 0);
        p.setColor(active ? 0xFFFF1744 : 0xFFFFFFFF);
        c.drawCircle(x, y, 38 * k, p);
        p.setColor(0xFF3E2723);
        c.drawCircle(x, y, 33 * k, p);
        switch (device) {
            case 0: // hand mirror
                p.setColor(0xFFFFC107);
                c.drawRect(x - 4, y + 6, x + 4, y + 26, p);
                p.setColor(0xFFFFE082);
                c.drawCircle(x, y - 4, 16, p);
                p.setColor(0xFFB3E5FC);
                c.drawCircle(x, y - 4, 12, p);
                break;
            case 1: // phone front camera
                p.setColor(0xFF90A4AE);
                rrect(c, p, x - 12, y - 22, x + 12, y + 22, 5);
                p.setColor(0xFF1565C0);
                rrect(c, p, x - 9, y - 16, x + 9, y + 18, 3);
                p.setColor(0xFF111111);
                c.drawCircle(x, y - 19, 3, p);
                break;
            case 2: // webcam
                p.setColor(0xFFECEFF1);
                c.drawCircle(x, y - 2, 16, p);
                p.setColor(0xFF263238);
                c.drawCircle(x, y - 2, 9, p);
                p.setColor(0xFF4FC3F7);
                c.drawCircle(x + 2, y - 4, 3, p);
                p.setColor(0xFFECEFF1);
                c.drawRect(x - 12, y + 16, x + 12, y + 22, p);
                break;
            default: // shiny reflection (pot lid / glass)
                p.setColor(0xFFB0BEC5);
                oval(c, p, x, y, 22, 14);
                p.setColor(0xFFFFFFFF);
                c.drawRect(x - 3, y - 26, x + 3, y - 14, p);
                break;
        }
        // glint
        p.setColor(0xFFFFFFFF);
        star(c, p, x + 20, y - 20, 9 + (float) Math.sin(time * 12) * 3, 4, 0.3f);
        if (active) {
            // small eye: it can see you!
            p.setColor(0xFFFFFFFF);
            oval(c, p, x, y + 52, 22, 12);
            p.setColor(0xFF111111);
            c.drawCircle(x, y + 52, 6, p);
        }
    }
}
