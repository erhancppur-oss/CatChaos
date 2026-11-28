package com.catchaos.game.engine;

import static com.catchaos.game.engine.Room.*;

/** Hand-made room layouts, two per world (each can also be mirrored). Owners sit on the right before mirroring. */
public final class RoomTemplates {
    public static final int LAYOUTS = 2;

    public static Room build(int world, int layout, boolean mirror) {
        Room r = new Room(world, layout);
        switch (world) {
            case 0: living(r, layout); break;
            case 1: kitchen(r, layout); break;
            case 2: office(r, layout); break;
            case 3: bedroom(r, layout); break;
            case 4: parlour(r, layout); break;
            case 5: antiques(r, layout); break;
            case 6: wedding(r, layout); break;
            default: christmas(r, layout); break;
        }
        // the wedding hall is symmetric with guests on both sides - mirroring changes nothing useful
        r.finish(mirror && world != 6);
        return r;
    }

    private static void living(Room r, int l) {
        r.spot(690, 1000, -1);
        if (l == 0) {
            r.add(SIDE_TABLE, 40, 1250, 200);
            r.add(BOOKCASE, 270, 860, 200, 860, 1060, 1270);
            r.add(COFFEE_TABLE, 500, 1340, 170);
            r.addWall(SHELF, 50, 900, 250, 24);
            r.addWall(SHELF, 500, 700, 260, 24);
            r.hide(HIDE_BOX, 70, 190);
            r.window(560, 300, 300, 330);
        } else {
            r.add(SIDEBOARD, 30, 1200, 300);
            r.addWall(SHELF, 60, 860, 220, 24);
            r.addWall(SHELF, 330, 620, 220, 24);
            r.add(TABLE, 380, 1220, 260);
            r.addWall(SHELF, 600, 900, 200, 24);
            r.hide(HIDE_BASKET, 270, 370);
            r.window(620, 360, 260, 300);
        }
    }

    private static void kitchen(Room r, int l) {
        r.spot(700, 1000, -1);
        if (l == 0) {
            r.add(COUNTER, 20, 1150, 420);
            r.addWall(WALL_CABINET, 40, 640, 300, 220);
            r.addWall(SHELF, 120, 900, 200, 22);
            r.add(FRIDGE, 460, 700, 200);
            r.addWall(SHELF, 560, 480, 200, 22);
            r.hide(HIDE_BOX, 300, 420);
            r.window(700, 330, 240, 280);
        } else {
            r.add(COUNTER, 20, 1150, 300);
            r.add(TABLE, 360, 1230, 300);
            r.addWall(SHELF, 40, 820, 260, 22);
            r.addWall(SHELF, 330, 600, 220, 22);
            r.addWall(WALL_CABINET, 560, 820, 200, 200);
            r.hide(HIDE_BOX, 420, 530);
            r.window(360, 820, 170, 230);
        }
    }

    private static void office(Room r, int l) {
        r.spot(700, 1000, -1);
        if (l == 0) {
            r.add(DESK, 30, 1180, 330);
            r.add(BOOKCASE, 400, 820, 220, 820, 1020, 1230);
            r.addWall(SHELF, 40, 820, 260, 22);
            r.addWall(SHELF, 450, 560, 280, 22);
            r.hide(HIDE_BOX, 120, 230);
            r.window(60, 360, 260, 300);
        } else {
            r.add(FILING, 30, 1080, 150);
            r.add(DESK, 200, 1180, 330);
            r.addWall(SHELF, 40, 760, 300, 22);
            r.addWall(SHELF, 380, 900, 300, 22);
            r.addWall(SHELF, 540, 600, 200, 22);
            r.hide(HIDE_PLANT, 560, 660);
            r.window(120, 330, 260, 300);
        }
    }

    private static void bedroom(Room r, int l) {
        r.spot(660, 1000, -1);
        if (l == 0) {
            r.add(DRESSER, 30, 1130, 280);
            r.add(NIGHTSTAND, 520, 1260, 120);
            r.addWall(SHELF, 60, 780, 220, 22);
            r.addWall(SHELF, 330, 900, 240, 22);
            r.addWall(SHELF, 600, 640, 220, 22);
            r.hide(HIDE_BASKET, 340, 450);
            r.window(320, 380, 240, 330);
        } else {
            r.add(VANITY, 40, 1180, 240);
            r.add(BOOKCASE, 320, 840, 180, 840, 1040, 1250);
            r.addWall(SHELF, 60, 840, 220, 22);
            r.addWall(SHELF, 520, 700, 220, 22);
            r.add(NIGHTSTAND, 540, 1260, 110);
            r.hide(HIDE_BOX, 190, 300);
            r.window(560, 330, 260, 280);
        }
    }

