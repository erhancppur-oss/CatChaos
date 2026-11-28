package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import com.catchaos.game.engine.LevelSpec;
import com.catchaos.game.engine.Owner;
import com.catchaos.game.engine.Room;

import static com.catchaos.game.view.Gfx.*;

/** Draws the humans and the furniture they use (couch, stove, desk, bed...). */
public final class OwnerPainter {
    private static final int[] SKIN = {0xFFF2C9A0, 0xFFE0AC69, 0xFFC68642, 0xFF8D5524};
    private static final int[] HAIR = {0xFF4E342E, 0xFF212121, 0xFFFFCC80, 0xFFB5651D};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public OwnerPainter() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        s.setStrokeJoin(Paint.Join.ROUND);
    }

    static final class Look {
        int skin, hair, shirt, pants, shoe;
        boolean female, bald, beard, glasses, bun, mustache;
        int hat; // 0 none, 1 chef, 2 santa, 3 headset
    }

    static Look look(int type, int variant, boolean second) {
        Look l = new Look();
        l.skin = SKIN[variant % 4];
        l.hair = HAIR[(variant + 1) % 4];
        l.shoe = 0xFF3E2723;
        l.pants = 0xFF37474F;
        switch (type) {
            case LevelSpec.OWNER_PHONE: l.shirt = 0xFF26A69A; l.pants = 0xFF3F51B5; l.female = variant % 2 == 1; break;
            case LevelSpec.OWNER_CHEF: l.shirt = 0xFFFAFAFA; l.pants = 0xFF424242; l.hat = 1; l.mustache = true; break;
            case LevelSpec.OWNER_WORKER: l.shirt = 0xFF5C6BC0; l.pants = 0xFF263238; l.female = true; l.hat = 3; l.glasses = variant % 2 == 0; break;
            case LevelSpec.OWNER_SLEEPER: l.shirt = 0xFF90CAF9; l.pants = 0xFF90CAF9; l.beard = variant % 2 == 0; break;
            case LevelSpec.OWNER_GRANDMA: l.shirt = 0xFFAB47BC; l.pants = 0xFF6A1B9A; l.female = true; l.hair = 0xFFE0E0E0; l.bun = true; l.glasses = true; break;
            case LevelSpec.OWNER_SHOPKEEPER: l.shirt = 0xFF8D6E63; l.pants = 0xFF4E342E; l.hair = 0xFFBDBDBD; l.bald = true; l.mustache = true; l.glasses = true; break;
            case LevelSpec.OWNER_GUEST:
                if (second) { l.shirt = 0xFF212121; l.pants = 0xFF212121; }
                else { l.shirt = 0xFFF06292; l.pants = 0xFFF06292; l.female = true; }
                break;
            default: l.shirt = 0xFFC62828; l.pants = 0xFF37474F; l.hat = 2; l.beard = true; break;
        }
        return l;
    }

    public static boolean standing(int type) {
        return type == LevelSpec.OWNER_CHEF || type == LevelSpec.OWNER_SHOPKEEPER || type == LevelSpec.OWNER_GUEST;
    }

    /** Furniture behind the person; painted once into the background. */
    public void drawBack(Canvas c, int type, Room.Spot sp) {
        float x1 = sp.x1, x2 = sp.x2, cx = sp.cx(), f = Room.FLOOR;
        int dir = sp.lookDir; // towards the room
        switch (type) {
            case LevelSpec.OWNER_PHONE: {
                // sofa seen from the side: back rest on the wall side
                float backX = dir < 0 ? x2 - 70 : x1 + 10;
                shadow(c, p, cx, f + 4, (x2 - x1) * 0.55f, 16, 90);
                vgrad(p, f - 330, f, 0xFF8E5BBF, 0xFF5E35B1);
                rrect(c, p, backX, f - 330, backX + 60, f - 30, 26);
                vgrad(p, f - 160, f - 40, 0xFF9575CD, 0xFF673AB7);
                rrect(c, p, x1 + 10, f - 160, x2 - 10, f - 40, 24);
                p.setShader(null);
                // arm rest on the room side
                float armX = dir < 0 ? x1 + 10 : x2 - 60;
                vgrad(p, f - 220, f - 40, 0xFF9575CD, 0xFF5E35B1);
                rrect(c, p, armX, f - 220, armX + 50, f - 40, 22);
                p.setShader(null);
                p.setColor(0xFF4A2C82);
                c.drawRect(x1 + 30, f - 40, x1 + 46, f, p);
                c.drawRect(x2 - 46, f - 40, x2 - 30, f, p);
                // cushion
                p.setColor(0xFFFFCA28);
                rrect(c, p, backX + (dir < 0 ? -50 : 40), f - 250, backX + (dir < 0 ? 10 : 100), f - 170, 18);
                break;
            }
            case LevelSpec.OWNER_CHEF: {
                // stove + oven on the wall side, hood above
                float sx = dir < 0 ? x2 - 200 : x1 + 10;
                shadow(c, p, sx + 95, f + 4, 120, 14, 90);
                vgrad(p, f - 300, f, 0xFFECEFF1, 0xFFB0BEC5);
                rrect(c, p, sx, f - 300, sx + 190, f, 8);
                p.setShader(null);
                p.setColor(0xFF263238);
                rrect(c, p, sx + 20, f - 230, sx + 170, f - 60, 10);
                p.setColor(0x66FF7043);
                rrect(c, p, sx + 34, f - 216, sx + 156, f - 74, 6);
                p.setColor(0xFF90A4AE);
                c.drawRect(sx + 40, f - 260, sx + 150, f - 248, p);
                p.setColor(0xFF37474F);
                c.drawRect(sx - 4, f - 306, sx + 194, f - 296, p);
                // hood
                vgrad(p, f - 720, f - 560, 0xFFCFD8DC, 0xFF90A4AE);
                c.drawPath(poly(sx + 20, f - 560, sx + 170, f - 560, sx + 140, f - 680, sx + 50, f - 680), p);
                c.drawRect(sx + 70, f - 760, sx + 120, f - 680, p);
                p.setShader(null);
                // kitchen timer
                p.setColor(0xFFFFFFFF);
                c.drawCircle(sx + 95, f - 380, 26, p);
                s.setColor(0xFFE53935);
                s.setStrokeWidth(4);
                c.drawCircle(sx + 95, f - 380, 22, s);
                break;
            }
            case LevelSpec.OWNER_WORKER: {
                float dx = dir < 0 ? x2 - 170 : x1 + 10;
                shadow(c, p, dx + 80, f + 4, 110, 14, 90);
                woodDesk(c, dx, f - 230, 160);
                // monitor facing the wall side
                p.setColor(0xFF263238);
                c.drawRect(dx + 70, f - 300, dx + 90, f - 230, p);
                rrect(c, p, dx + (dir < 0 ? 100 : 20), f - 420, dx + (dir < 0 ? 140 : 60), f - 290, 6);
                p.setColor(0xFF4FC3F7);
                c.drawRect(dx + (dir < 0 ? 128 : 24), f - 410, dx + (dir < 0 ? 136 : 32), f - 300, p);
                // office chair
                float chx = dir < 0 ? x1 + 80 : x2 - 80;
                p.setColor(0xFF37474F);
                c.drawRect(chx - 8, f - 130, chx + 8, f - 30, p);
                c.drawRect(chx - 50, f - 30, chx + 50, f - 20, p);
                p.setColor(0xFF212121);
                c.drawCircle(chx - 46, f - 10, 10, p);
                c.drawCircle(chx + 46, f - 10, 10, p);
                break;
            }
            case LevelSpec.OWNER_SLEEPER: {
                // bed: headboard on the wall side
                float hb = dir < 0 ? x2 - 40 : x1;
                shadow(c, p, cx, f + 4, (x2 - x1) * 0.55f, 16, 90);
                vgrad(p, f - 330, f, 0xFF8D6E63, 0xFF5D4037);
                rrect(c, p, hb, f - 330, hb + 40, f, 12);
                float fb = dir < 0 ? x1 + 4 : x2 - 34;
                rrect(c, p, fb, f - 200, fb + 30, f, 10);
                p.setShader(null);
                vgrad(p, f - 160, f - 60, 0xFFFFFFFF, 0xFFE0E0E0);
                rrect(c, p, x1 + 20, f - 160, x2 - 20, f - 70, 14);
                p.setShader(null);
                p.setColor(0xFF6D4C41);
                c.drawRect(x1 + 20, f - 70, x2 - 20, f - 40, p);
                // pillow
                p.setColor(0xFFFFFFFF);
                float px = dir < 0 ? x2 - 150 : x1 + 50;
                rrect(c, p, px, f - 205, px + 100, f - 150, 26);
                break;
            }
            case LevelSpec.OWNER_GRANDMA:
            case LevelSpec.OWNER_PARENT: {
                boolean xmas = type == LevelSpec.OWNER_PARENT;
                int col = xmas ? 0xFF2E7D32 : 0xFFAD1457;
                float backX = dir < 0 ? x2 - 90 : x1 + 30;
                shadow(c, p, cx, f + 4, 140, 16, 90);
                vgrad(p, f - 360, f - 30, shade(col, 1.2f), shade(col, 0.75f));
                rrect(c, p, backX, f - 360, backX + 60, f - 40, 30);
                rrect(c, p, cx - 110, f - 170, cx + 110, f - 50, 22);
                p.setShader(null);
                float armX = dir < 0 ? cx - 120 : cx + 70;
                vgrad(p, f - 230, f - 50, shade(col, 1.25f), shade(col, 0.8f));
                rrect(c, p, armX, f - 230, armX + 50, f - 50, 22);
                p.setShader(null);
                p.setColor(0xFF4E342E);
                c.drawRect(cx - 100, f - 50, cx - 84, f, p);
                c.drawRect(cx + 84, f - 50, cx + 100, f, p);
                // side lamp
                float lx = dir < 0 ? x2 - 30 : x1 + 30;
                p.setColor(0xFF5D4037);
                c.drawRect(lx - 4, f - 420, lx + 4, f, p);
                vgrad(p, f - 500, f - 420, 0xFFFFF59D, 0xFFFFCA28);
                c.drawPath(poly(lx - 26, f - 500, lx + 26, f - 500, lx + 40, f - 420, lx - 40, f - 420), p);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient(lx, f - 440, 220, 0x44FFF59D, 0x00FFF59D, Shader.TileMode.CLAMP));
                c.drawCircle(lx, f - 440, 220, p);
                p.setShader(null);
                break;
            }
            case LevelSpec.OWNER_SHOPKEEPER: {
                // shelves of old things behind
                float wx = dir < 0 ? x2 - 120 : x1 + 10;
                p.setColor(0xFF4E342E);
                c.drawRect(wx, f - 640, wx + 110, f - 620, p);
                c.drawRect(wx, f - 500, wx + 110, f - 480, p);
                p.setColor(0xFFFFD54F);
                c.drawCircle(wx + 30, f - 660, 18, p);
                p.setColor(0xFF90A4AE);
                c.drawRect(wx + 60, f - 700, wx + 90, f - 640, p);
                p.setColor(0xFF8D6E63);
                c.drawRect(wx + 20, f - 560, wx + 50, f - 500, p);
                break;
            }
            case LevelSpec.OWNER_GUEST: {
                // round bistro table with flowers
                float tx = dir < 0 ? x2 - 90 : x1 + 90;
                shadow(c, p, tx, f + 4, 80, 12, 80);
                p.setColor(0xFFBF9B30);
                c.drawRect(tx - 6, f - 210, tx + 6, f, p);
                c.drawRect(tx - 40, f - 10, tx + 40, f, p);
                vgrad(p, f - 230, f - 200, 0xFFFFFFFF, 0xFFE0E0E0);
                oval(c, p, tx, f - 214, 70, 14);
                p.setShader(null);
                p.setColor(0xFFF48FB1);
                c.drawCircle(tx - 10, f - 250, 12, p);
                c.drawCircle(tx + 10, f - 254, 12, p);
                p.setColor(0xFFFFFFFF);
                c.drawCircle(tx, f - 262, 11, p);
                break;
            }
        }
    }

    private void woodDesk(Canvas c, float x, float y, float w) {
        vgrad(p, y, Room.FLOOR, 0xFF8D6E63, 0xFF5D4037);
        c.drawRect(x + 6, y + 14, x + 20, Room.FLOOR, p);
        c.drawRect(x + w - 20, y + 14, x + w - 6, Room.FLOOR, p);
        p.setShader(null);
        vgrad(p, y, y + 16, 0xFFA1887F, 0xFF795548);
        rrect(c, p, x, y, x + w, y + 16, 4);
        p.setShader(null);
    }

    /** The person (animated). time = global clock. */
    public void drawPerson(Canvas c, Owner o, float time, boolean second) {
        Look lk = look(o.type, o.variant, second);
        Room.Spot sp = o.spot;
        int dir = sp.lookDir;
        float f = Room.FLOOR;
        float cx = sp.cx();
        if (o.type == LevelSpec.OWNER_SLEEPER && o.away < 0.01f) {
            sleeper(c, o, lk, time);
            return;
        }
        // walking away / back
        if (o.away > 0.01f) {
            float wx = cx - dir * o.away * 560;
            int faceDir = o.state == Owner.RETURNING ? dir : -dir;
            standingPerson(c, wx, f, faceDir, 1f, lk, o, time, true);
            return;
        }
        boolean stand = standing(o.type);
        // quick flip with a slight squash so the turn reads clearly, never paper-thin
        float k = Math.abs(o.face * 2 - 1);
        float bodySx = (o.face < 0.55f ? -1f : 1f) * (0.82f + 0.18f * k);
        float headSx = (o.face < 0.3f ? -1f : 1f) * (0.75f + 0.25f * k);
        if (stand) {
            float px = o.type == LevelSpec.OWNER_CHEF ? (dir < 0 ? sp.x2 - 260 : sp.x1 + 260) : (o.type == LevelSpec.OWNER_GUEST ? (dir < 0 ? sp.x2 - 170 : sp.x1 + 170) : cx);
            standingPerson(c, px, f, 0, 1f, lk, o, time, false, dir * bodySx, dir * headSx);
        } else {
            float px = o.type == LevelSpec.OWNER_WORKER ? (dir < 0 ? sp.x1 + 80 : sp.x2 - 80) : cx + dir * 10;
            seatedPerson(c, px, f - 140, dir * bodySx, dir * headSx, lk, o, time);
        }
    }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** Foreground pieces that cover the person (shop counter, blanket, desk front). */
    public void drawFront(Canvas c, Owner o) {
        Room.Spot sp = o.spot;
        float f = Room.FLOOR;
        if (o.type == LevelSpec.OWNER_SHOPKEEPER) {
            float x1 = sp.x1 + 10, x2 = sp.x2 - 10;
            if (sp.lookDir < 0) x2 = Math.min(x2, sp.x1 + 230);
            else x1 = Math.max(x1, sp.x2 - 230);
            shadow(c, p, (x1 + x2) / 2, f + 4, (x2 - x1) * 0.6f, 14, 90);
            vgrad(p, f - 250, f, 0xFF8D6E63, 0xFF4E342E);
            rrect(c, p, x1, f - 250, x2, f, 8);
            p.setShader(null);
            p.setColor(0xFFA1887F);
            rrect(c, p, x1 - 10, f - 262, x2 + 10, f - 244, 6);
            s.setStrokeWidth(3);
            s.setColor(0x33000000);
            rrect(c, s, x1 + 16, f - 220, x2 - 16, f - 30, 6);
            // cash register
            float rx = (x1 + x2) / 2 + sp.lookDir * 30;
            vgrad(p, f - 330, f - 262, 0xFFB0BEC5, 0xFF607D8B);
            rrect(c, p, rx - 45, f - 320, rx + 45, f - 262, 6);
            p.setShader(null);
            p.setColor(0xFF81C784);
            c.drawRect(rx - 30, f - 312, rx + 30, f - 296, p);
            p.setColor(0xFFFFD54F);
            c.drawCircle(rx + 70 * -sp.lookDir, f - 272, 9, p);
        }
    }

    private void limb(Canvas c, float x0, float y0, float x1, float y1, float w, int col) {
        s.setColor(shade(col, 0.6f));
        s.setStrokeWidth(w + 4);
        c.drawLine(x0, y0, x1, y1, s);
        s.setColor(col);
        s.setStrokeWidth(w);
        c.drawLine(x0, y0, x1, y1, s);
    }

    /** Seated person. (x, seatY) = hip. bodySx/headSx: horizontal scale (sign = facing). */
    private void seatedPerson(Canvas c, float x, float seatY, float bodySx, float headSx, Look lk, Owner o, float time) {
        c.save();
        c.translate(x, seatY);
        c.save();
        c.scale(bodySx, 1);
        // legs
        limb(c, -4, -6, 66, -2, 34, lk.pants);
        limb(c, 66, 0, 70, 120, 28, lk.pants);
        p.setColor(lk.shoe);
        rrect(c, p, 56, 112, 104, 134, 10);
        // torso
        vgrad(p, -150, 10, shade(lk.shirt, 1.15f), shade(lk.shirt, 0.8f));
        path.reset();
        path.moveTo(-38, 10);
        path.lineTo(-40, -110);
        path.quadTo(-38, -150, 0, -150);
        path.quadTo(36, -150, 38, -110);
        path.quadTo(44, -40, 30, 10);
        path.close();
        c.drawPath(path, p);
        p.setShader(null);
        if (o.type == LevelSpec.OWNER_PARENT) sweater(c);
        if (o.type == LevelSpec.OWNER_GRANDMA) {
            p.setColor(0x33FFFFFF);
            for (int k = 0; k < 4; k++) c.drawCircle(0, -120 + k * 30, 5, p);
        }
        // arms + activity
        arms(c, o, lk, time, false);
        c.restore();
        head(c, 0, -192, headSx, lk, o, time);
        c.restore();
    }

    private void sweater(Canvas c) {
        p.setColor(0xFFFFFFFF);
        for (int k = 0; k < 5; k++) Gfx.star(c, p, -26 + k * 13, -90, 6, 6, 0.4f);
        s.setColor(0xFFFFFFFF);
        s.setStrokeWidth(3);
        c.drawLine(-36, -70, 36, -70, s);
        c.drawLine(-36, -110, 36, -110, s);
    }

    private void standingPerson(Canvas c, float x, float floorY, int faceDir, float scale, Look lk, Owner o, float time, boolean walking) {
        standingPerson(c, x, floorY, faceDir, scale, lk, o, time, walking, faceDir, faceDir);
    }

    private void standingPerson(Canvas c, float x, float floorY, int unused, float scale, Look lk, Owner o, float time, boolean walking, float bodySx, float headSx) {
        c.save();
        c.translate(x, floorY);
        c.save();
        c.scale(bodySx, 1);
        float sw = walking ? (float) Math.sin(time * 9) * 18 : 0;
        if (lk.female && o.type == LevelSpec.OWNER_GUEST) {
            // long dress
            vgrad(p, -260, 0, shade(lk.shirt, 1.15f), shade(lk.shirt, 0.8f));
            c.drawPath(poly(-30, -250, 30, -250, 60, -6, -60, -6), p);
            p.setShader(null);
            p.setColor(lk.shoe);
            rrect(c, p, 10 + sw * 0.3f, -12, 46 + sw * 0.3f, 2, 6);
        } else {
            limb(c, -10, -230, -10 - sw, -10, 30, lk.pants);
            limb(c, 12, -230, 12 + sw, -10, 30, lk.pants);
            p.setColor(lk.shoe);
            rrect(c, p, -26 - sw, -18, 20 - sw, 2, 9);
            rrect(c, p, -4 + sw, -18, 42 + sw, 2, 9);
        }
        vgrad(p, -400, -220, shade(lk.shirt, 1.15f), shade(lk.shirt, 0.8f));
        path.reset();
        path.moveTo(-40, -220);
        path.lineTo(-42, -360);
        path.quadTo(-40, -400, 0, -400);
        path.quadTo(38, -400, 40, -360);
        path.quadTo(46, -280, 36, -220);
        path.close();
        c.drawPath(path, p);
        p.setShader(null);
        if (o.type == LevelSpec.OWNER_CHEF) {
            p.setColor(0xFFFFFFFF);
            c.drawPath(poly(-30, -330, 34, -330, 38, -200, -32, -200), p);
            p.setColor(0xFFE53935);
            c.drawPath(poly(-10, -400, 10, -400, 0, -380), p);
        }
        if (o.type == LevelSpec.OWNER_GUEST && !lk.female) {
            p.setColor(0xFFFFFFFF);
            c.drawPath(poly(-8, -400, 16, -400, 4, -320), p);
            p.setColor(0xFFD32F2F);
            c.drawPath(poly(-6, -392, 14, -392, 4, -380), p);
        }
        c.save();
        c.translate(0, -250);
        arms(c, o, lk, time, true);
        c.restore();
        c.restore();
        head(c, 0, -442, headSx, lk, o, time);
        c.restore();
    }

    /** Arms and what the hands hold, depending on the job and whether they are looking. Origin = hip. */
    private void arms(Canvas c, Owner o, Look lk, float time, boolean standing) {
        boolean busy = o.face < 0.5f;
        float sy = -128; // shoulder
        int sleeve = o.type == LevelSpec.OWNER_CHEF ? 0xFFFFFFFF : shade(lk.shirt, 0.92f);
        switch (o.type) {
            case LevelSpec.OWNER_PHONE:
            case LevelSpec.OWNER_GUEST: {
                if (busy || o.state == Owner.CALL) {
                    boolean call = o.state == Owner.CALL || (o.type == LevelSpec.OWNER_GUEST && ((int) (time / 6)) % 2 == 0);
                    if (call) {
                        limb(c, 0, sy, 30, sy + 40, 22, sleeve);
                        limb(c, 30, sy + 40, 26, sy - 40, 20, sleeve);
                        p.setColor(lk.skin);
                        c.drawCircle(26, sy - 44, 11, p);
                        p.setColor(0xFF212121);
                        rrect(c, p, 18, sy - 82, 32, sy - 40, 4);
                    } else {
                        limb(c, 0, sy, 34, sy + 50, 22, sleeve);
                        limb(c, 34, sy + 50, 64, sy + 8, 20, sleeve);
                        p.setColor(lk.skin);
                        c.drawCircle(66, sy + 4, 11, p);
                        p.setColor(0xFF212121);
                        rrect(c, p, 60, sy - 34, 86, sy + 10, 5);
                        p.setColor(0xFF64B5F6);
                        rrect(c, p, 63, sy - 30, 83, sy + 4, 3);
                        p.setColor(0xFF000000);
                        p.setShader(new RadialGradient(74, sy - 14, 70, 0x3364B5F6, 0x0064B5F6, Shader.TileMode.CLAMP));
                        c.drawCircle(74, sy - 14, 70, p);
                        p.setShader(null);
                    }
                } else {
                    limb(c, 0, sy, 18, sy + 70, 22, sleeve);
                    limb(c, 18, sy + 70, 50, sy + 96, 20, sleeve);
                    p.setColor(lk.skin);
                    c.drawCircle(52, sy + 96, 11, p);
                    if (o.type == LevelSpec.OWNER_GUEST) {
                        p.setColor(0x88E1F5FE);
                        c.drawRect(46, sy + 40, 58, sy + 90, p);
                        p.setColor(0xCCFFE082);
                        c.drawRect(47, sy + 50, 57, sy + 88, p);
                    }
                }
                break;
            }
            case LevelSpec.OWNER_CHEF: {
                if (busy) {
                    float st = (float) Math.sin(time * 6) * 10;
                    limb(c, 0, sy, 40, sy + 50, 22, sleeve);
                    limb(c, 40, sy + 50, 86 + st, sy + 40, 20, sleeve);
                    p.setColor(lk.skin);
                    c.drawCircle(88 + st, sy + 40, 11, p);
                    s.setColor(0xFF8D6E63);
                    s.setStrokeWidth(6);
                    c.drawLine(88 + st, sy + 40, 100 + st, sy + 110, s);
                    // pot on the stove with steam
                    vgrad(p, sy + 96, sy + 150, 0xFFB0BEC5, 0xFF546E7A);
                    rrect(c, p, 70, sy + 96, 170, sy + 154, 8);
                    p.setShader(null);
                    p.setColor(0x44FFFFFF);
                    for (int k = 0; k < 3; k++) {
                        float ph = (time * 0.6f + k * 0.33f) % 1f;
                        c.drawCircle(100 + k * 25 + (float) Math.sin(time * 3 + k) * 8, sy + 90 - ph * 120, 14 + ph * 12, p);
                    }
                } else {
                    limb(c, 0, sy, 26, sy + 60, 22, sleeve);
                    limb(c, 26, sy + 60, 30, sy + 10, 20, sleeve);
                    p.setColor(lk.skin);
                    c.drawCircle(30, sy + 6, 11, p);
                }
                break;
            }
            case LevelSpec.OWNER_WORKER: {
                if (busy) {
                    float ty = (float) Math.sin(time * 20) * 3;
                    limb(c, 0, sy, 40, sy + 60, 22, sleeve);
                    limb(c, 40, sy + 60, 96, sy + 50 + ty, 20, sleeve);
                    p.setColor(lk.skin);
                    c.drawCircle(98, sy + 50 + ty, 11, p);
                    p.setColor(0xFF455A64);
                    rrect(c, p, 80, sy + 60, 150, sy + 70, 3);
                } else {
                    limb(c, 0, sy, 22, sy + 70, 22, sleeve);
                    limb(c, 22, sy + 70, 60, sy + 80, 20, sleeve);
                    p.setColor(lk.skin);
                    c.drawCircle(62, sy + 80, 11, p);
                    // coffee mug
                    p.setColor(0xFFFFFFFF);
                    rrect(c, p, 54, sy + 60, 76, sy + 88, 4);
                }
                break;
            }
            case LevelSpec.OWNER_GRANDMA: {
                float k = (float) Math.sin(time * 8) * (busy ? 6 : 0);
                limb(c, 0, sy, 28, sy + 66, 22, sleeve);
                limb(c, 28, sy + 66, 66, sy + 50 + k, 20, sleeve);
                p.setColor(lk.skin);
                c.drawCircle(68, sy + 50 + k, 10, p);
                s.setColor(0xFFBDBDBD);
                s.setStrokeWidth(3);
                c.drawLine(60, sy + 60, 96, sy + 20 + k, s);
                c.drawLine(70, sy + 62, 104, sy + 36 - k, s);
                // knitting + yarn ball
                p.setColor(0xFF4FC3F7);
                rrect(c, p, 56, sy + 56, 96, sy + 84, 8);
                p.setColor(0xFFE91E63);
                c.drawCircle(110, sy + 160, 16, p);
                s.setColor(0xFFE91E63);
                s.setStrokeWidth(2);
                c.drawLine(96, sy + 74, 110, sy + 150, s);
                break;
            }
            case LevelSpec.OWNER_SHOPKEEPER: {
                if (busy) {
                    // newspaper up in front of the face
                    limb(c, 0, sy, 40, sy + 30, 22, sleeve);
                    limb(c, 40, sy + 30, 70, sy - 10, 20, sleeve);
                    vgrad(p, sy - 150, sy + 30, 0xFFF5F5F5, 0xFFDDDDDD);
                    c.drawPath(poly(62, sy - 150, 84, sy - 146, 84, sy + 30, 62, sy + 26), p);
                    p.setShader(null);
                    s.setColor(0x55000000);
                    s.setStrokeWidth(2);
                    for (float y = sy - 130; y < sy + 10; y += 12) c.drawLine(66, y, 80, y + 1, s);
                } else {
                    limb(c, 0, sy, 30, sy + 60, 22, sleeve);
                    limb(c, 30, sy + 60, 64, sy + 70, 20, sleeve);
                    p.setColor(0xFFF5F5F5);
                    c.drawPath(poly(60, sy + 40, 96, sy + 48, 96, sy + 110, 60, sy + 100), p);
                }
                break;
            }
            case LevelSpec.OWNER_PARENT: {
                float k = busy ? (float) Math.sin(time * 5) * 6 : 0;
                limb(c, 0, sy, 30, sy + 66, 22, sleeve);
                limb(c, 30, sy + 66, 70 + k, sy + 70, 20, sleeve);
                p.setColor(lk.skin);
                c.drawCircle(72 + k, sy + 70, 11, p);
                // present on the lap
                p.setColor(0xFF1E88E5);
                c.drawRect(50, sy + 76, 112, sy + 120, p);
                p.setColor(0xFFFFD54F);
                c.drawRect(76, sy + 76, 86, sy + 120, p);
                break;
            }
            default: {
                limb(c, 0, sy, 26, sy + 70, 22, sleeve);
                limb(c, 26, sy + 70, 60, sy + 90, 20, sleeve);
                break;
            }
        }
    }

    /** Head in profile. sx = horizontal scale, its sign = facing direction. */
    private void head(Canvas c, float hx, float hy, float sx, Look lk, Owner o, float time) {
        c.save();
        c.translate(hx, hy);
        c.scale(sx, 1);
        float r = 42;
        // neck
        p.setColor(shade(lk.skin, 0.9f));
        c.drawRect(-12, 20, 14, 56, p);
        // hair behind
        p.setColor(lk.hair);
        if (lk.female && !lk.bun) {
            path.reset();
            path.moveTo(-40, -20);
            path.quadTo(-56, 40, -30, 70);
            path.lineTo(10, 40);
            path.lineTo(10, -30);
            path.close();
            c.drawPath(path, p);
        }
        // head
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(10, -14, r * 1.3f, shade(lk.skin, 1.08f), shade(lk.skin, 0.88f), Shader.TileMode.CLAMP));
        oval(c, p, 0, 0, r, r * 1.05f);
        p.setShader(null);
        // nose
        p.setColor(shade(lk.skin, 0.95f));
        c.drawPath(poly(r - 6, -10, r + 12, 10, r - 4, 14), p);
        // ear
        p.setColor(shade(lk.skin, 0.9f));
        oval(c, p, -8, 2, 9, 13);
        // hair on top
        p.setColor(lk.hair);
        if (lk.bald) {
            path.reset();
            path.moveTo(-r, 6);
            path.quadTo(-r - 4, -20, -20, -24);
            path.lineTo(-24, 10);
            path.close();
            c.drawPath(path, p);
        } else {
            path.reset();
            path.moveTo(-r - 2, 10);
            path.quadTo(-r - 6, -r - 10, 6, -r - 6);
            path.quadTo(r + 6, -r, r - 4, -18);
            path.quadTo(10, -30, -14, -16);
            path.quadTo(-24, 0, -28, 14);
            path.close();
            c.drawPath(path, p);
            if (lk.bun) c.drawCircle(-30, -36, 18, p);
        }
        // hats
        if (lk.hat == 1) {
            p.setColor(0xFFFFFFFF);
            c.drawRect(-30, -r - 30, 30, -r + 4, p);
            c.drawCircle(-20, -r - 40, 20, p);
            c.drawCircle(20, -r - 40, 20, p);
            c.drawCircle(0, -r - 52, 24, p);
        } else if (lk.hat == 2) {
            p.setColor(0xFFD32F2F);
            c.drawPath(poly(-38, -r + 4, 38, -r + 4, -50, -r - 60), p);
            p.setColor(0xFFFFFFFF);
            rrect(c, p, -42, -r - 4, 42, -r + 12, 8);
            c.drawCircle(-50, -r - 60, 11, p);
        } else if (lk.hat == 3) {
            s.setColor(0xFF263238);
            s.setStrokeWidth(5);
            Gfx.R.set(-r - 2, -r - 6, r * 0.6f, r * 0.4f);
            c.drawArc(Gfx.R, 180, 180, false, s);
            p.setColor(0xFF263238);
            oval(c, p, -8, 2, 12, 16);
            s.setStrokeWidth(3);
            c.drawLine(-4, 16, 24, 30, s);
        }
        // face
        int ex = o.expr;
        float eyeX = 20, eyeY = -6;
        boolean closed = ex == Owner.EX_SLEEP || ex == Owner.EX_LAUGH || (((int) (time * 10)) % 37 == 0);
        if (closed) {
            s.setColor(0xFF3E2723);
            s.setStrokeWidth(3);
            if (ex == Owner.EX_LAUGH) {
                Gfx.R.set(eyeX - 7, eyeY - 4, eyeX + 7, eyeY + 6);
                c.drawArc(Gfx.R, 180, 180, false, s);
            } else c.drawLine(eyeX - 7, eyeY + 2, eyeX + 7, eyeY + 2, s);
        } else {
            p.setColor(0xFFFFFFFF);
            float er = ex == Owner.EX_SHOCKED ? 9 : 7;
            oval(c, p, eyeX, eyeY, er, ex == Owner.EX_SUSPICIOUS ? 4 : er);
            p.setColor(0xFF263238);
            c.drawCircle(eyeX + 2, eyeY, ex == Owner.EX_SHOCKED ? 3 : 4, p);
        }
        // eyebrow
        s.setColor(shade(lk.hair, 0.8f));
        s.setStrokeWidth(4);
        if (ex == Owner.EX_ANGRY) c.drawLine(eyeX - 10, eyeY - 18, eyeX + 10, eyeY - 8, s);
        else if (ex == Owner.EX_SUSPICIOUS) c.drawLine(eyeX - 10, eyeY - 10, eyeX + 10, eyeY - 12, s);
        else if (ex == Owner.EX_SHOCKED) c.drawLine(eyeX - 10, eyeY - 20, eyeX + 10, eyeY - 22, s);
        else c.drawLine(eyeX - 9, eyeY - 14, eyeX + 9, eyeY - 14, s);
        if (lk.glasses) {
            s.setColor(0xFF424242);
            s.setStrokeWidth(3);
            c.drawCircle(eyeX + 2, eyeY, 12, s);
            c.drawLine(eyeX - 10, eyeY, -6, -4, s);
        }
        // mouth
        s.setColor(0xFF8D3B3B);
        s.setStrokeWidth(3.5f);
        float mx = 26, my = 24;
        switch (ex) {
            case Owner.EX_ANGRY:
                p.setColor(0xFF6D1B1B);
                oval(c, p, mx, my, 10, 7);
                p.setColor(0xFFFFFFFF);
                c.drawRect(mx - 8, my - 6, mx + 8, my - 2, p);
                // steam puffs
                p.setColor(0x88FFFFFF);
                float ph = (time * 2) % 1f;
                c.drawCircle(-30, -r - 10 - ph * 30, 10 + ph * 8, p);
                // red face
                p.setColor(0x44FF1744);
                oval(c, p, 0, 0, r, r * 1.05f);
                break;
            case Owner.EX_SHOCKED:
                p.setColor(0xFF6D1B1B);
                oval(c, p, mx, my + 2, 7, 10);
                break;
            case Owner.EX_HAPPY:
            case Owner.EX_LAUGH:
                p.setColor(0xFF6D1B1B);
                Gfx.R.set(mx - 12, my - 8, mx + 10, my + 10);
                c.drawArc(Gfx.R, 0, 180, true, p);
                p.setColor(0x55FF8A80);
                oval(c, p, 12, 12, 9, 6);
                break;
            case Owner.EX_SUSPICIOUS:
                c.drawLine(mx - 8, my + 2, mx + 8, my - 2, s);
                break;
            case Owner.EX_SLEEP:
                p.setColor(0xFF6D1B1B);
                c.drawCircle(mx, my, 4 + (float) Math.sin(time * 2) * 1.5f, p);
                break;
            default:
                Gfx.R.set(mx - 9, my - 6, mx + 7, my + 4);
                c.drawArc(Gfx.R, 20, 140, false, s);
        }
        if (lk.mustache) {
            p.setColor(lk.hair == 0xFFBDBDBD ? 0xFF9E9E9E : shade(lk.hair, 0.9f));
            c.drawPath(poly(16, 14, 44, 14, 38, 22, 24, 20), p);
        }
        if (lk.beard) {
            p.setColor(lk.hat == 2 ? 0xFFFFFFFF : lk.hair);
            path.reset();
            path.moveTo(-14, 20);
            path.quadTo(10, 64, 40, 30);
            path.lineTo(36, 22);
            path.quadTo(12, 40, -10, 10);
            path.close();
            c.drawPath(path, p);
        }
        if (lk.female) {
            p.setColor(0xFFE91E63);
            Gfx.R.set(mx - 7, my - 3, mx + 7, my + 4);
            c.drawArc(Gfx.R, 0, 180, true, p);
            s.setColor(0xFF212121);
            s.setStrokeWidth(2);
            c.drawLine(eyeX + 5, eyeY - 6, eyeX + 11, eyeY - 10, s);
        }
        c.restore();
    }

    private void sleeper(Canvas c, Owner o, Look lk, float time) {
        Room.Spot sp = o.spot;
        int dir = sp.lookDir;
        float f = Room.FLOOR;
        float headX = dir < 0 ? sp.x2 - 100 : sp.x1 + 100;
        float up = smooth(0.2f, 0.9f, o.face); // 0 lying, 1 sitting up
        // body under the blanket
        float breathe = (float) Math.sin(time * 1.6f) * 4 * (1 - up);
        // torso when sitting up
        if (up > 0.05f) {
            c.save();
            c.translate(headX + dir * 30, f - 160);
            c.rotate(-dir * (1 - up) * 70);
            vgrad(p, -150, 0, shade(lk.shirt, 1.1f), shade(lk.shirt, 0.85f));
            rrect(c, p, -36, -150, 36, 10, 30);
            p.setShader(null);
            c.restore();
        }
        // blanket
        vgrad(p, f - 230, f - 90, 0xFF7986CB, 0xFF3949AB);
        path.reset();
        float bx1 = dir < 0 ? sp.x1 + 26 : headX + 20, bx2 = dir < 0 ? headX - 20 : sp.x2 - 26;
        path.moveTo(bx1, f - 80);
        path.lineTo(bx1, f - 170);
        path.quadTo((bx1 + bx2) / 2, f - 240 - breathe, bx2, f - 190 + up * 30);
        path.lineTo(bx2, f - 80);
        path.close();
        c.drawPath(path, p);
        p.setShader(null);
        s.setStrokeWidth(4);
        s.setColor(0x33FFFFFF);
        for (float x = bx1 + 30; x < bx2; x += 50) c.drawLine(x, f - 200, x, f - 90, s);
        // head: lying on the pillow or sitting up
        float hy = f - 200 - up * 150;
        float hx = headX + dir * up * 40;
        c.save();
        c.rotate(-dir * (1 - up) * 80, hx, hy);
        head(c, hx, hy, dir * (up > 0.5f ? 1 : -1) * Math.max(0.3f, Math.abs(o.face * 2 - 1)), lk, o, time);
        c.restore();
    }
}
