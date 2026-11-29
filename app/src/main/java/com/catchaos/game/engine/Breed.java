package com.catchaos.game.engine;

/** Playable cats. Colours are used by CatPainter; stats tweak gameplay a little. Order = save-game index, only append. */
public enum Breed {
    //               price  base        dark        belly       eye         look extra accent      speed stealth power fish  cute  size
    GINGER(0, 0xFFF0943A, 0xFFC4601B, 0xFFFFE0B2, 0xFF7CB342, 1, 0, 0, 1.00f, 1.00f, 1.0f, 1.0f, 1.0f, 1.00f),
    TUXEDO(250, 0xFF2B2B30, 0xFF141416, 0xFFFAFAFA, 0xFFFFD54F, 2, 0, 0, 1.05f, 0.95f, 1.0f, 1.0f, 1.1f, 1.00f),
    SIAMESE(500, 0xFFF3E5D0, 0xFF5D4037, 0xFFFFF8EE, 0xFF4FC3F7, 3, 0, 0, 1.20f, 1.00f, 0.9f, 1.0f, 1.0f, 0.95f),
    CALICO(800, 0xFFFFFFFF, 0xFF3E2723, 0xFFFFFFFF, 0xFF8BC34A, 4, 0, 0xFFE8913A, 1.00f, 1.00f, 1.0f, 1.3f, 1.0f, 1.00f),
    NINJA(1200, 0xFF1C1C22, 0xFF0A0A0C, 0xFF2A2A32, 0xFFFFEB3B, 0, 0, 0, 1.15f, 0.65f, 1.0f, 1.0f, 0.9f, 0.95f),
    CHONK(1600, 0xFF9E9E9E, 0xFF616161, 0xFFE0E0E0, 0xFFFF9800, 1, 0, 0, 0.85f, 1.10f, 1.6f, 1.0f, 1.2f, 1.25f),
    SPHYNX(2200, 0xFFF4C2B8, 0xFFD99A8E, 0xFFFBD9D1, 0xFF66BB6A, 5, 0, 0, 1.30f, 0.90f, 1.0f, 1.1f, 0.8f, 0.95f),
    PERSIAN(3000, 0xFFFAF6F0, 0xFFE0D6C8, 0xFFFFFFFF, 0xFF29B6F6, 6, 0, 0, 0.95f, 1.00f, 1.1f, 1.1f, 1.6f, 1.10f),
    COW(600, 0xFFFFFFFF, 0xFF1E1E22, 0xFFFFFFFF, 0xFF9CCC65, 4, 0, 0xFF1E1E22, 1.05f, 1.00f, 1.0f, 1.15f, 1.0f, 1.00f),
    LILAC(900, 0xFFC7B4D6, 0xFF9C86AF, 0xFFE9DDF2, 0xFFFFCA28, 1, 0, 0, 1.10f, 1.00f, 1.0f, 1.05f, 1.15f, 0.95f),
    RUSSIAN_BLUE(1000, 0xFF8796A8, 0xFF5C6A7A, 0xFF9CAABB, 0xFF66BB6A, 0, 0, 0, 1.05f, 0.80f, 1.0f, 1.0f, 1.0f, 1.00f),
    BENGAL(1400, 0xFFE3A452, 0xFF5B3415, 0xFFF8E1B5, 0xFF8BC34A, 7, 0, 0, 1.25f, 0.95f, 1.0f, 1.0f, 1.0f, 1.00f),
    SCOTTISH_FOLD(1700, 0xFFB8BEC6, 0xFF7C8591, 0xFFECEFF1, 0xFFFFB300, 0, 2, 0, 1.00f, 0.90f, 1.0f, 1.2f, 1.4f, 1.00f),
    MAINE_COON(1900, 0xFFB07A4A, 0xFF5A3A22, 0xFFF3E3CF, 0xFFC0CA33, 1, 1, 0, 0.95f, 1.00f, 1.4f, 1.0f, 1.2f, 1.30f),
    RAGDOLL(2600, 0xFFF6EEE2, 0xFF7A6152, 0xFFFFFFFF, 0xFF42A5F5, 3, 1, 0, 0.95f, 1.00f, 1.1f, 1.1f, 1.5f, 1.10f),
    GALAXY(5000, 0xFF2A1F5C, 0xFF140E33, 0xFF4A3A8C, 0xFFFFEB3B, 8, 0, 0xFFE040FB, 1.25f, 0.70f, 1.3f, 1.3f, 1.3f, 1.00f);

    /** look: 0 solid, 1 tabby stripes, 2 tuxedo, 3 colour points, 4 patches, 5 hairless, 6 fluffy, 7 spots, 8 galaxy */
    public final int price, base, dark, belly, eye, pattern, accent;
    public final float speed, stealth, power, fish, cute, size;
    public final boolean tabby, tux, points, patches, hairless, fluffy, fold, spots, galaxy;

    Breed(int price, int base, int dark, int belly, int eye, int look, int extra, int accent,
          float speed, float stealth, float power, float fish, float cute, float size) {
        this.price = price;
        this.base = base;
        this.dark = dark;
        this.belly = belly;
        this.eye = eye;
        this.pattern = look;
        this.accent = accent;
        this.speed = speed;
        this.stealth = stealth;
        this.power = power;
        this.fish = fish;
        this.cute = cute;
        this.size = size;
        tabby = look == 1;
        tux = look == 2;
        points = look == 3;
        patches = look == 4;
        hairless = look == 5;
        fluffy = look == 6 || (extra & 1) != 0;
        fold = (extra & 2) != 0;
        spots = look == 7;
        galaxy = look == 8;
    }

    public static Breed of(int i) {
        Breed[] v = values();
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }
}
