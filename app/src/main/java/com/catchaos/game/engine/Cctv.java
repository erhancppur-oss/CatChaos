package com.catchaos.game.engine;

/** A security camera on the wall that slowly sweeps the room. Moving inside its cone raises suspicion. */
public final class Cctv {
    public final float x, y;
    private final float a0, a1;
    public final float fov = 0.26f;
    public final float range = 1700f;
    private final float period;
    public float angle;
    public float time;
    public boolean sees;

    Cctv(float x, float y, float tx0, float ty0, float tx1, float ty1, float period) {
        this.x = x;
        this.y = y;
        a0 = (float) Math.atan2(ty0 - y, tx0 - x);
        a1 = (float) Math.atan2(ty1 - y, tx1 - x);
        this.period = period;
        angle = a0;
    }

    void update(float dt) {
        time += dt;
        float k = 0.5f - 0.5f * (float) Math.cos(time / period * Math.PI * 2);
        angle = a0 + (a1 - a0) * k;
    }

    /** Is the point inside the camera cone? */
    public boolean covers(float px, float py) {
        float dx = px - x, dy = py - y;
        if (dx * dx + dy * dy > range * range) return false;
        float a = (float) Math.atan2(dy, dx);
        float d = a - angle;
        while (d > Math.PI) d -= (float) (Math.PI * 2);
        while (d < -Math.PI) d += (float) (Math.PI * 2);
        return Math.abs(d) < fov / 2;
    }
}
