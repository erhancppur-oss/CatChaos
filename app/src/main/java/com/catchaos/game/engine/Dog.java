package com.catchaos.game.engine;

import java.util.Random;

/** The family dog naps on the floor. When it wakes up and sees the cat misbehaving, it barks and the owner turns around. */
public final class Dog {
    public static final int SLEEP = 0, STIR = 1, AWAKE = 2, BARK = 3;

    public final float x;
    public final int facing;
    public int state = SLEEP;
    public float t, dur, meter, anim;
    private final Random rnd;
    private final float difficulty;

    Dog(float x, int facing, float difficulty, Random rnd) {
        this.x = x;
        this.facing = facing;
        this.difficulty = difficulty;
        this.rnd = rnd;
        dur = 5f + rnd.nextFloat() * 3f;
    }

    private void go(int s, float d) {
        state = s;
        t = 0;
        dur = d;
    }

    public boolean awake() { return state == AWAKE; }

    /** @return true when it barks this frame */
    boolean update(float dt, Cat cat, GameWorld.Events ev) {
        anim += dt;
        t += dt;
        boolean nearFloor = cat.surface == 0 && cat.state != Cat.JUMP && Math.abs(cat.x - x) < 140;
        switch (state) {
            case SLEEP:
                meter = Math.max(0, meter - dt);
                // right after dozing off it sleeps deeply; later, walking right past it wakes it up
                if ((nearFloor && cat.acting() && t > 3f) || t >= dur) {
                    go(STIR, nearFloor ? 0.45f : 0.9f - 0.3f * difficulty);
                    ev.onDogWake(this);
                }
                break;
            case STIR:
                if (t >= dur) go(AWAKE, 1.8f + rnd.nextFloat() * 1.0f + 0.6f * difficulty);
                break;
            case AWAKE:
                if (cat.acting() && !cat.hidden) meter += dt * (nearFloor ? 2.6f : 1.5f) * cat.breed.stealth * (0.9f + 0.5f * difficulty);
                else meter = Math.max(0, meter - dt * 0.6f);
                if (meter >= 1f) {
                    meter = 0;
                    go(BARK, 1.3f);
                    return true;
                }
                if (t >= dur) go(SLEEP, 7f + rnd.nextFloat() * 3.5f - 2f * difficulty);
                break;
            case BARK:
                if (t >= dur) go(SLEEP, 6f + rnd.nextFloat() * 3f);
                break;
        }
        return false;
    }
}
