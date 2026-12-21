package jumpman;

import java.awt.Graphics2D;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class StageSignals {
    private StageSignals() {}

    static void draw(Graphics2D g, Game game, boolean motion) {
        Level level = game.level();
        int tick = motion ? game.tick : 0;
        if (level == Level.RELAY_WORKS) {
            relay(g, tick);
        } else if (level == Level.STEAM_SHAFT) {
            steam(g, level, game.tick);
        } else if (level == Level.STATIC_YARD) {
            yard(g, game);
        } else if (level == Level.ECHO_CORE) {
            echo(g, game.chipCount, tick);
        } else if (level == Level.DEAD_AIR) {
            deadAir(g, game.combat.armed);
        } else if (level == Level.SIGNAL_PRESS) {
            press(g, level, game.tick);
        } else if (level == Level.EMBER_RELAY) {
            ember(g, tick, motion);
        } else if (level == Level.CARRIER_BAY) {
            carrier(g, level, game.tick);
        } else if (level == Level.ANTENNA_KEEP) {
            keep(g, level, game.chipCount);
        }
    }

    private static void relay(Graphics2D g, int tick) {
        text(g, "UPPER", 64, 125, 1, MID);
        text(g, "LOWER", 121, 171, 1, MID);
        g.setColor(DIM);
        g.drawLine(152, 165, 181, 165);
        int pulse = tick / 4 % 24;
        fill(g, MID, 152 + pulse, 165, 5, 1);
        g.drawPolyline(new int[]{181, 184, 181}, new int[]{162, 165, 168}, 3);
    }

    private static void steam(Graphics2D g, Level level, int tick) {
        for (Level.Vent vent : level.vents()) {
            int x = vent.x() - 13;
            int y = vent.y() - 30;
            var phase = vent.phase(tick);
            panel(g, x, y, 17, 7);
            for (int bar = 0; bar < 3; bar++) {
                var ink = switch (phase) {
                    case IDLE -> bar == 0 ? MID : DIM;
                    case WARNING -> bar < 2 ? BRIGHT : DIM;
                    case ACTIVE -> WHITE;
                };
                fill(g, ink, x + 3 + bar * 4, y + 2, 2, 3);
            }
        }
    }

    private static void yard(Graphics2D g, Game game) {
        for (int i = 0; i < game.level().platforms().size(); i++) {
            Level.Platform deck = game.level().platforms().get(i);
            if (!deck.canDrop()) continue;
            int age = game.collapseAge(i);
            if (age >= deck.dropDelay()) continue;
            int x = (deck.left() + deck.right()) / 2 - 9;
            int y = deck.y() + 8;
            int lit = age < 0 ? 6 : (int) Math.ceil(6 * (1 - age / (double) deck.dropDelay()));
            panel(g, x, y, 19, 6);
            for (int notch = 0; notch < 6; notch++) {
                fill(g, notch < lit ? (lit <= 2 ? WHITE : MID) : DIM, x + 1 + notch * 3, y + 2, 2, 2);
            }
        }
    }

    private static void echo(Graphics2D g, int chips, int tick) {
        for (int wave = 0; wave < chips; wave++) {
            int radius = 16 + (tick / 2 + wave * 13) % 46;
            g.setColor(wave == chips - 1 ? DIM : SHADOW);
            g.drawArc(160 - radius, 111 - radius / 2, radius * 2, radius, 18, 110);
            g.drawArc(160 - radius, 111 - radius / 2, radius * 2, radius, 198, 110);
        }
    }

    private static void deadAir(Graphics2D g, boolean armed) {
        panel(g, 81, 155, 48, 10);
        text(g, armed ? "ONLINE" : "READY", 86, 157, 1, armed ? MID : BRIGHT);
    }

    private static void press(Graphics2D g, Level level, int tick) {
        for (Level.Crusher crusher : level.crushers()) {
            int x = crusher.x() + 11;
            int y = crusher.top() + 6;
            panel(g, x, y, 9, 8);
            if (crusher.warningAge(tick) >= 0) {
                fill(g, WHITE, x + 4, y + 1, 1, 3);
                fill(g, WHITE, x + 4, y + 6, 1, 1);
            } else if (crusher.fullyRaised(tick)) {
                g.setColor(MID);
                g.drawPolyline(new int[]{x + 2, x + 4, x + 6}, new int[]{y + 3, y + 5, y + 2}, 3);
            }
        }
    }

    private static void ember(Graphics2D g, int tick, boolean motion) {
        if (!motion) return;
        for (int i = 0; i < 14; i++) {
            int x = 26 + Math.floorMod(i * 83 - tick / 3, 269);
            int y = 44 + Math.floorMod(i * 59 + tick / (3 + i % 2), 128);
            fill(g, i % 5 == 0 ? DIM : SHADOW, x, y, 1 + i % 2, 1);
        }
    }

    private static void carrier(Graphics2D g, Level level, int tick) {
        for (Level.Platform deck : level.platforms()) {
            if (deck.shuttle() == null) continue;
            int x = deck.left();
            int y = deck.y() + 9;
            double offset = deck.travelAt(tick);
            drawDock(g, x, y, Math.abs(offset) < 1);
            int farDock = x + deck.shuttle().distance();
            drawDock(g, farDock, y, Math.abs(offset - deck.shuttle().distance()) < 1);
        }
    }

    private static void drawDock(Graphics2D g, int x, int y, boolean docked) {
        panel(g, x - 5, y - 2, 11, 6);
        fill(g, docked ? WHITE : MID, x - 3, y, docked ? 7 : 3, 2);
    }

    private static void keep(Graphics2D g, Level level, int chips) {
        int size = level.chips().size();
        panel(g, 205, 35, 80, 13);
        for (int i = 0; i < size; i++) {
            fill(g, i < chips ? BRIGHT : DIM, 211 + 7 * i, 39, 3, 5);
        }
    }

    private static void panel(Graphics2D g, int x, int y, int width, int height) {
        fill(g, BLACK, x, y, width, height);
        g.setColor(DIM);
        g.drawRect(x, y, width - 1, height - 1);
    }
}
