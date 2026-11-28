package com.catchaos.game.view;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

import com.catchaos.game.engine.Room;

import java.util.Random;

import static com.catchaos.game.view.Gfx.*;

/** Paints the static parts of a room (walls, window, floor, furniture) into the cached background. */
public final class RoomPainter {
    static final class Theme {
        int wallTop, wallBot, pattern, patCol, floor, floor1, floor2, wood, woodDark, curtain, sky, base, wainscot;
        boolean night;
    }

    // wall patterns
    static final int P_STRIPES = 0, P_TILES = 1, P_PLAIN = 2, P_STARS = 3, P_DAMASK = 4, P_PANELS = 5, P_ARCHES = 6, P_XMAS = 7;
    // floors
    static final int F_PLANKS = 0, F_CHECKER = 1, F_CARPET = 2, F_PARQUET = 3, F_MARBLE = 4;

    static Theme theme(int world) {
        Theme t = new Theme();
        switch (world) {
            case 0: set(t, 0xFFF6E7CF, 0xFFEBD3B0, P_STRIPES, 0x14A0703A, F_PLANKS, 0xFFB07A48, 0xFF9A6538, 0xFF8D5A34, 0xFF5D3A1F, 0xFFC62828, 0xFF81D4FA, 0xFFFFFFFF, 0); break;
            case 1: set(t, 0xFFFFF8E1, 0xFFFFF3D6, P_TILES, 0xFFB2DFDB, F_CHECKER, 0xFFF5F5F5, 0xFF37474F, 0xFFE0C097, 0xFFA0784E, 0xFFFFB300, 0xFF90CAF9, 0xFFECEFF1, 0); break;
            case 2: set(t, 0xFFDDE6EE, 0xFFC9D5E0, P_PLAIN, 0x10000000, F_CARPET, 0xFF78909C, 0xFF607D8B, 0xFF6D4C41, 0xFF3E2723, 0xFF546E7A, 0xFF4FC3F7, 0xFF455A64, 0); break;
            case 3: set(t, 0xFF5C4B8A, 0xFF46386E, P_STARS, 0x33FFFFFF, F_CARPET, 0xFFB39DDB, 0xFF9575CD, 0xFFF3E5F5, 0xFFB39DDB, 0xFF7E57C2, 0xFF1A237E, 0xFFEDE7F6, 0); t.night = true; break;
            case 4: set(t, 0xFF6B8E5A, 0xFF5A7A4B, P_DAMASK, 0x22FFF8E1, F_PLANKS, 0xFF8D6E63, 0xFF795548, 0xFF6D4C41, 0xFF3E2723, 0xFFAD1457, 0xFFB3E5FC, 0xFF4E342E, 0xFF8D6E63); break;
            case 5: set(t, 0xFF6D4C41, 0xFF4E342E, P_PANELS, 0x33000000, F_PARQUET, 0xFFA1887F, 0xFF8D6E63, 0xFF8D6E63, 0xFF4E342E, 0xFF880E4F, 0xFFFFE0B2, 0xFF3E2723, 0); break;
            case 6: set(t, 0xFFFFFBF2, 0xFFF6EAD6, P_ARCHES, 0x55E6C98A, F_MARBLE, 0xFFF5F5F5, 0xFFE0E0E0, 0xFFFFFFFF, 0xFFE6C98A, 0xFFF8BBD0, 0xFFB3E5FC, 0xFFE6C98A, 0); break;
            default: set(t, 0xFFB71C1C, 0xFF8E1414, P_XMAS, 0x22FFFFFF, F_PLANKS, 0xFF8D5A34, 0xFF7A4B2A, 0xFF6D4C41, 0xFF3E2723, 0xFF2E7D32, 0xFF0D1B3D, 0xFFFFFFFF, 0xFF1B5E20); t.night = true; break;
        }
        return t;
    }

