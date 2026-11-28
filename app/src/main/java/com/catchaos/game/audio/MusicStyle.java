package com.catchaos.game.audio;

/** Musical moods. Sneaky, jazzy tunes for tip-toeing cats; lighter ones for the menus. */
public enum MusicStyle {
    //        bpm  root  scale             progression         lead              bass                kick                 snare                hat                  dens  arp   pad   horror
    MENU(112, 62, Sequencer.MAJOR, new int[]{0, 5, 3, 4}, Sequencer.TRI, 0.20f, 0.28f, "x...o...x...o.x.", "x.......x.......", "....x.......x...", "..x...x...x...x.", 0.52f, 0.05f, 0.00f, false),
    SNEAKY(104, 57, Sequencer.MINOR, new int[]{0, 0, 5, 4}, Sequencer.SQUARE, 0.08f, 0.16f, "x.x.x.x.o.o.x.x.", "x.......x.......", "....x.......x...", "x.x.x.x.x.x.x.x.", 0.42f, 0.00f, 0.03f, false),
    KITCHEN(118, 60, Sequencer.MIXO, new int[]{0, 6, 3, 0}, Sequencer.TRI, 0.18f, 0.22f, "x...x.o.x...x.o.", "x.....x...x.....", "....x.......x...", "x.xxx.xxx.xxx.xx", 0.55f, 0.04f, 0.00f, false),
    LULLABY(84, 64, Sequencer.MAJOR, new int[]{0, 3, 4, 0}, Sequencer.SINE, 0.16f, 0.60f, "x.......o.......", "x...............", "................", "........x.......", 0.30f, 0.07f, 0.05f, false),
    PARTY(128, 65, Sequencer.MAJOR, new int[]{0, 4, 5, 3}, Sequencer.SQUARE, 0.09f, 0.20f, "x.x.o.x.x.x.o.xo", "x...x...x...x...", "....x.......x...", "x.x.x.x.x.x.x.x.", 0.62f, 0.05f, 0.00f, false),
    XMAS(116, 67, Sequencer.MAJOR, new int[]{0, 3, 4, 0}, Sequencer.TRI, 0.20f, 0.30f, "x...o...x...o...", "x.......x.......", "....x.......x...", "x.x.x.x.x.x.x.x.", 0.55f, 0.07f, 0.02f, false),
    MYSTERY(96, 55, Sequencer.PHRYG, new int[]{0, 1, 0, 6}, Sequencer.SINE, 0.13f, 0.50f, "x.......x...o...", "x.........x.....", "............x...", "....x.......x...", 0.32f, 0.06f, 0.05f, false);

    public final int bpm, root;
    public final int[] scale, prog;
    public final int leadWave;
    public final float leadVol, leadDecay;
    public final String bass, kick, snare, hat;
    public final float density, arpVol, padVol;
    public final boolean horror;

    MusicStyle(int bpm, int root, int[] scale, int[] prog, int leadWave, float leadVol, float leadDecay,
               String bass, String kick, String snare, String hat, float density, float arpVol, float padVol, boolean horror) {
        this.bpm = bpm;
        this.root = root;
        this.scale = scale;
        this.prog = prog;
        this.leadWave = leadWave;
        this.leadVol = leadVol;
        this.leadDecay = leadDecay;
        this.bass = bass;
        this.kick = kick;
        this.snare = snare;
        this.hat = hat;
        this.density = density;
        this.arpVol = arpVol;
        this.padVol = padVol;
        this.horror = horror;
    }

    public static MusicStyle forWorld(int world) {
        switch (world) {
            case 1: return KITCHEN;
            case 3: return LULLABY;
            case 4: return SNEAKY;
            case 5: return MYSTERY;
            case 6: return PARTY;
            case 7: return XMAS;
            default: return SNEAKY;
        }
    }
}
