package com.catchaos.game.engine;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;

/** Every level must be playable: all surfaces reachable, enough items, a fair target. */
public class LevelTest {
    static final class Quiet implements GameWorld.Events {
        int breaks;
        public void onBreak(Item it, Room.Surface on, float impact) { breaks++; }
        public void onLand(Item it, Room.Surface on, float impact) {}
        public void onBounce(Item it, float impact) {}
        public void onScore(float x, float y, int amount, int combo) {}
        public void onSwat(Cat c) {}
        public void onJump(Cat c) {}
        public void onCatLand(Cat c) {}
        public void onSay(Owner o, int group) {}
        public void onAlert(Owner o) {}
        public void onDoorbell() {}
        public void onFootsteps() {}
        public void onCaught() {}
        public void onBonk(Owner o, Item it) {}
        public void onMeow(boolean cute) {}
        public void onSweep(Cat c) {}
        public void onAlarm(Item it) {}
        public void onSpotted(float amount) {}
        public void onCountdown(int n) {}
        public void onEnd(int phase) {}
        public void onPeekWarn(Owner o) {}
        public void onDogWake(Dog d) {}
        public void onBark(Dog d) {}
        public void onAnger(int level) {}
    }

    @Test
    public void allLevelsArePlayable() {
        for (int n = 1; n <= LevelSpec.COUNT; n++) {
            LevelSpec spec = new LevelSpec(n);
            GameWorld w = new GameWorld(spec, Breed.GINGER, 1, new Quiet());
            Room r = w.room;
            // every surface reachable from the floor
            for (int s = 1; s < r.surfaces.size(); s++) {
                Cat c = new Cat(Breed.GINGER, r.floorWalkMin() + 40, Room.FLOOR);
                assertTrue("level " + n + " surface " + s + " unreachable", c.planTo(r, s, (r.surfaces.get(s).x1 + r.surfaces.get(s).x2) / 2));
            }
            assertTrue("level " + n + " has only " + w.items.size() + " items", w.items.size() >= 6);
            assertTrue("level " + n + " target too high", w.target * 1.5f <= w.totalValue * 0.95f);
            // no item inside the owners' area
            for (Item it : w.items) {
                for (Room.Spot sp : r.spots) {
                    boolean inside = it.x > sp.x1 + 20 && it.x < sp.x2 - 20 && it.y > Room.FLOOR - 450;
                    assertTrue("level " + n + " item " + it.type + " in owner area", !inside);
                }
            }
            if (spec.goal == LevelSpec.GOAL_TREASURE) {
                boolean has = false;
                for (Item it : w.items) has |= it.treasure;
                assertTrue("level " + n + " treasure goal without treasure", has);
            }
        }
    }

    /** A bot that keeps knocking things off while freezing whenever the owner looks should win level 1-3. */
    @Test
    public void botCanWinEarlyLevels() {
        for (int n = 1; n <= 3; n++) {
            GameWorld w = new GameWorld(new LevelSpec(n), Breed.GINGER, 1, new Quiet());
            float t = 0, next = 0;
            while (w.phase == GameWorld.COUNTDOWN || w.phase == GameWorld.PLAYING) {
                w.update(1 / 60f);
                t += 1 / 60f;
                if (w.phase != GameWorld.PLAYING) continue;
                boolean danger = false;
                for (Owner o : w.owners) danger |= o.state == Owner.ALERT || o.watching();
                if (danger) { w.cat.freeze(); continue; }
                if (t > next && w.cat.state == Cat.IDLE && w.cat.path.isEmpty() && w.cat.target == null) {
                    next = t + 0.3f;
                    ArrayList<Item> c = new ArrayList<>();
                    for (Item it : w.items) if (it.alive() && it.surface > 0 && it.state == Item.RESTING) c.add(it);
                    if (!c.isEmpty()) {
                        Item it = c.get((int) (t * 7) % c.size());
                        w.tap(it.x, it.y - it.height() / 2);
                    }
                }
                if (t > 200) break;
            }
            assertTrue("bot lost level " + n + " phase=" + w.phase + " damage=" + w.damage + "/" + w.target, w.phase == GameWorld.WON);
        }
    }
}
