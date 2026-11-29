package com.catchaos.game.engine;

/** Cosmetic hats for the cat. Order = save-game index, only append. */
public enum Hat {
    NONE(0), BOW(150), PARTY(300), CROWN(900), PIRATE(600), NINJA(700), SANTA(500), CHEF(400), SHADES(450), WIZARD(1000),
    BEANIE(250), FLOWERS(350), HEADPHONES(650), COWBOY(700), TOP_HAT(800), HALO(1200), DEVIL(1200), UNICORN(1500);

    public final int price;

    Hat(int price) { this.price = price; }

    public static Hat of(int i) {
        Hat[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
