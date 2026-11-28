package com.catchaos.game.engine;

/** Playable cats. Colours are used by CatPainter; stats tweak gameplay a little. */
public enum Breed {
    //          price  base        dark        belly       eye         pattern  speed stealth power fish  cute  size
    GINGER(0, 0xFFF0943A, 0xFFC4601B, 0xFFFFE0B2, 0xFF7CB342, 1, 1.00f, 1.00f, 1.0f, 1.0f, 1.0f, 1.00f),
    TUXEDO(250, 0xFF2B2B30, 0xFF141416, 0xFFFAFAFA, 0xFFFFD54F, 2, 1.05f, 0.95f, 1.0f, 1.0f, 1.1f, 1.00f),
    SIAMESE(500, 0xFFF3E5D0, 0xFF5D4037, 0xFFFFF8EE, 0xFF4FC3F7, 3, 1.20f, 1.00f, 0.9f, 1.0f, 1.0f, 0.95f),
    CALICO(800, 0xFFFFFFFF, 0xFF3E2723, 0xFFFFFFFF, 0xFF8BC34A, 4, 1.00f, 1.00f, 1.0f, 1.3f, 1.0f, 1.00f),
    NINJA(1200, 0xFF1C1C22, 0xFF0A0A0C, 0xFF2A2A32, 0xFFFFEB3B, 0, 1.15f, 0.65f, 1.0f, 1.0f, 0.9f, 0.95f),
    CHONK(1600, 0xFF9E9E9E, 0xFF616161, 0xFFE0E0E0, 0xFFFF9800, 1, 0.85f, 1.10f, 1.6f, 1.0f, 1.2f, 1.25f),
    SPHYNX(2200, 0xFFF4C2B8, 0xFFD99A8E, 0xFFFBD9D1, 0xFF66BB6A, 5, 1.30f, 0.90f, 1.0f, 1.1f, 0.8f, 0.95f),
    PERSIAN(3000, 0xFFFAF6F0, 0xFFE0D6C8, 0xFFFFFFFF, 0xFF29B6F6, 6, 0.95f, 1.00f, 1.1f, 1.1f, 1.6f, 1.10f);

    /** pattern: 0 solid, 1 tabby stripes, 2 tuxedo, 3 points, 4 calico patches, 5 hairless wrinkles, 6 fluffy */
    public final int price, base, dark, belly, eye, pattern;
    public final float speed, stealth, power, fish, cute, size;

    Breed(int price, int base, int dark, int belly, int eye, int pattern, float speed, float stealth, float power, float fish, float cute, float size) {
        this.price = price;
        this.base = base;
        this.dark = dark;
        this.belly = belly;
        this.eye = eye;
        this.pattern = pattern;
        this.speed = speed;
        this.stealth = stealth;
        this.power = power;
        this.fish = fish;
        this.cute = cute;
        this.size = size;
    }

    public static Breed of(int i) {
        Breed[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