    private static void parlour(Room r, int l) {
        r.spot(700, 1000, -1);
        if (l == 0) {
            r.add(CHINA_CABINET, 30, 760, 260, 760, 960, 1160);
            r.add(SIDE_TABLE, 320, 1260, 160);
            r.add(MANTEL, 430, 1080, 260);
            r.addWall(SHELF, 420, 760, 280, 22);
            r.hide(HIDE_BASKET, 330, 440);
            r.window(330, 340, 300, 300);
        } else {
            r.add(PIANO, 30, 1150, 330);
            r.addWall(SHELF, 60, 820, 250, 22);
            r.add(SIDEBOARD, 400, 1190, 280);
            r.addWall(SHELF, 380, 880, 300, 22);
            r.addWall(SHELF, 520, 600, 200, 22);
            r.hide(HIDE_BASKET, 290, 390);
            r.window(80, 340, 240, 340);
        }
    }

    private static void antiques(Room r, int l) {
        r.spot(700, 1000, -1);
        if (l == 0) {
            r.add(PEDESTAL, 40, 1240, 120);
            r.add(DISPLAY, 190, 800, 260, 800, 1000, 1200);
            r.add(PEDESTAL, 480, 1200, 110);
            r.addWall(SHELF, 40, 900, 200, 22);
            r.addWall(SHELF, 300, 600, 300, 22);
            r.addWall(SHELF, 560, 860, 180, 22);
            r.hide(HIDE_BOX, 590, 690);
            r.window(620, 330, 240, 260);
        } else {
            r.add(TABLE, 40, 1220, 240);
            r.add(PEDESTAL, 320, 1180, 100);
            r.add(DISPLAY, 450, 760, 230, 760, 960, 1160);
            r.addWall(SHELF, 50, 860, 260, 22);
            r.addWall(SHELF, 260, 620, 220, 22);
            r.hide(HIDE_BOX, 150, 250);
            r.window(60, 340, 200, 300);
        }
    }

    private static void wedding(Room r, int l) {
        r.spot(0, 230, 1);
        r.spot(770, 1000, -1);
        if (l == 0) {
            r.add(TABLE, 250, 1240, 220);
            r.add(CAKE_TABLE, 500, 1180, 250);
            r.addWall(LEDGE, 260, 880, 220, 26);
            r.addWall(LEDGE, 520, 820, 220, 26);
            r.addWall(CHANDELIER, 380, 560, 240, 60);
            r.hide(HIDE_CLOTH, 270, 450);
            r.window(380, 250, 240, 200);
        } else {
            r.add(CAKE_TABLE, 250, 1220, 500);
            r.addWall(LEDGE, 260, 860, 200, 26);
            r.addWall(LEDGE, 540, 860, 200, 26);
            r.addWall(CHANDELIER, 390, 560, 220, 60);
            r.hide(HIDE_CLOTH, 300, 700);
            r.window(380, 250, 240, 200);
        }
    }

    private static void christmas(Room r, int l) {
        r.spot(700, 1000, -1);
        if (l == 0) {
            r.add(TREE, 380, 900, 280, 900, 1080, 1260).h = FLOOR - 820;
            r.add(MANTEL, 30, 1080, 300);
            r.addWall(SHELF, 40, 760, 260, 22);
            r.addWall(SHELF, 560, 650, 200, 22);
            r.hide(HIDE_GIFT, 250, 360);
            r.window(60, 330, 240, 300);
        } else {
            r.add(SIDEBOARD, 30, 1180, 280);
            r.add(TREE, 330, 880, 260, 880, 1070, 1260).h = FLOOR - 800;
            r.addWall(SHELF, 50, 840, 240, 22);
            r.addWall(SHELF, 560, 760, 180, 22);
            r.hide(HIDE_GIFT, 600, 690);
            r.window(560, 320, 240, 300);
        }
    }

    private RoomTemplates() {}
}
