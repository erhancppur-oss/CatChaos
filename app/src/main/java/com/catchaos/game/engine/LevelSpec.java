package com.catchaos.game.engine;

/** Everything that makes one level different: room, owner temper, time, goals. Fully deterministic. */
public final class LevelSpec {
    public static final int WORLDS = 8, PER_WORLD = 10, COUNT = WORLDS * PER_WORLD;

    // owner personalities (one per world)
    public static final int OWNER_PHONE = 0, OWNER_CHEF = 1, OWNER_WORKER = 2, OWNER_SLEEPER = 3,
            OWNER_GRANDMA = 4, OWNER_SHOPKEEPER = 5, OWNER_GUEST = 6, OWNER_PARENT = 7;

    // bonus goals (third star)
    public static final int GOAL_TREASURE = 0, GOAL_COMBO = 1, GOAL_BREAK = 2, GOAL_STEALTH = 3, GOAL_SPEED = 4;

    public final int number, world, index;
    public final float difficulty;
    public final int ownerType;
    public final float duration;
    public final float distractMin, distractMax, warnTime, watchMin, watchMax, fakeChance, glanceChance, hearing;
    public final int doorbells;
    public final int layout;
    public final boolean mirror;
    public final int itemCount;
    public final float targetFrac;
    public final int goal, goalN;
    public final long seed;
    public final boolean boss;
    /** Chance that a check is a sneaky peek (mirror / phone camera / webcam) instead of turning around. */
    public final float peekChance;
    /** 0 compact mirror, 1 phone selfie camera, 2 webcam, 3 shiny reflection */
    public final int peekDevice;
    public final boolean dog, cctv;

    public LevelSpec(int number) {
        this.number = Math.max(1, Math.min(COUNT, number));
        world = (this.number - 1) / PER_WORLD;
        index = (this.number - 1) % PER_WORLD;
        boss = index == PER_WORLD - 1;
        float d = world / (float) (WORLDS - 1) * 0.72f + index / (float) (PER_WORLD - 1) * 0.28f;
        if (this.number <= 2) d = 0f;
        difficulty = Math.min(1f, d);
        ownerType = world;
        seed = this.number * 7919L + 104729L;

        boolean tutorial = this.number <= 3;
        duration = boss ? 58f : (52f - 10f * difficulty);
        distractMin = tutorial ? 6.0f : 5.0f - 2.6f * difficulty;
        distractMax = tutorial ? 9.5f : 8.0f - 3.6f * difficulty;
        warnTime = tutorial ? 1.45f : Math.max(0.5f, 1.3f - 0.75f * difficulty);
        watchMin = 1.6f + 1.2f * difficulty;
        watchMax = 2.6f + 1.6f * difficulty;
        fakeChance = tutorial ? 0f : 0.18f + 0.30f * difficulty;
        glanceChance = this.number <= 2 ? 0f : 0.20f + 0.30f * difficulty;
        hearing = tutorial ? 0f : 0.20f + 0.60f * difficulty;
        int[] devices = {1, 3, 2, -1, 0, 3, 1, 0};
        peekDevice = devices[world];
        peekChance = (this.number < 6 || peekDevice < 0) ? 0f : 0.22f + 0.25f * difficulty;
        boolean dogSpot = this.number > 5 && (index == 5 || index == 8 || (world == 4 && index == 2) || (world == 7 && index == 3) || (world == 3 && index == 6));

        cctv = this.number > 5 && (world == 5 ? index >= 1 : ((world == 2 || world == 6) && index >= 4) || (boss && world >= 2));
        dog = dogSpot && !cctv;
        doorbells = (index % 4 == 3) ? 1 : (boss ? 1 : 0);
        layout = (index / 2) % RoomTemplates.LAYOUTS;
        mirror = index % 2 == 1;
        itemCount = Math.min(16, 7 + index / 2 + world / 2 + (boss ? 2 : 0));
        targetFrac = tutorial ? 0.30f : 0.36f + 0.26f * difficulty;

        if (this.number == 1) { goal = GOAL_BREAK; goalN = 3; }
        else if (boss) { goal = GOAL_TREASURE; goalN = 1; }
        else {
            switch ((index + world) % 5) {
                case 0: goal = GOAL_COMBO; goalN = 2 + (difficulty > 0.5f ? 2 : 1); break;
                case 1: goal = GOAL_BREAK; goalN = 4 + index / 2; break;
                case 2: goal = GOAL_STEALTH; goalN = 50; break;
                case 3: goal = GOAL_SPEED; goalN = 15; break;
                default: goal = GOAL_TREASURE; goalN = 1; break;
            }
        }
    }

    /** Ability unlock levels. */
    public static final int ZOOMIES_LEVEL = 4, SWEEP_LEVEL = 9, CUTE_LEVEL = 14;
}
