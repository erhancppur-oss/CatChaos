package com.catchaos.game.engine;

import java.util.ArrayList;

/** Static layout of a room: furniture, the surfaces the cat can stand on, hiding spots and where the owners sit. */
public final class Room {
    public static final float W = 1000f, H = 1750f, FLOOR = 1480f;

    // furniture kinds (drawn by RoomPainter)
    public static final int TABLE = 0, SIDE_TABLE = 1, SHELF = 2, BOOKCASE = 3, COUNTER = 4, FRIDGE = 5,
            WALL_CABINET = 6, DESK = 7, DRESSER = 8, NIGHTSTAND = 9, MANTEL = 10, SIDEBOARD = 11,
            CHINA_CABINET = 12, PEDESTAL = 13, CAKE_TABLE = 14, TREE = 15, FILING = 16, PIANO = 17,
            COFFEE_TABLE = 18, LEDGE = 19, CHANDELIER = 20, DISPLAY = 21, VANITY = 22;

    public static final class Furniture {
        public final int kind;
        public float x, y, w, h; // y = top surface, h = height down from the top
        public final float[] shelves; // extra surface heights (bookcases, cabinets, tree tiers)

        Furniture(int kind, float x, float y, float w, float h, float... shelves) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.shelves = shelves;
        }
    }

    public static final class Surface {
        public float x1, x2;
        public final float y;
        public final boolean floor;
        public final int furniture;
        public float walk1, walk2; // where the cat may stand

        Surface(float x1, float x2, float y, boolean floor, int furniture) {
            this.x1 = x1;
            this.x2 = x2;
            this.y = y;
            this.floor = floor;
            this.furniture = furniture;
            walk1 = x1 + 18;
            walk2 = x2 - 18;
        }

        public float clampWalk(float x) { return Math.max(walk1, Math.min(walk2, x)); }
    }

    public static final int HIDE_BOX = 0, HIDE_BASKET = 1, HIDE_PLANT = 2, HIDE_CLOTH = 3, HIDE_GIFT = 4;

    public static final class Hide {
        public final int kind;
        public float x1, x2;
        public final int surface;

        Hide(int kind, float x1, float x2, int surface) {
            this.kind = kind;
            this.x1 = x1;
            this.x2 = x2;
            this.surface = surface;
        }

        public float cx() { return (x1 + x2) * 0.5f; }
    }

    /** Where an owner sits. lookDir is the direction the owner faces when looking at the room. */
    public static final class Spot {
        public float x1, x2;
        public int lookDir;

        Spot(float x1, float x2, int lookDir) {
            this.x1 = x1;
            this.x2 = x2;
            this.lookDir = lookDir;
        }

        public float cx() { return (x1 + x2) * 0.5f; }
    }

    public final int world;
    public final int layout;
    public boolean mirrored;
    public final ArrayList<Furniture> furniture = new ArrayList<>();
    public final ArrayList<Surface> surfaces = new ArrayList<>();
    public final ArrayList<Hide> hides = new ArrayList<>();
    public final ArrayList<Spot> spots = new ArrayList<>();
    /** where the window / pictures go on the wall (decoration only) */
    public float windowX = 120, windowY = 330, windowW = 300, windowH = 340;

    Room(int world, int layout) {
        this.world = world;
        this.layout = layout;
    }

    Furniture add(int kind, float x, float y, float w, float... shelves) {
        Furniture f = new Furniture(kind, x, y, w, FLOOR - y, shelves);
        furniture.add(f);
        return f;
    }

    /** Wall-mounted furniture with explicit height. */
    Furniture addWall(int kind, float x, float y, float w, float h) {
        Furniture f = new Furniture(kind, x, y, w, h);
        furniture.add(f);
        return f;
    }

    void hide(int kind, float x1, float x2) { hides.add(new Hide(kind, x1, x2, 0)); }

    void spot(float x1, float x2, int lookDir) { spots.add(new Spot(x1, x2, lookDir)); }

    void window(float x, float y, float w, float h) {
        windowX = x;
        windowY = y;
        windowW = w;
        windowH = h;
    }

    /** Builds the surface list from the furniture (floor is always surface 0). */
    void finish(boolean mirror) {
        if (mirror) {
            mirrored = true;
            for (Furniture f : furniture) f.x = W - f.x - f.w;
            for (Hide h : hides) { float a = W - h.x2, b = W - h.x1; h.x1 = a; h.x2 = b; }
            for (Spot s : spots) { float a = W - s.x2, b = W - s.x1; s.x1 = a; s.x2 = b; s.lookDir = -s.lookDir; }
            windowX = W - windowX - windowW;
        }
        surfaces.clear();
        Surface floor = new Surface(0, W, FLOOR, true, -1);
        // the cat may not walk into the owners' corner
        float lo = 0, hi = W;
        for (Spot s : spots) {
            if (s.cx() > W / 2) hi = Math.min(hi, s.x1 - 10);
            else lo = Math.max(lo, s.x2 + 10);
        }
        floor.walk1 = lo + 30;
        floor.walk2 = hi - 30;
        surfaces.add(floor);
        for (int i = 0; i < furniture.size(); i++) {
            Furniture f = furniture.get(i);
            if (f.kind == TREE) {
                // tiers get narrower towards the top
                float cx = f.x + f.w / 2;
                for (int k = 0; k < f.shelves.length; k++) {
                    float frac = 0.42f + 0.58f * k / Math.max(1, f.shelves.length - 1);
                    float half = f.w * 0.5f * frac;
                    surfaces.add(new Surface(cx - half, cx + half, f.shelves[k], false, i));
                }
                continue;
            }
            if (f.kind == CHANDELIER) {
                surfaces.add(new Surface(f.x, f.x + f.w, f.y, false, i));
                continue;
            }
            surfaces.add(new Surface(f.x, f.x + f.w, f.y, false, i));
            for (float s : f.shelves) if (s != f.y) surfaces.add(new Surface(f.x + 6, f.x + f.w - 6, s, false, i));
        }
    }

    public float floorWalkMin() { return surfaces.get(0).walk1; }

    public float floorWalkMax() { return surfaces.get(0).walk2; }
}
