package com.catchaos.game.engine;

/** What an item is made of: decides whether it breaks, how loud it is and which effect it makes. */
public enum Mat {
    //          breaks  noise
    GLASS(true, 1.00f),
    CERAMIC(true, 0.90f),
    PORCELAIN(true, 0.95f),
    METAL(false, 1.00f),
    PLASTIC(false, 0.30f),
    PAPER(false, 0.20f),
    PLANT(true, 0.70f),
    LIQUID(true, 0.30f),
    FOOD(true, 0.35f),
    EGG(true, 0.20f),
    ELECTRONIC(true, 0.80f),
    WOOD(true, 0.60f),
    SOFT(false, 0.10f),
    FLOUR(true, 0.30f),
    COINS(true, 0.90f),
    ALARM(false, 1.00f);

    public final boolean breaks;
    public final float noise;

    Mat(boolean breaks, float noise) {
        this.breaks = breaks;
        this.noise = noise;
    }
}
