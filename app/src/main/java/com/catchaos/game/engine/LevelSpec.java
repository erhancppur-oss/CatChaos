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

        duration = boss ? 60f : (55f - 10f * difficulty);
        distractMin = 6.0f - 3.2f * difficulty;
        distractMax = 9.5f - 4.5f * difficulty;
        warnTime = 1.45f - 0.75f * difficulty;
        watchMin = 1.4f + 1.0f * difficulty;
        watchMax = 2.3f + 1.4f * difficulty;
        fakeChance = this.number <= 3 ? 0f : 0.12f + 0.28f * difficulty;
        glanceChance = this.number <= 2 ? 0f : 0.15f + 0.25f * difficulty;
        hearing = this.number <= 3 ? 0f : 0.10f + 0.50f * difficulty;
        doorbells = (index % 4 == 3) ? 1 : (boss ? 1 : 0);
        layout = (index / 2) % RoomTemplates.LAYOUTS;
        mirror = index % 2 == 1;
        itemCount = Math.min(16, 7 + index / 2 + world / 2 + (boss ? 2 : 0));
        targetFrac = 0.30f + 0.22f * difficulty;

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
