package com.catchaos.game.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;

/** The player's cat: walks along surfaces, jumps between them, swats things off. */
public final class Cat {
    public static final float MAX_UP = 440f, MAX_GAP = 390f;

    public static final int IDLE = 0, WALK = 1, JUMP = 2, SWAT = 3, SWEEP = 4, MEOW = 5, CAUGHT = 6, HAPPY = 7, CROUCH = 8;

    public static final class Step {
        public final boolean jump;
        public final float x, y;
        public final int surface;

        Step(boolean jump, float x, float y, int surface) {
            this.jump = jump;
            this.x = x;
            this.y = y;
            this.surface = surface;
        }
    }

    public final Breed breed;
    public float x, y;
    public int surface;
    public int facing = 1;
    public int state = IDLE;
    public float stateT;
    public final ArrayDeque<Step> path = new ArrayDeque<>();
    // jump
    public float jx0, jy0, jx1, jy1, jDur, jApex;
    public int jSurface;
    // pending swat
    public Item target;
    public int targetDir;
    public boolean swatDone;
    // visuals
    public float walkCycle, idleT, blinkT = 2f, tailPhase;
    public int idleAnim; // 0 sit, 1 lick paw, 2 tail swish, 3 loaf, 4 look at camera
    public float zoomT;
    public boolean hidden;
    public int hideIndex = -1;
    public float landSquash;

    public Cat(Breed breed, float x, float y) {
        this.breed = breed;
        this.x = x;
        this.y = y;
        this.surface = 0;
    }

    public float size() { return breed.size; }

    public float speed() { return 470f * breed.speed * (zoomT > 0 ? 1.8f : 1f); }

    /** Moving, jumping or swatting: what the owner must not see. */
    public boolean acting() {
        return state == WALK || state == JUMP || state == SWAT || state == SWEEP || state == CROUCH;
    }

    public boolean busy() { return state == JUMP || state == SWAT || state == SWEEP; }

    /** Stop right now and look innocent (cannot stop mid-air). */
    public void freeze() {
        path.clear();
        target = null;
        if (state == WALK || state == CROUCH) setState(IDLE);
    }

    void setState(int s) {
        if (state != s) {
            state = s;
            stateT = 0;
            if (s == IDLE) {
                idleT = 0;
            }
        }
    }

    // ---------------- path planning ----------------

    static boolean canJump(Room.Surface a, Room.Surface b) {
        float gap = Math.max(0, Math.max(a.walk1, b.walk1) - Math.min(a.walk2, b.walk2));
        if (gap > MAX_GAP) return false;
        float up = a.y - b.y;
        return up <= MAX_UP;
    }

    /** Builds a path of walk/jump steps from the cat's surface to (toSurface, toX). Returns false if unreachable. */
    public boolean planTo(Room room, int toSurface, float toX) {
        ArrayList<Room.Surface> ss = room.surfaces;
        int n = ss.size();
        int from = surface;
        if (state == JUMP) from = jSurface;
        int[] prev = new int[n];
        java.util.Arrays.fill(prev, -2);
        ArrayDeque<Integer> q = new ArrayDeque<>();
        prev[from] = -1;
        q.add(from);
        while (!q.isEmpty()) {
            int a = q.poll();
            if (a == toSurface) break;
            for (int b = 0; b < n; b++) {
                if (prev[b] != -2 || b == a) continue;
                if (canJump(ss.get(a), ss.get(b))) {
                    prev[b] = a;
                    q.add(b);
                }
            }
        }
        if (prev[toSurface] == -2) return false;
        ArrayList<Integer> chain = new ArrayList<>();
        for (int c = toSurface; c != -1; c = prev[c]) chain.add(0, c);
        ArrayDeque<Step> out = new ArrayDeque<>();
        float cx = state == JUMP ? jx1 : x;
        for (int i = 1; i < chain.size(); i++) {
            Room.Surface a = ss.get(chain.get(i - 1));
            Room.Surface b = ss.get(chain.get(i));
            float aim = i == chain.size() - 1 ? toX : (b.walk1 + b.walk2) / 2f;
            // take off from the point of a that is closest to where we want to land on b
            float landGuess = b.clampWalk(Math.max(b.walk1, Math.min(b.walk2, cx)));
            if (Math.abs(landGuess - aim) > 1 && b.walk2 - b.walk1 > 60) landGuess = b.clampWalk(landGuess + Math.signum(aim - landGuess) * 40);
            float take = a.clampWalk(landGuess);
            // jumping straight up through a surface above looks odd: step out to the side first
            if (a.y - b.y > 40 && take > b.x1 - 10 && take < b.x2 + 10) {
                float left = a.clampWalk(b.x1 - 50), right = a.clampWalk(b.x2 + 50);
                boolean leftOk = left < b.x1 - 20, rightOk = right > b.x2 + 20;
                if (leftOk || rightOk) {
                    if (leftOk && (!rightOk || Math.abs(left - cx) < Math.abs(right - cx))) {
                        take = left;
                        landGuess = b.clampWalk(b.x1 + 40);
                    } else {
                        take = right;
                        landGuess = b.clampWalk(b.x2 - 40);
                    }
                }
            }
            if (Math.abs(take - cx) > 2) out.add(new Step(false, take, a.y, chain.get(i - 1)));
            out.add(new Step(true, landGuess, b.y, chain.get(i)));
            cx = landGuess;
        }
        Room.Surface last = ss.get(toSurface);
        float fx = last.clampWalk(toX);
        if (Math.abs(fx - cx) > 2 || out.isEmpty()) out.add(new Step(false, fx, last.y, toSurface));
        path.clear();
        path.addAll(out);
        return true;
    }
}
