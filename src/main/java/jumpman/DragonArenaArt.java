package jumpman;

import java.awt.Color;
import java.awt.Graphics2D;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class DragonArenaArt {
    private static final double SCALE = 0.59;
    private static final int PLANK_WIDTH = 10;

    private DragonArenaArt() {}

    static void drawBackdrop(Graphics2D g) {
        g.setColor(SHADOW);
        for (int x : new int[]{30, 95, 160, 225, 290}) {
            g.drawArc(x - 31, 42, 62, 94, 0, 180);
            g.drawArc(x - 26, 48, 52, 83, 0, 180);
            g.drawLine(x - 31, 91, x - 31, DragonFight.FLOOR);
            g.drawLine(x + 31, 91, x + 31, DragonFight.FLOOR);
        }
        g.setColor(DIM);
        g.drawLine(55, 62, 55, DragonFight.FLOOR);
        g.drawLine(266, 62, 266, DragonFight.FLOOR);
        g.drawLine(55, 68, 160, 135);
        g.drawLine(266, 68, 160, 135);
    }

    static void draw(Graphics2D g, Game game, double renderTick) {
        int floor = DragonFight.FLOOR;
        DragonFight dragon = game.dragon;
        boolean pulling = game.screen == Game.Screen.BRIDGE_COLLAPSE;
        int age = pulling ? game.sceneTick : 0;
        int lavaTick = game.tick + age;
        fill(g, DIM, 56, 184, 210, 15);
        for (int x = 56; x < 264; x += 8) {
            int wave = (x / 8 + lavaTick / 5) % 4;
            fill(g, MID, x, 184 + wave, 6, 1);
            fill(g, SHADOW, x + 2, 191 - wave, 4, 1);
        }
        drawBridge(g, age);
        String prompt = game.canPullBridgeSwitch() ? (game.controllerHints ? "Y PULL" : "ENTER PULL") : null;
        drawSwitch(g, floor, pulling, prompt);

        if (pulling && age >= 47) {
            int splash = age - 47;
            if (splash < 18) {
                int x = (int) Math.round(dragon.x(game.tick));
                for (int direction : new int[]{-1, 1}) {
                    fill(g, splash < 8 ? WHITE : MID, x + direction * (splash + 4), 173 + splash / 2, 3, 2);
                }
            }
            return;
        }

        int x = (int) Math.round(dragon.x(renderTick));
        int feet = (int) Math.round(dragon.feet(renderTick));
        int fall = Math.max(0, age - 10);
        drawDragon(g, x, feet + fall * fall / 20, dragon.facing, game.tick + age, fall);
        if (pulling) {
            return;
        }

        drawAttackCue(g, dragon, game.tick, x, feet);
        for (DragonFight.Flame flame : dragon.flames) {
            double elapsed = Math.max(renderTick, flame.startedAt());
            drawFlame(g, flame, (int) Math.round(flame.x(elapsed)), floor, game.tick);
        }
        if (dragon.sparkUntil > game.tick) {
            int sparkX = (int) Math.round(dragon.sparkX);
            int sparkY = (int) Math.round(dragon.sparkY);
            fill(g, WHITE, sparkX - 3, sparkY, 7, 1);
            fill(g, BRIGHT, sparkX, sparkY - 3, 1, 7);
        }
    }

    private static void drawBridge(Graphics2D g, int collapse) {
        for (int x = Level.ROOST_BRIDGE.left(); x < Level.ROOST_BRIDGE.right(); x += PLANK_WIDTH) {
            int lag = (Level.ROOST_BRIDGE.right() - x) / 8;
            int fall = Math.max(0, collapse - lag);
            int y = DragonFight.FLOOR + fall * fall / 12;
            if (y < 199) {
                fill(g, BRIGHT, x, y, PLANK_WIDTH - 1, 2);
                fill(g, MID, x + 1, y + 2, PLANK_WIDTH - 3, 4);
                fill(g, BLACK, x + 3, y + 3, 3, 1);
            }
        }
    }

    private static void drawSwitch(Graphics2D g, int floor, boolean pulled, String prompt) {
        int x = DragonFight.SWITCH_X;
        fill(g, DIM, x - 7, floor - 6, 14, 6);
        fill(g, BRIGHT, x - 6, floor - 7, 12, 1);
        g.setColor(WHITE);
        int handle = pulled ? x + 7 : x - 6;
        g.drawLine(x, floor - 8, handle, floor - 17);
        fill(g, WHITE, handle - 2, floor - 19, 5, 3);
        if (prompt != null) {
            text(g, prompt, 243, floor - 34, 1, WHITE);
        } else if (!pulled) {
            text(g, "SWITCH", 264, floor - 34, 1, BRIGHT);
        }
    }

    static void drawEndingBank(Graphics2D g, int time) {
        Graphics2D backdrop = (Graphics2D) g.create();
        backdrop.translate(0, -30);
        drawBackdrop(backdrop);
        backdrop.dispose();

        int floor = 124;
        fill(g, DIM, 14, floor, 51, 20);
        fill(g, DIM, 215, floor, 92, 20);
        fill(g, MID, 14, floor, 51, 2);
        fill(g, MID, 215, floor, 92, 2);
        fill(g, DIM, 65, 138, 150, 6);
        for (int x = 68; x < 210; x += 8) {
            int wave = (x / 8 + time / 5) % 4;
            fill(g, MID, x, 139 + wave, 6, 1);
        }
        drawSwitch(g, floor, true, null);
    }

    private static void drawDragon(Graphics2D g, int x, int feet, int facing, int tick, int fall) {
        Graphics2D sprite = (Graphics2D) g.create();
        sprite.translate(x, feet);
        sprite.rotate(fall * 0.02);
        sprite.scale(-facing, 1);
        DragonArt.draw(sprite, -44, -61, SCALE, tick);
        sprite.dispose();
    }

    private static void drawAttackCue(Graphics2D g, DragonFight dragon, int tick, int x, int feet) {
        Color cue = tick / 5 % 2 == 0 ? WHITE : BRIGHT;
        switch (dragon.phase(tick)) {
            case BREATH_TELL -> {
                int mouth = x + dragon.facing * 39;
                fill(g, cue, mouth - 2, feet - 26, 5, 5);
                fill(g, MID, mouth + dragon.facing * 6, feet - 24, 2, 2);
                fill(g, BRIGHT, mouth + dragon.facing * 12, feet - 23, 2, 1);
            }
            case LEAP_TELL -> {
                g.setColor(cue);
                for (int arrow = -12; arrow <= 12; arrow += 12) {
                    g.drawPolyline(new int[]{x + arrow - 4, x + arrow, x + arrow + 4},
                            new int[]{feet - 64, feet - 68, feet - 64}, 3);
                }
                fill(g, MID, x - 34, feet - 2, 68, 1);
            }
            case WATCHING, BREATH, LEAP, RECOVERY -> { }
        }
    }

    private static void drawFlame(Graphics2D g, DragonFight.Flame flame, int x, int floor, int tick) {
        int length = flame.halfWidth();
        int height = flame.height();
        int ripple = tick / 3 % 3;
        g.setColor(flame.shockwave() ? BRIGHT : WHITE);
        g.fillPolygon(new int[]{x - length, x - 4, x, x + 4, x + length},
                new int[]{floor - 1, floor - height + 2, floor - height, floor - height + ripple, floor - 1}, 5);
        fill(g, flame.shockwave() ? WHITE : MID, x - length + 2, floor - 2, length * 2 - 4, 1);
        fill(g, MID, x - flame.direction() * (length + 4), floor - 4, 2, 1);
    }
}
