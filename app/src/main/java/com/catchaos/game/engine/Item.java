package com.catchaos.game.engine;

/** One object in the room with simple 2D physics (slide, tip over, fall, bounce, break). */
public final class Item {
    public static final int RESTING = 0, SLIDING = 1, FALLING = 2, BROKEN = 3;

    public final ItemType type;
    public final boolean treasure;
    public final int variant; // small colour/shape variation
    public float x, y;        // centre x, bottom y
    public float vx, vy, angle, av;
    public int surface;       // index into room surfaces, -1 when airborne
    public int state = RESTING;
    public boolean lying;     // fell over and lies on its side
    public boolean scored;    // counted as "knocked down" already
    public float fallFromY;
    public float wobble;      // visual wobble after a nudge
    public float age;
    public boolean ringing;   // alarm clock
    public float ringT;

    public Item(ItemType type, boolean treasure, int variant, float x, float y, int surface) {
        this.type = type;
        this.treasure = treasure;
        this.variant = variant;
        this.x = x;
        this.y = y;
        this.surface = surface;
    }

    /** Half width on the surface (lying items are wider). */
    public float halfW() { return (lying ? type.h : type.w) * 0.5f; }

    public float height() { return lying ? type.w : type.h; }

    public int value() { return (treasure ? type.value * 3 + 300 : type.value) * 5; }

    public boolean alive() { return state != BROKEN; }

    public boolean contains(float px, float py, float pad) {
        float hw = halfW() + pad;
        return px >= x - hw && px <= x + hw && py <= y + pad && py >= y - height() - pad;
    }
}
