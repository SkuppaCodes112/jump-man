package jumpman;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import jumpman.Game.Hit;

final class DragonFight {
    static final int FLOOR = 154;
    static final int SWITCH_X = 289;
    static final int COLLAPSE_TICKS = 96;
    private static final int CYCLE = 246;
    private static final int BREATH_TELL = 18;
    private static final int BREATH_START = 44;
    private static final int LEAP_TELL = 101;
    private static final int LEAP_START = 130;
    private static final int LEAP_END = 190;
    private static final int BODY_HEIGHT = 35;
    private static final int BODY_HALF_WIDTH = 23;
    private static final int RIGHT_X = 192;
    private static final int LEFT_X = 154;

    enum Phase { WATCHING, BREATH_TELL, BREATH, LEAP_TELL, LEAP, RECOVERY }

    final List<Flame> flames = new ArrayList<>();
    int facing = -1;
    double sparkX;
    double sparkY;
    int sparkUntil;

    Hit step(Game game) {
        int age = game.tick % CYCLE;
        double x = x(game.tick);
        double feet = feet(game.tick);
        Phase phase = phase(game.tick);
        if (phase == Phase.WATCHING || phase == Phase.RECOVERY || phase == Phase.LEAP_TELL) {
            facing = game.x < x ? -1 : 1;
        }
        if (age == BREATH_START || age == 63 || age == 82) {
            flames.add(new Flame(x + facing * 31, facing, game.tick, false));
        }
        if (age == LEAP_END) {
            flames.add(new Flame(x - 26, -1, game.tick, true));
            flames.add(new Flame(x + 26, 1, game.tick, true));
        }

        if (game.touches(x, feet - BODY_HEIGHT, feet, BODY_HALF_WIDTH)) {
            return Hit.DRAGON;
        }
        for (Iterator<Flame> iterator = flames.iterator(); iterator.hasNext();) {
            Flame flame = iterator.next();
            double headX = flame.x(game.tick);
            if (headX < -12 || headX > Game.WIDTH + 12) {
                iterator.remove();
                continue;
            }
            double previousX = flame.x(Math.max(flame.startedAt(), game.tick - 1));
            double halfWidth = flame.halfWidth() + Math.abs(headX - previousX) / 2;
            if (game.touches((headX + previousX) / 2, FLOOR - flame.height(), FLOOR, halfWidth)) {
                return flame.shockwave() ? Hit.SHOCKWAVE : Hit.FLAME;
            }
        }
        return null;
    }

    boolean deflect(LaserCombat.Bolt bolt, int tick) {
        double feet = feet(tick);
        if (bolt.y + 1 <= feet - BODY_HEIGHT || bolt.y - 1 >= feet
                || Math.abs(bolt.sweepCenter() - x(tick)) >= BODY_HALF_WIDTH + bolt.sweepHalfWidth()) {
            return false;
        }
        sparkX = bolt.x;
        sparkY = bolt.y;
        sparkUntil = tick + 6;
        return true;
    }

    Phase phase(int tick) {
        int age = tick % CYCLE;
        if (age < BREATH_TELL) {
            return Phase.WATCHING;
        }
        if (age < BREATH_START) {
            return Phase.BREATH_TELL;
        }
        if (age < LEAP_TELL) {
            return Phase.BREATH;
        }
        if (age < LEAP_START) {
            return Phase.LEAP_TELL;
        }
        return age < LEAP_END ? Phase.LEAP : Phase.RECOVERY;
    }

    double x(double tick) {
        boolean movingLeft = (int) (tick / CYCLE) % 2 == 0;
        double progress = leapProgress(tick);
        return movingLeft ? RIGHT_X - (RIGHT_X - LEFT_X) * progress : LEFT_X + (RIGHT_X - LEFT_X) * progress;
    }

    double feet(double tick) {
        double progress = leapProgress(tick);
        return FLOOR - 62 * 4 * progress * (1 - progress);
    }

    private double leapProgress(double tick) {
        return Math.clamp((tick % CYCLE - LEAP_START) / (LEAP_END - LEAP_START), 0.0, 1.0);
    }

    record Flame(double startX, int direction, int startedAt, boolean shockwave) {
        double x(double tick) {
            return startX + direction * (shockwave ? 4.1 : 3.6) * (tick - startedAt);
        }

        int halfWidth() {
            return shockwave ? 8 : 6;
        }

        int height() {
            return shockwave ? 7 : 10;
        }
    }
}
