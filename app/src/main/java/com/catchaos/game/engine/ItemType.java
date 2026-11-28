package com.catchaos.game.engine;

/** Every knock-able thing in the game. Sizes are in world units (the room is 1000 wide). */
public enum ItemType {
    //            w    h    value  material         mass  color
    MUG(42, 44, 15, Mat.CERAMIC, 1.0f, 0xFFE53935),
    GLASS(30, 56, 20, Mat.GLASS, 0.8f, 0xFFB3E5FC),
    WINE_GLASS(30, 70, 45, Mat.GLASS, 0.7f, 0xFF8E1B3A),
    PLATES(66, 34, 60, Mat.CERAMIC, 1.6f, 0xFFFAFAFA),
    VASE(48, 92, 120, Mat.CERAMIC, 1.3f, 0xFF1E88E5),
    PLANT_POT(56, 78, 40, Mat.PLANT, 1.6f, 0xFFD84315),
    BOOK(30, 64, 10, Mat.PAPER, 0.9f, 0xFF6A1B9A),
    LAMP(52, 112, 90, Mat.GLASS, 1.4f, 0xFFFFF59D),
    FRAME(50, 62, 35, Mat.GLASS, 0.8f, 0xFF8D6E63),
    CLOCK(56, 58, 80, Mat.GLASS, 1.2f, 0xFF5D4037),
    REMOTE(46, 14, 20, Mat.PLASTIC, 0.5f, 0xFF263238),
    CANDLE(26, 62, 15, Mat.WOOD, 0.6f, 0xFFFFF8E1),
    TROPHY(46, 74, 150, Mat.METAL, 1.5f, 0xFFFFC107),
    SNOW_GLOBE(46, 52, 70, Mat.GLASS, 1.1f, 0xFFB2EBF2),
    PIGGY(58, 46, 50, Mat.COINS, 1.3f, 0xFFF48FB1),
    EGGS(52, 30, 12, Mat.EGG, 0.8f, 0xFFFFF3E0),
    MILK(36, 74, 10, Mat.LIQUID, 1.0f, 0xFFFFFFFF),
    JAR(40, 54, 25, Mat.GLASS, 1.0f, 0xFFC62828),
    TEAPOT(70, 56, 140, Mat.PORCELAIN, 1.4f, 0xFFFFFFFF),
    BOTTLE(30, 84, 50, Mat.GLASS, 1.0f, 0xFF2E7D32),
    PIE(76, 30, 45, Mat.FOOD, 1.2f, 0xFFE0A050),
    FLOUR(50, 66, 15, Mat.FLOUR, 1.3f, 0xFFEFEBE9),
    POT(70, 46, 30, Mat.METAL, 1.8f, 0xFF90A4AE),
    COFFEE(32, 46, 8, Mat.LIQUID, 0.6f, 0xFFFFFFFF),
    PENCILS(36, 64, 15, Mat.CERAMIC, 0.8f, 0xFF00897B),
    STAPLER(56, 22, 25, Mat.METAL, 1.0f, 0xFF424242),
    LAPTOP(96, 62, 900, Mat.ELECTRONIC, 2.2f, 0xFFB0BEC5),
    PHONE(28, 52, 300, Mat.ELECTRONIC, 0.6f, 0xFF212121),
    GLOBE(56, 74, 110, Mat.PLASTIC, 1.3f, 0xFF29B6F6),
    PERFUME(32, 50, 160, Mat.GLASS, 0.7f, 0xFFF8BBD0),
    ALARM(46, 50, 40, Mat.ALARM, 0.9f, 0xFFE53935),
    JEWELRY(60, 40, 220, Mat.WOOD, 1.2f, 0xFF6D4C41),
    TEACUP(40, 32, 90, Mat.PORCELAIN, 0.6f, 0xFFFFFFFF),
    ANTIQUE_VASE(58, 112, 1500, Mat.PORCELAIN, 1.6f, 0xFFFFFFFF),
    STATUE(48, 104, 800, Mat.CERAMIC, 2.0f, 0xFFECEFF1),
    CHAMPAGNE(26, 68, 60, Mat.GLASS, 0.6f, 0xFFFFE082),
    CAKE(130, 168, 2000, Mat.FOOD, 3.0f, 0xFFFFFFFF),
    GIFT(60, 52, 40, Mat.SOFT, 1.0f, 0xFFD32F2F),
    ORNAMENT(30, 34, 30, Mat.GLASS, 0.5f, 0xFFD32F2F),
    COOKIES(70, 30, 35, Mat.CERAMIC, 0.9f, 0xFFFFFFFF),
    STAR(60, 60, 400, Mat.GLASS, 0.7f, 0xFFFFD54F),
    GOLD_VASE(54, 100, 600, Mat.CERAMIC, 1.5f, 0xFFFFC107);

    public final float w, h, mass;
    public final int value, color;
    public final Mat mat;

    ItemType(float w, float h, int value, Mat mat, float mass, int color) {
        this.w = w;
        this.h = h;
        this.value = value;
        this.mat = mat;
        this.mass = mass;
        this.color = color;
    }
}