    private static void set(Theme t, int wt, int wb, int pat, int pc, int floor, int f1, int f2, int wood, int woodDark, int curtain, int sky, int base, int wains) {
        t.wallTop = wt; t.wallBot = wb; t.pattern = pat; t.patCol = pc; t.floor = floor; t.floor1 = f1; t.floor2 = f2;
        t.wood = wood; t.woodDark = woodDark; t.curtain = curtain; t.sky = sky; t.base = base; t.wainscot = wains;
    }

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);

    public RoomPainter() {
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
    }

    /** @param top world y of the top of the screen (can be negative on tall phones) */
    public void paint(Canvas c, Room room, float top) {
        Theme t = theme(room.world);
        Random rnd = new Random(room.world * 13 + room.layout * 7 + (room.mirrored ? 1 : 0));
        wall(c, t, top, room.world);
        window(c, t, room, rnd);
        decor(c, t, room, rnd);
        floor(c, t);
        for (Room.Furniture f : room.furniture) furniture(c, t, f, room.world);
        for (Room.Hide h : room.hides) hideBack(c, t, h);
        // gentle light from the window + vignette
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(room.windowX + room.windowW / 2, room.windowY + room.windowH, 900,
                t.night ? 0x22FFD180 : 0x33FFFFFF, 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, top, Room.W, Room.H, p);
        p.setColor(0xFF000000);
        p.setShader(new RadialGradient(Room.W / 2, Room.FLOOR - 500, 1150, 0x00000000, t.night ? 0x77000010 : 0x44000000, Shader.TileMode.CLAMP));
        c.drawRect(0, top, Room.W, Room.H, p);
        p.setShader(null);
    }

    // ---------------- walls ----------------

    private void wall(Canvas c, Theme t, float top, int world) {
        vgrad(p, top, Room.FLOOR, t.wallTop, t.wallBot);
        c.drawRect(0, top, Room.W, Room.FLOOR, p);
        p.setShader(null);
        p.setColor(t.patCol);
        switch (t.pattern) {
            case P_STRIPES:
                for (float x = 0; x < Room.W; x += 70) c.drawRect(x, top, x + 30, Room.FLOOR, p);
                p.setColor(0x10FFFFFF);
                for (float x = 34; x < Room.W; x += 70) c.drawRect(x, top, x + 4, Room.FLOOR, p);
                break;
            case P_TILES: {
                float y0 = Room.FLOOR - 560;
                p.setColor(0xFFE0F2F1);
                c.drawRect(0, y0, Room.W, Room.FLOOR, p);
                for (float y = y0; y < Room.FLOOR; y += 56) {
                    for (float x = ((int) ((y - y0) / 56) % 2) * -28; x < Room.W; x += 56) {
                        vgrad(p, y, y + 56, 0xFFE8F5F3, 0xFFB2DFDB);
                        rrect(c, p, x + 2, y + 2, x + 54, y + 54, 6);
                    }
                }
                p.setShader(null);
                break;
            }
            case P_STARS: {
                Random r = new Random(5);
                for (int i = 0; i < 90; i++) {
                    float x = r.nextFloat() * Room.W, y = top + r.nextFloat() * (Room.FLOOR - top);
                    p.setColor(alpha(0xFFFFF59D, 40 + r.nextInt(60)));
                    star(c, p, x, y, 6 + r.nextFloat() * 8, 5, 0.45f);
                }
                break;
            }
            case P_DAMASK:
                for (float y = top - (top % 110); y < Room.FLOOR; y += 110) {
                    for (float x = ((int) (y / 110) % 2) * 55; x < Room.W + 60; x += 110) {
                        oval(c, p, x, y, 16, 26);
                        oval(c, p, x - 22, y + 10, 10, 6);
                        oval(c, p, x + 22, y + 10, 10, 6);
                        oval(c, p, x, y - 34, 5, 8);
                    }
                }
                break;
            case P_PANELS:
                for (float x = 20; x < Room.W; x += 245) {
                    for (float y = 120; y < Room.FLOOR - 100; y += 420) {
                        s.setStrokeWidth(5);
                        s.setColor(0x33000000);
                        rrect(c, s, x, y, x + 205, y + 380, 8);
                        s.setColor(0x22FFFFFF);
                        rrect(c, s, x + 3, y + 3, x + 208, y + 383, 8);
                    }
                }
                break;
            case P_ARCHES:
                s.setStrokeWidth(10);
                s.setColor(0x55E6C98A);
                for (float x = -60; x < Room.W; x += 260) {
                    Path a = new Path();
                    a.moveTo(x, Room.FLOOR);
                    a.lineTo(x, 560);
                    a.cubicTo(x, 330, x + 220, 330, x + 220, 560);
                    a.lineTo(x + 220, Room.FLOOR);
                    c.drawPath(a, s);
                }
                // garlands
                s.setStrokeWidth(8);
                for (float x = 0; x < Room.W; x += 250) {
                    s.setColor(0xFFF8BBD0);
                    Path g = new Path();
                    g.moveTo(x, 200);
                    g.quadTo(x + 125, 300, x + 250, 200);
                    c.drawPath(g, s);
                    p.setColor(0xFFF48FB1);
                    c.drawCircle(x + 125, 252, 16, p);
                    p.setColor(0xFFFFFFFF);
                    c.drawCircle(x + 125, 252, 7, p);
                }
                break;
            case P_XMAS:
                for (float x = 0; x < Room.W; x += 80) c.drawRect(x, top, x + 40, Room.FLOOR, p);
                p.setColor(0x18FFFFFF);
                Random r = new Random(9);
                for (int i = 0; i < 60; i++) star(c, p, r.nextFloat() * Room.W, top + r.nextFloat() * (Room.FLOOR - top), 5 + r.nextFloat() * 6, 6, 0.4f);
                break;
            default:
                break;
        }
        // ceiling shadow / crown moulding
        vgrad(p, top, top + 160, 0x33000000, 0x00000000);
        c.drawRect(0, top, Room.W, top + 160, p);
        p.setShader(null);
        // wainscoting
        if (t.wainscot != 0) {
            float y = Room.FLOOR - 340;
            vgrad(p, y, Room.FLOOR, shade(t.wainscot, 1.1f), shade(t.wainscot, 0.8f));
            c.drawRect(0, y, Room.W, Room.FLOOR, p);
            p.setShader(null);
            p.setColor(shade(t.wainscot, 1.3f));
            c.drawRect(0, y - 14, Room.W, y, p);
            s.setStrokeWidth(4);
            s.setColor(0x33000000);
            for (float x = 20; x < Room.W; x += 160) rrect(c, s, x, y + 40, x + 130, Room.FLOOR - 50, 6);
        }
    }

    private void window(Canvas c, Theme t, Room room, Random rnd) {
        float x = room.windowX, y = room.windowY, w = room.windowW, h = room.windowH;
        // soft shadow
        p.setColor(0x33000000);
        rrect(c, p, x - 14, y - 6, x + w + 22, y + h + 26, 10);
        // sky
        if (t.night) vgrad(p, y, y + h, 0xFF0B1033, 0xFF283593);
        else vgrad(p, y, y + h, shade(t.sky, 0.85f), 0xFFE1F5FE);
        c.drawRect(x, y, x + w, y + h, p);
        p.setShader(null);
        c.save();
        c.clipRect(x, y, x + w, y + h);
        if (t.night) {
            p.setColor(0xFFFFF9C4);
            c.drawCircle(x + w * 0.72f, y + h * 0.28f, 30, p);
            p.setColor(t.sky == 0xFF0D1B3D ? 0xFF0D1B3D : 0xFF1A237E);
            c.drawCircle(x + w * 0.72f + 14, y + h * 0.28f - 8, 26, p);
            p.setColor(0xCCFFFFFF);
            for (int i = 0; i < 18; i++) c.drawCircle(x + rnd.nextFloat() * w, y + rnd.nextFloat() * h * 0.7f, 1.5f + rnd.nextFloat() * 2, p);
            if (room.world == 7) {
                // snowy roofs and falling snow
                p.setColor(0xFFECEFF1);
                c.drawRect(x, y + h * 0.8f, x + w, y + h, p);
                for (int i = 0; i < 40; i++) c.drawCircle(x + rnd.nextFloat() * w, y + rnd.nextFloat() * h, 2 + rnd.nextFloat() * 3, p);
            }
        } else if (room.world == 2) {
            // city skyline
            for (int i = 0; i < 9; i++) {
                float bw = 30 + rnd.nextFloat() * 40, bh = h * (0.25f + rnd.nextFloat() * 0.5f);
                float bx = x + i * w / 8f - 10;
                p.setColor(Gfx.mix(0xFF90A4AE, 0xFF546E7A, rnd.nextFloat()));
                c.drawRect(bx, y + h - bh, bx + bw, y + h, p);
                p.setColor(0x88FFF59D);
                for (float wy = y + h - bh + 10; wy < y + h - 10; wy += 22)
                    for (float wx = bx + 6; wx < bx + bw - 8; wx += 14) if (rnd.nextFloat() < 0.4f) c.drawRect(wx, wy, wx + 7, wy + 10, p);
            }
        } else {
            // clouds, hills, a tree
            p.setColor(0xEEFFFFFF);
            for (int i = 0; i < 3; i++) {
                float cx = x + rnd.nextFloat() * w, cy = y + 40 + rnd.nextFloat() * h * 0.35f;
                c.drawCircle(cx, cy, 22, p);
                c.drawCircle(cx + 24, cy + 6, 18, p);
                c.drawCircle(cx - 24, cy + 8, 16, p);
            }
            p.setColor(0xFF81C784);
            oval(c, p, x + w * 0.3f, y + h * 1.05f, w * 0.6f, h * 0.3f);
            p.setColor(0xFF66BB6A);
            oval(c, p, x + w * 0.9f, y + h * 1.1f, w * 0.5f, h * 0.32f);
        }
        c.restore();
        // frame + cross bars
        int frame = room.world == 5 || room.world == 4 ? 0xFF4E342E : 0xFFFAFAFA;
        s.setColor(frame);
        s.setStrokeWidth(14);
        c.drawRect(x, y, x + w, y + h, s);
        s.setStrokeWidth(8);
        c.drawLine(x + w / 2, y, x + w / 2, y + h, s);
        c.drawLine(x, y + h * 0.45f, x + w, y + h * 0.45f, s);
        // glass reflection
        p.setColor(0x22FFFFFF);
        c.drawPath(poly(x + 20, y + h, x + 90, y, x + 130, y, x + 60, y + h), p);
        // sill
        vgrad(p, y + h, y + h + 24, shade(frame, 1f), shade(frame, 0.8f));
        rrect(c, p, x - 24, y + h, x + w + 24, y + h + 22, 6);
        p.setShader(null);
        // curtains
        if (room.world != 1 && room.world != 2) {
            for (int side = 0; side < 2; side++) {
                float cx0 = side == 0 ? x - 50 : x + w - 20;
                vgrad(p, y - 40, y + h + 60, shade(t.curtain, 1.1f), shade(t.curtain, 0.75f));
                Path cp = new Path();
                cp.moveTo(cx0, y - 40);
                cp.lineTo(cx0 + 70, y - 40);
                cp.quadTo(cx0 + (side == 0 ? 80 : -10), y + h * 0.5f, cx0 + (side == 0 ? 60 : 10), y + h + 60);
                cp.lineTo(cx0 + (side == 0 ? 0 : 70), y + h + 60);
                cp.close();
                c.drawPath(cp, p);
                p.setShader(null);
                s.setStrokeWidth(3);
                s.setColor(0x33000000);
                for (int k = 1; k < 4; k++) c.drawLine(cx0 + k * 17, y - 30, cx0 + k * 17 + (side == 0 ? 6 : -6), y + h + 50, s);
            }
            p.setColor(0xFF8D6E63);
            rrect(c, p, x - 70, y - 52, x + w + 70, y - 38, 7);
        }
    }

    private void decor(Canvas c, Theme t, Room room, Random rnd) {
        // a picture frame somewhere free on the wall
        float fx = room.windowX > 500 ? 120 : 640, fy = 230;
        boolean free = true;
        for (Room.Furniture f : room.furniture) if (f.y < fy + 180 && f.y + f.h > fy && f.x < fx + 170 && f.x + f.w > fx) free = false;
        if (free && room.world != 6) {
            p.setColor(0x33000000);
            rrect(c, p, fx + 6, fy + 8, fx + 166, fy + 138, 4);
            vgrad(p, fy, fy + 130, 0xFFD4A64A, 0xFF9C7420);
            rrect(c, p, fx, fy, fx + 160, fy + 130, 4);
            p.setShader(null);
            p.setColor(room.world == 3 ? 0xFF283593 : 0xFFB3E5FC);
            c.drawRect(fx + 14, fy + 14, fx + 146, fy + 116, p);
            // tiny painting: a fish (what else would a cat hang?)
            p.setColor(0xFFFF8A65);
            oval(c, p, fx + 80, fy + 66, 34, 18);
            c.drawPath(poly(fx + 110, fy + 66, fx + 132, fy + 50, fx + 132, fy + 82), p);
            p.setColor(0xFF263238);
            c.drawCircle(fx + 62, fy + 61, 4, p);
        }
        // light switch & socket
        p.setColor(0xFFF5F5F5);
        rrect(c, p, 20, Room.FLOOR - 120, 52, Room.FLOOR - 80, 4);
        if (room.world == 6) {
            // fairy lights along the top
            for (float x = 0; x < Room.W; x += 40) {
                float y = 120 + (float) Math.sin(x / 70) * 16;
                p.setColor(alpha(rnd.nextBoolean() ? 0xFFFFF59D : 0xFFFFCC80, 230));
                c.drawCircle(x, y, 7, p);
            }
        }
        if (room.world == 7) {
            s.setStrokeWidth(4);
            s.setColor(0xFF1B5E20);
            Path g = new Path();
            g.moveTo(0, 110);
            for (float x = 0; x < Room.W; x += 125) g.quadTo(x + 62, 170, x + 125, 110);
            c.drawPath(g, s);
            int[] cols = {0xFFFF5252, 0xFFFFEB3B, 0xFF69F0AE, 0xFF40C4FF, 0xFFFF80AB};
            for (int i = 0; i < 40; i++) {
                float x = i * 25 + 10;
                float k = (x % 125) / 125f;
                float y = 110 + 60 * 4 * k * (1 - k) * 0.5f + 6;
                p.setColor(cols[i % cols.length]);
                oval(c, p, x, y, 6, 9);
            }
        }
    }

    private void floor(Canvas c, Theme t) {
        float y = Room.FLOOR;
        // baseboard
        vgrad(p, y - 36, y, shade(t.base, 1.05f), shade(t.base, 0.8f));
        c.drawRect(0, y - 36, Room.W, y, p);
        p.setShader(null);
        vgrad(p, y, Room.H, t.floor1, shade(t.floor2, 0.7f));
        c.drawRect(0, y, Room.W, Room.H, p);
        p.setShader(null);
        switch (t.floor) {
            case F_PLANKS:
                s.setStrokeWidth(3);
                for (int row = 0; row < 8; row++) {
                    float y0 = y + row * 34 * (1 + row * 0.15f);
                    float y1 = y + (row + 1) * 34 * (1 + (row + 1) * 0.15f);
                    s.setColor(0x33000000);
                    c.drawLine(0, y1, Room.W, y1, s);
                    for (float x = (row % 2) * 110; x < Room.W; x += 220) c.drawLine(x, y0, x, y1, s);
                    s.setColor(0x14FFFFFF);
                    c.drawLine(0, y0 + 6, Room.W, y0 + 6, s);
                }
                break;
            case F_CHECKER:
                for (int row = 0; row < 7; row++) {
                    float y0 = y + row * 40 * (1 + row * 0.12f), y1 = y + (row + 1) * 40 * (1 + (row + 1) * 0.12f);
                    for (int k = 0; k < 14; k++) {
                        if ((k + row) % 2 == 0) continue;
                        p.setColor(0x99263238);
                        c.drawRect(k * 80 - row * 6, y0, k * 80 + 80 - row * 6, y1, p);
                    }
                }
                break;
            case F_CARPET:
                p.setColor(0x14000000);
                Random r = new Random(3);
                for (int i = 0; i < 400; i++) c.drawCircle(r.nextFloat() * Room.W, y + r.nextFloat() * (Room.H - y), 2, p);
                break;
            case F_PARQUET:
                s.setStrokeWidth(2);
                s.setColor(0x33000000);
                for (float x = -300; x < Room.W; x += 60) {
                    c.drawLine(x, y, x + 270, Room.H, s);
                    c.drawLine(x + 270, y, x, Room.H, s);
                }
                break;
            case F_MARBLE:
                s.setStrokeWidth(2);
                s.setColor(0x22000000);
                for (float x = 0; x < Room.W; x += 160) c.drawLine(x, y, x - 60, Room.H, s);
                s.setColor(0x18795548);
                Random mr = new Random(8);
                for (int i = 0; i < 12; i++) {
                    Path v = new Path();
                    float vx = mr.nextFloat() * Room.W, vy = y + mr.nextFloat() * 200;
                    v.moveTo(vx, vy);
                    v.cubicTo(vx + 40, vy + 20, vx + 60, vy - 10, vx + 120, vy + 30);
                    c.drawPath(v, s);
                }
                break;
        }
        // rug for cosy rooms
        if (t.floor == F_PLANKS) {
            p.setColor(0x55000000);
            oval(c, p, 420, y + 140, 330, 50);
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(420, y + 130, 330, new int[]{0xFFE57373, 0xFFC62828, 0xFF8E1B1B}, null, Shader.TileMode.CLAMP));
            c.save();
            c.scale(1f, 0.15f, 420, y + 130);
            c.drawCircle(420, y + 130, 320, p);
            c.restore();
            p.setShader(null);
        }
        // shadow where floor meets wall
        vgrad(p, y, y + 50, 0x44000000, 0x00000000);
        c.drawRect(0, y, Room.W, y + 50, p);
        p.setShader(null);
    }

    // ---------------- furniture ----------------

    private void woodBox(Canvas c, float l, float t, float r, float b, int wood, float rad) {
        vgrad(p, t, b, shade(wood, 1.12f), shade(wood, 0.78f));
        rrect(c, p, l, t, r, b, rad);
        p.setShader(null);
        // grain
        s.setStrokeWidth(2);
        s.setColor(0x16000000);
        for (float y = t + 12; y < b - 6; y += 17) {
            Path g = new Path();
            g.moveTo(l + 4, y);
            g.cubicTo(l + (r - l) * 0.3f, y - 4, l + (r - l) * 0.6f, y + 5, r - 4, y);
            c.drawPath(g, s);
        }
    }

    private void top(Canvas c, float l, float y, float r, int color, float thick) {
        vgrad(p, y - 2, y + thick, shade(color, 1.3f), shade(color, 0.95f));
        rrect(c, p, l - 6, y - 2, r + 6, y + thick, 5);
        p.setShader(null);
        p.setColor(0x33FFFFFF);
        c.drawRect(l - 4, y - 1, r + 4, y + 2, p);
    }

    private void floorShadow(Canvas c, float l, float r) {
        shadow(c, p, (l + r) / 2, Room.FLOOR + 6, (r - l) * 0.6f, 18, 90);
    }

    private void wallShadow(Canvas c, float l, float t, float r, float b) {
        p.setColor(0x26000000);
        rrect(c, p, l + 8, t + 10, r + 12, b + 14, 8);
    }

    private void legs(Canvas c, float l, float r, float y0, int wood, boolean turned) {
        float y1 = Room.FLOOR;
        for (float lx : new float[]{l + 12, r - 26}) {
            hgrad(p, lx, lx + 14, shade(wood, 1.05f), shade(wood, 0.7f));
            if (turned) {
                Path leg = new Path();
                leg.moveTo(lx, y0);
                leg.lineTo(lx + 14, y0);
                leg.quadTo(lx + 22, (y0 + y1) / 2, lx + 12, y1);
                leg.lineTo(lx + 2, y1);
                leg.quadTo(lx - 8, (y0 + y1) / 2, lx, y0);
                c.drawPath(leg, p);
            } else c.drawRect(lx, y0, lx + 14, y1, p);
            p.setShader(null);
        }
    }

    private void furniture(Canvas c, Theme t, Room.Furniture f, int world) {
        float l = f.x, r = f.x + f.w, y = f.y, b = f.y + f.h;
        int wood = t.wood, dark = t.woodDark;
        switch (f.kind) {
            case Room.TABLE:
            case Room.SIDE_TABLE:
            case Room.COFFEE_TABLE:
            case Room.NIGHTSTAND: {
                floorShadow(c, l, r);
                boolean drawer = f.kind == Room.NIGHTSTAND;
                if (world == 6) {
                    // tablecloth to the floor
                    vgrad(p, y, Room.FLOOR, 0xFFFFFFFF, 0xFFE0E0E0);
                    Path cl = new Path();
                    cl.moveTo(l - 10, y);
                    cl.lineTo(r + 10, y);
                    cl.lineTo(r + 22, Room.FLOOR);
                    cl.lineTo(l - 22, Room.FLOOR);
                    cl.close();
                    c.drawPath(cl, p);
                    p.setShader(null);
                    s.setStrokeWidth(3);
                    s.setColor(0x14000000);
                    for (float x = l + 20; x < r; x += 40) c.drawLine(x, y + 20, x + (x - (l + r) / 2) * 0.05f, Room.FLOOR, s);
                    p.setColor(0xFFF8BBD0);
                    c.drawRect(l - 14, y + 6, r + 14, y + 26, p);
                    top(c, l, y, r, 0xFFFFFFFF, 10);
                    break;
                }
                legs(c, l, r, y + 14, dark, f.kind == Room.SIDE_TABLE);
                if (drawer) woodBox(c, l + 4, y + 10, r - 4, y + 110, wood, 6);
                else woodBox(c, l, y + 8, r, y + 34, shade(wood, 0.9f), 4);
                if (drawer) {
                    p.setColor(0xFFFFD54F);
                    c.drawCircle((l + r) / 2, y + 60, 6, p);
                }
                if (f.kind == Room.COFFEE_TABLE) {
                    woodBox(c, l + 14, y + 80, r - 14, y + 96, shade(wood, 0.85f), 3);
                }
                top(c, l, y, r, wood, 14);
                break;
            }
            case Room.SHELF:
            case Room.LEDGE: {
                wallShadow(c, l, y, r, y + f.h);
                if (f.kind == Room.LEDGE) {
                    vgrad(p, y, y + f.h, 0xFFFFF8E1, 0xFFE6C98A);
                    rrect(c, p, l, y, r, y + f.h, 6);
                    p.setShader(null);
                    p.setColor(0xFFE6C98A);
                    for (float x = l + 20; x < r; x += 50) c.drawPath(poly(x, y + f.h, x + 25, y + f.h, x + 12.5f, y + f.h + 22), p);
                    break;
                }
                // brackets
                for (float bx : new float[]{l + 24, r - 40}) {
                    p.setColor(shade(dark, 0.9f));
                    c.drawPath(poly(bx, y + f.h, bx + 16, y + f.h, bx + 16, y + f.h + 50, bx, y + f.h + 10), p);
                }
                top(c, l, y, r, wood, f.h);
                break;
            }
            case Room.BOOKCASE:
            case Room.DISPLAY:
            case Room.CHINA_CABINET: {
                floorShadow(c, l, r);
                wallShadow(c, l, y, r, Room.FLOOR - 10);
                woodBox(c, l, y, r, Room.FLOOR, f.kind == Room.CHINA_CABINET ? 0xFFFFF8E1 : wood, 6);
                // inner back
                p.setColor(f.kind == Room.DISPLAY ? 0xFF3E2723 : (f.kind == Room.CHINA_CABINET ? 0xFFB2DFDB : shade(dark, 0.9f)));
                float bottomShelf = f.shelves[f.shelves.length - 1];
                c.drawRect(l + 12, y + 16, r - 12, bottomShelf, p);
                // books on lower shelves for bookcases (decor, between shelves)
                for (int k = 0; k < f.shelves.length; k++) {
                    float sy = f.shelves[k];
                    top(c, l + 6, sy, r - 6, f.kind == Room.CHINA_CABINET ? 0xFFFFFFFF : wood, 12);
                    if (f.kind == Room.DISPLAY && k > 0) {
                        p.setColor(0x2AFFFFFF);
                        c.drawRect(l + 12, f.shelves[k - 1] + 14, r - 12, sy, p);
                    }
                }
                // base drawer
                woodBox(c, l + 8, bottomShelf + 14, r - 8, Room.FLOOR - 8, shade(f.kind == Room.CHINA_CABINET ? 0xFFFFF8E1 : wood, 0.9f), 4);
                p.setColor(0xFFFFD54F);
                c.drawCircle((l + r) / 2, (bottomShelf + Room.FLOOR) / 2, 6, p);
                // crown
                top(c, l - 4, y - 8, r + 4, shade(wood, 0.9f), 14);
                break;
            }
            case Room.COUNTER: {
                floorShadow(c, l, r);
                woodBox(c, l, y + 14, r, Room.FLOOR - 12, 0xFFF5F5F5, 4);
                p.setColor(0xFF263238);
                c.drawRect(l + 10, Room.FLOOR - 16, r - 10, Room.FLOOR, p);
                // doors
                s.setStrokeWidth(4);
                s.setColor(0x22000000);
                float dw = (r - l) / Math.max(1, Math.round((r - l) / 110f));
                for (float x = l; x < r - 10; x += dw) {
                    rrect(c, s, x + 10, y + 60, x + dw - 10, Room.FLOOR - 30, 6);
                    p.setColor(0xFF90A4AE);
                    rrect(c, p, x + dw - 28, y + 100, x + dw - 22, y + 150, 3);
                }
                // drawer row
                s.setColor(0x22000000);
                c.drawLine(l + 6, y + 50, r - 6, y + 50, s);
                top(c, l, y, r, 0xFF8D6E63, 16);
                break;
            }
            case Room.WALL_CABINET: {
                wallShadow(c, l, y, r, y + f.h);
                woodBox(c, l, y, r, y + f.h, 0xFFF5F5F5, 4);
                s.setStrokeWidth(4);
                s.setColor(0x22000000);
                float dw = (r - l) / 2;
                for (int k = 0; k < 2; k++) {
                    rrect(c, s, l + k * dw + 10, y + 14, l + (k + 1) * dw - 10, y + f.h - 14, 6);
                    p.setColor(0xFF90A4AE);
                    float hx = k == 0 ? l + dw - 24 : l + dw + 18;
                    rrect(c, p, hx, y + f.h - 70, hx + 6, y + f.h - 30, 3);
                }
                top(c, l, y, r, 0xFFE0E0E0, 10);
                break;
            }
            case Room.FRIDGE: {
                floorShadow(c, l, r);
                hgrad(p, l, r, 0xFFFFFFFF, 0xFFCFD8DC);
                rrect(c, p, l, y, r, Room.FLOOR - 4, 18);
                p.setShader(null);
                s.setStrokeWidth(4);
                s.setColor(0x33000000);
                c.drawLine(l + 4, y + (Room.FLOOR - y) * 0.38f, r - 4, y + (Room.FLOOR - y) * 0.38f, s);
                p.setColor(0xFF90A4AE);
                rrect(c, p, r - 30, y + 60, r - 20, y + 200, 5);
                rrect(c, p, r - 30, y + (Room.FLOOR - y) * 0.45f, r - 20, y + (Room.FLOOR - y) * 0.45f + 180, 5);
                // magnets & a drawing
                p.setColor(0xFFFFF59D);
                c.drawRect(l + 40, y + 340, l + 120, y + 430, p);
                p.setColor(0xFFE53935);
                c.drawCircle(l + 80, y + 336, 8, p);
                p.setColor(0xFF43A047);
                c.drawCircle(l + 60, y + 120, 10, p);
                p.setColor(0xFF1E88E5);
                c.drawCircle(l + 110, y + 150, 10, p);
                s.setStrokeWidth(3);
                s.setColor(0xFFFF7043);
                c.drawCircle(l + 80, y + 385, 18, s);
                p.setColor(0x44FFFFFF);
                c.drawRect(l + 10, y + 10, l + 22, Room.FLOOR - 20, p);
                break;
            }
            case Room.DESK: {
                floorShadow(c, l, r);
                // drawer column + legs
                woodBox(c, l + 6, y + 12, l + 130, Room.FLOOR - 4, wood, 4);
                for (int k = 0; k < 3; k++) {
                    float dy = y + 30 + k * ((Room.FLOOR - y - 40) / 3f);
                    s.setStrokeWidth(3);
                    s.setColor(0x33000000);
                    rrect(c, s, l + 16, dy, l + 120, dy + (Room.FLOOR - y - 60) / 3f, 4);
                    p.setColor(0xFFB0BEC5);
                    rrect(c, p, l + 52, dy + 28, l + 84, dy + 36, 3);
                }
                hgrad(p, r - 26, r - 8, shade(dark, 1f), shade(dark, 0.7f));
                c.drawRect(r - 26, y + 12, r - 8, Room.FLOOR, p);
                p.setShader(null);
                top(c, l, y, r, wood, 18);
                break;
            }
            case Room.FILING: {
                floorShadow(c, l, r);
                hgrad(p, l, r, 0xFFB0BEC5, 0xFF78909C);
                rrect(c, p, l, y, r, Room.FLOOR, 6);
                p.setShader(null);
                for (int k = 0; k < 3; k++) {
                    float dy = y + 16 + k * ((Room.FLOOR - y - 20) / 3f);
                    s.setStrokeWidth(3);
                    s.setColor(0x44000000);
                    rrect(c, s, l + 10, dy, r - 10, dy + (Room.FLOOR - y - 40) / 3f, 4);
                    p.setColor(0xFFECEFF1);
                    rrect(c, p, (l + r) / 2 - 22, dy + 24, (l + r) / 2 + 22, dy + 34, 3);
                }
                top(c, l, y, r, 0xFF90A4AE, 10);
                break;
            }
            case Room.DRESSER:
            case Room.SIDEBOARD:
            case Room.VANITY:
            case Room.PIANO: {
                floorShadow(c, l, r);
                if (f.kind == Room.VANITY) {
                    // mirror above
                    p.setColor(0xFFFFE082);
                    oval(c, p, (l + r) / 2, y - 150, 90, 120);
                    vgrad(p, y - 270, y - 30, 0xFFE1F5FE, 0xFF90CAF9);
                    oval(c, p, (l + r) / 2, y - 150, 78, 108);
                    p.setShader(null);
                    p.setColor(0x44FFFFFF);
                    c.drawPath(poly((l + r) / 2 - 50, y - 120, (l + r) / 2 - 10, y - 240, (l + r) / 2 + 10, y - 230, (l + r) / 2 - 30, y - 100), p);
                }
                int col = f.kind == Room.PIANO ? 0xFF212121 : wood;
                legs(c, l + 4, r - 4, Room.FLOOR - 30, dark, true);
                woodBox(c, l, y + 10, r, Room.FLOOR - 26, col, 6);
                if (f.kind == Room.PIANO) {
                    p.setColor(0xFFFAFAFA);
                    c.drawRect(l + 20, y + 120, r - 20, y + 160, p);
                    p.setColor(0xFF111111);
                    for (float x = l + 30; x < r - 30; x += 22) c.drawRect(x, y + 120, x + 11, y + 145, p);
                    p.setColor(0x33FFFFFF);
                    c.drawRect(l + 12, y + 20, r - 12, y + 30, p);
                } else {
                    int rows = f.kind == Room.SIDEBOARD ? 1 : 3;
                    float h = (Room.FLOOR - 40 - y - 20) / rows;
                    for (int k = 0; k < rows; k++) {
                        int cols = f.kind == Room.SIDEBOARD ? 3 : 2;
                        float cw = (r - l - 20) / cols;
                        for (int q = 0; q < cols; q++) {
                            float dx = l + 10 + q * cw, dy = y + 24 + k * h;
                            s.setStrokeWidth(3);
                            s.setColor(0x33000000);
                            rrect(c, s, dx + 4, dy, dx + cw - 4, dy + h - 8, 5);
                            p.setColor(0xFFFFD54F);
                            c.drawCircle(dx + cw / 2, dy + h / 2 - 4, 6, p);
                        }
                    }
                }
                top(c, l, y, r, shade(col, 1.05f), 14);
                break;
            }
            case Room.MANTEL: {
                // fireplace with fire
                float fl = l + 40, fr = r - 40, ft = y + 110;
                vgrad(p, y, Room.FLOOR, 0xFFD7CCC8, 0xFFA1887F);
                c.drawRect(l + 10, y + 14, r - 10, Room.FLOOR, p);
                p.setShader(null);
                s.setStrokeWidth(2);
                s.setColor(0x22000000);
                for (float by = y + 40; by < Room.FLOOR; by += 30) {
                    c.drawLine(l + 10, by, r - 10, by, s);
                    for (float bx = l + 10 + ((int) (by / 30) % 2) * 30; bx < r - 10; bx += 60) c.drawLine(bx, by - 30, bx, by, s);
                }
                p.setColor(0xFF1A1110);
                Path arch = new Path();
                arch.moveTo(fl, Room.FLOOR);
                arch.lineTo(fl, ft + 40);
                arch.quadTo((fl + fr) / 2, ft - 20, fr, ft + 40);
                arch.lineTo(fr, Room.FLOOR);
                arch.close();
                c.drawPath(arch, p);
                // logs and flames
                p.setColor(0xFF5D4037);
                rrect(c, p, fl + 20, Room.FLOOR - 40, fr - 20, Room.FLOOR - 16, 10);
                p.setColor(0xFF000000);
                p.setShader(new RadialGradient((fl + fr) / 2, Room.FLOOR - 60, 120, new int[]{0xFFFFF59D, 0xFFFF9800, 0x00FF5722}, new float[]{0f, 0.5f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle((fl + fr) / 2, Room.FLOOR - 60, 120, p);
                p.setShader(null);
                p.setColor(0xFFFF7043);
                c.drawPath(poly((fl + fr) / 2 - 50, Room.FLOOR - 40, (fl + fr) / 2 - 20, Room.FLOOR - 140, (fl + fr) / 2, Room.FLOOR - 60, (fl + fr) / 2 + 20, Room.FLOOR - 160, (fl + fr) / 2 + 50, Room.FLOOR - 40), p);
                p.setColor(0xFFFFCA28);
                c.drawPath(poly((fl + fr) / 2 - 25, Room.FLOOR - 40, (fl + fr) / 2, Room.FLOOR - 110, (fl + fr) / 2 + 25, Room.FLOOR - 40), p);
                top(c, l - 10, y, r + 10, 0xFF6D4C41, 22);
                if (world == 7) {
                    // stockings
                    for (int k = 0; k < 3; k++) {
                        float sx = l + 50 + k * (r - l - 100) / 2f;
                        p.setColor(k % 2 == 0 ? 0xFFD32F2F : 0xFF388E3C);
                        Path st = new Path();
                        st.moveTo(sx, y + 22);
                        st.lineTo(sx + 30, y + 22);
                        st.lineTo(sx + 30, y + 90);
                        st.quadTo(sx + 30, y + 110, sx + 55, y + 110);
                        st.lineTo(sx + 55, y + 128);
                        st.lineTo(sx + 10, y + 128);
                        st.quadTo(sx, y + 128, sx, y + 110);
                        st.close();
                        c.drawPath(st, p);
                        p.setColor(0xFFFFFFFF);
                        c.drawRect(sx - 3, y + 22, sx + 33, y + 38, p);
                    }
                }
                break;
            }
            case Room.PEDESTAL: {
                floorShadow(c, l, r);
                hgrad(p, l, r, 0xFFFAFAFA, 0xFFB0BEC5);
                c.drawRect(l + 14, y + 20, r - 14, Room.FLOOR - 20, p);
                p.setShader(null);
                s.setStrokeWidth(3);
                s.setColor(0x22000000);
                for (float x = l + 26; x < r - 20; x += 16) c.drawLine(x, y + 30, x, Room.FLOOR - 30, s);
                top(c, l, y, r, 0xFFECEFF1, 20);
                top(c, l, Room.FLOOR - 24, r, 0xFFCFD8DC, 24);
                // velvet rope post
                break;
            }
            case Room.CAKE_TABLE: {
                vgrad(p, y, Room.FLOOR, 0xFFFFFFFF, 0xFFF3E5F5);
                Path cl = new Path();
                cl.moveTo(l - 10, y);
                cl.lineTo(r + 10, y);
                cl.lineTo(r + 30, Room.FLOOR);
                cl.lineTo(l - 30, Room.FLOOR);
                cl.close();
                c.drawPath(cl, p);
                p.setShader(null);
                // swags
                s.setStrokeWidth(6);
                s.setColor(0xFFF8BBD0);
                for (float x = l; x < r; x += 80) {
                    Path g = new Path();
                    g.moveTo(x, y + 14);
                    g.quadTo(x + 40, y + 60, x + 80, y + 14);
                    c.drawPath(g, s);
                    p.setColor(0xFFF48FB1);
                    c.drawCircle(x, y + 16, 9, p);
                }
                top(c, l, y, r, 0xFFFFFFFF, 12);
                break;
            }
            case Room.CHANDELIER: {
                float cx = (l + r) / 2;
                s.setStrokeWidth(4);
                s.setColor(0xFFBF9B30);
                c.drawLine(cx, -2000, cx, y - 40, s);
                vgrad(p, y - 40, y + 30, 0xFFFFE082, 0xFFBF9B30);
                Path body = new Path();
                body.moveTo(l, y);
                body.lineTo(r, y);
                body.quadTo(cx + 40, y + 70, cx, y + 90);
                body.quadTo(cx - 40, y + 70, l, y);
                c.drawPath(body, p);
                p.setShader(null);
                for (float x = l + 10; x <= r - 10; x += (r - l - 20) / 5f) {
                    p.setColor(0xFFFFF8E1);
                    c.drawRect(x - 5, y - 30, x + 5, y, p);
                    p.setColor(0xFFFFCA28);
                    oval(c, p, x, y - 38, 6, 10);
                    p.setColor(0xFF000000);
                    p.setShader(new RadialGradient(x, y - 38, 40, 0x66FFF59D, 0x00FFF59D, Shader.TileMode.CLAMP));
                    c.drawCircle(x, y - 38, 40, p);
                    p.setShader(null);
                    p.setColor(0xAAE1F5FE);
                    c.drawPath(poly(x - 6, y + 8, x + 6, y + 8, x, y + 34), p);
                }
                top(c, l, y, r, 0xFFFFD54F, 10);
                break;
            }
            case Room.TREE: {
                float cx = l + f.w / 2;
                floorShadow(c, l, r);
                // pot
                vgrad(p, Room.FLOOR - 90, Room.FLOOR, 0xFFD32F2F, 0xFF8E1B1B);
                c.drawPath(poly(cx - 60, Room.FLOOR - 90, cx + 60, Room.FLOOR - 90, cx + 45, Room.FLOOR, cx - 45, Room.FLOOR), p);
                p.setShader(null);
                p.setColor(0xFF5D4037);
                c.drawRect(cx - 14, f.shelves[f.shelves.length - 1], cx + 14, Room.FLOOR - 90, p);
                // tiers from the bottom up
                for (int k = f.shelves.length - 1; k >= 0; k--) {
                    float frac = 0.42f + 0.58f * k / Math.max(1, f.shelves.length - 1);
                    float half = f.w * 0.5f * frac + 30;
                    float ty = f.shelves[k];
                    float tip = k == 0 ? y - 110 : f.shelves[k - 1] - 30;
                    vgrad(p, tip, ty + 30, 0xFF2E7D32, 0xFF1B5E20);
                    Path tri = new Path();
                    tri.moveTo(cx, tip);
                    tri.lineTo(cx + half, ty + 20);
                    tri.quadTo(cx, ty + 50, cx - half, ty + 20);
                    tri.close();
                    c.drawPath(tri, p);
                    p.setShader(null);
                    // branch ledge the cat stands on
                    p.setColor(0xFF1B5E20);
                    oval(c, p, cx, ty + 6, half - 30, 12);
                    // tinsel
                    s.setStrokeWidth(5);
                    s.setColor(0xCCFFD54F);
                    Path ts = new Path();
                    ts.moveTo(cx - half + 20, ty + 10);
                    ts.quadTo(cx, ty + 40, cx + half - 20, ty + 4);
                    c.drawPath(ts, s);
                }
                // lights
                Random r2 = new Random(4);
                int[] cols = {0xFFFF5252, 0xFFFFEB3B, 0xFF69F0AE, 0xFF40C4FF};
                for (int i = 0; i < 26; i++) {
                    float yy = y - 60 + r2.nextFloat() * (Room.FLOOR - 100 - y);
                    float k = (yy - (y - 110)) / (Room.FLOOR - 90 - (y - 110));
                    float hw = (f.w * 0.5f + 20) * Math.max(0.1f, k);
                    p.setColor(cols[i % 4]);
                    c.drawCircle(cx - hw + r2.nextFloat() * hw * 2, yy, 6, p);
                }
                break;
            }
        }
    }

    private void hideBack(Canvas c, Theme t, Room.Hide h) {
        if (h.kind == Room.HIDE_CLOTH) return;
        float l = h.x1, r = h.x2, y = Room.FLOOR;
        shadow(c, p, (l + r) / 2, y + 4, (r - l) * 0.6f, 14, 90);
        if (h.kind == Room.HIDE_BOX || h.kind == Room.HIDE_GIFT) {
            // inside of the box (dark)
            p.setColor(h.kind == Room.HIDE_GIFT ? 0xFF7F1010 : 0xFF8D6E46);
            c.drawRect(l + 6, y - 92, r - 6, y - 60, p);
        }
    }

    /** Front part of a hiding spot, drawn after the cat. */
    public void hideFront(Canvas c, Room.Hide h, float time) {
        float l = h.x1, r = h.x2, y = Room.FLOOR;
        switch (h.kind) {
            case Room.HIDE_BOX: {
                vgrad(p, y - 90, y, 0xFFD7A86E, 0xFFB07F45);
                c.drawRect(l, y - 90, r, y, p);
                p.setShader(null);
                p.setColor(0xFFC69257);
                c.drawPath(poly(l, y - 90, l - 18, y - 120, l + 30, y - 116, l + 40, y - 90), p);
                c.drawPath(poly(r, y - 90, r + 18, y - 122, r - 30, y - 116, r - 40, y - 90), p);
                p.setColor(0x55FFFFFF);
                c.drawRect(l + 10, y - 60, r - 10, y - 50, p);
                s.setStrokeWidth(3);
                s.setColor(0x33000000);
                c.drawLine((l + r) / 2, y - 90, (l + r) / 2, y - 60, s);
                p.setColor(0xFF6D4C41);
                p.setTextSize(20);
                p.setFakeBoldText(true);
                c.drawText("FRAGILE", l + 12, y - 22, p);
                p.setFakeBoldText(false);
                break;
            }
            case Room.HIDE_GIFT: {
                vgrad(p, y - 90, y, 0xFFE53935, 0xFFB71C1C);
                c.drawRect(l, y - 90, r, y, p);
                p.setShader(null);
                p.setColor(0xFFFFD54F);
                c.drawRect((l + r) / 2 - 9, y - 90, (l + r) / 2 + 9, y, p);
                p.setColor(0xFFE53935);
                c.drawPath(poly(l - 8, y - 90, l + 40, y - 112, l + 30, y - 90), p);
                break;
            }
            case Room.HIDE_BASKET: {
                vgrad(p, y - 84, y, 0xFFD4B483, 0xFFA1824E);
                c.drawPath(poly(l, y - 84, r, y - 84, r - 10, y, l + 10, y), p);
                p.setShader(null);
                s.setStrokeWidth(3);
                s.setColor(0x44000000);
                for (float yy = y - 74; yy < y; yy += 12) c.drawLine(l + 4, yy, r - 4, yy, s);
                for (float xx = l + 14; xx < r; xx += 16) c.drawLine(xx, y - 84, xx + 2, y, s);
                // a sock hanging out
                p.setColor(0xFF42A5F5);
                rrect(c, p, r - 30, y - 96, r - 12, y - 60, 6);
                p.setColor(0xFFD4B483);
                rrect(c, p, l - 4, y - 92, r + 4, y - 80, 6);
                break;
            }
            case Room.HIDE_PLANT: {
                float cx = (l + r) / 2;
                vgrad(p, y - 80, y, 0xFFE0E0E0, 0xFF9E9E9E);
                c.drawPath(poly(cx - 45, y - 80, cx + 45, y - 80, cx + 34, y, cx - 34, y), p);
                p.setShader(null);
                for (int k = 0; k < 9; k++) {
                    float a = -1.3f + k * 0.33f;
                    float sw = (float) Math.sin(time * 1.3f + k) * 0.03f;
                    p.setColor(k % 2 == 0 ? 0xFF388E3C : 0xFF2E7D32);
                    c.save();
                    c.rotate((float) Math.toDegrees(a + sw), cx, y - 80);
                    oval(c, p, cx, y - 170, 16, 90);
                    c.restore();
                }
                break;
            }
            case Room.HIDE_CLOTH: {
                // the long tablecloth falls back down over the cat
                vgrad(p, y - 230, y, 0xF8FFFFFF, 0xF8E8E0EE);
                c.drawRect(l - 20, y - 230, r + 20, y, p);
                p.setShader(null);
                s.setStrokeWidth(3);
                s.setColor(0x16000000);
                for (float x = l; x < r + 20; x += 40) c.drawLine(x, y - 220, x + 4, y, s);
                break;
            }
        }
    }
}
