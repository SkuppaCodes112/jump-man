package jumpman;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import jumpman.GameFeedback.Kind;
import jumpman.Game.Hit;
import jumpman.Level.Armory;
import jumpman.Level.Crusher;

final class LaserCombat {
    static final int GUN_HEIGHT = 6;
    static final int SENTRY_HEIGHT = 11;
    static final int SENTRY_HALF_WIDTH = 6;
    private static final int PLAYER_COOLDOWN = 16;
    private static final int CHARGE_TICKS = 20;
    private static final int SENTRY_RANGE = 158;

    final Armory armory;
    final List<Sentry> sentries;
    final List<Bolt> bolts = new ArrayList<>();
    boolean armed;
    private int nextPlayerShot;

    LaserCombat(Armory armory) {
        this.armory = armory;
        sentries = armory.sentries().stream().map(Sentry::new).toList();
    }

    Hit step(Game game, boolean fire) {
        if (!armed && game.touches(armory.x(), armory.y() - 13, armory.y() - 3, 6)) {
            armed = true;
        }
        if (armed && fire && game.ladder == null && game.tick >= nextPlayerShot) {
            bolts.add(new Bolt(game.x + game.facing * 8, game.feet - GUN_HEIGHT, game.facing, true));
            game.addFeedback(Kind.LASER, game.x, game.feet - GUN_HEIGHT);
            nextPlayerShot = game.tick + PLAYER_COOLDOWN;
        }

        for (Iterator<Bolt> shots = bolts.iterator(); shots.hasNext();) {
            Bolt shot = shots.next();
            shot.advance();
            if (blockedByCrusher(game, shot) || (shot.playerShot && hitsTarget(game, shot))) {
                shots.remove();
            } else if (!shot.playerShot && game.invincible == 0
                    && game.touches(shot.sweepCenter(), shot.y - 1, shot.y + 1, shot.sweepHalfWidth())) {
                shots.remove();
                return Hit.LASER;
            } else if (shot.travelTicks == 0 || shot.x < -8 || shot.x > Game.WIDTH + 8) {
                shots.remove();
            }
        }

        for (Sentry sentry : sentries) {
            if (sentry.health > 0) {
                if (game.invincible == 0
                        && game.touchesDeckHazard(sentry.x(), sentry.y(), SENTRY_HEIGHT, SENTRY_HALF_WIDTH)) {
                    return Hit.SENTRY;
                }
                aimOrFire(game, sentry);
            }
        }
        return null;
    }

    private boolean hitsTarget(Game game, Bolt shot) {
        return game.dragon == null ? hitSentry(game, shot) : game.dragon.deflect(shot, game.tick);
    }

    private boolean blockedByCrusher(Game game, Bolt shot) {
        for (Crusher crusher : game.level().crushers()) {
            if (shot.y + 1 > crusher.top() && shot.y - 1 < crusher.bottom(game.tick)
                    && Math.abs(crusher.x() - shot.sweepCenter()) < Crusher.HALF_WIDTH + shot.sweepHalfWidth()) {
                return true;
            }
        }
        return false;
    }

    private void aimOrFire(Game game, Sentry sentry) {
        if (sentry.fireAt != 0) {
            if (game.tick >= sentry.fireAt) {
                bolts.add(new Bolt(sentry.x() + sentry.facing * 8, sentry.y() - GUN_HEIGHT, sentry.facing, false));
                sentry.fireAt = 0;
                sentry.readyAt = game.tick + sentry.position.cooldown();
            }
        } else if (game.tick >= sentry.readyAt && Math.abs(game.feet - sentry.y()) <= 17
                && Math.abs(game.x - sentry.x()) <= SENTRY_RANGE) {
            sentry.facing = game.x < sentry.x() ? -1 : 1;
            sentry.fireAt = game.tick + CHARGE_TICKS;
        }
    }

    private boolean hitSentry(Game game, Bolt shot) {
        for (Sentry sentry : sentries) {
            if (sentry.health > 0 && shot.y + 1 > sentry.y() - SENTRY_HEIGHT && shot.y - 1 < sentry.y()
                    && Math.abs(sentry.x() - shot.sweepCenter()) < SENTRY_HALF_WIDTH + shot.sweepHalfWidth()) {
                sentry.health--;
                sentry.hitAt = game.tick;
                if (sentry.health == 0) {
                    game.score += 150;
                    game.addFeedback(Kind.SENTRY, sentry.x(), sentry.y() - 6);
                }
                return true;
            }
        }
        return false;
    }

    boolean justFired(int tick) {
        return nextPlayerShot - tick > PLAYER_COOLDOWN - 3;
    }

    void clearFire(int tick) {
        bolts.clear();
        nextPlayerShot = tick;
        for (Sentry sentry : sentries) {
            sentry.fireAt = 0;
            sentry.readyAt = tick;
        }
    }

    static final class Sentry {
        final Level.Sentry position;
        int facing;
        int health = 2;
        int fireAt;
        int hitAt = -10;
        private int readyAt;

        Sentry(Level.Sentry position) {
            this.position = position;
            facing = position.facing();
        }

        int x() {
            return position.x();
        }

        int y() {
            return position.y();
        }
    }

    static final class Bolt {
        private static final int HALF_WIDTH = 3;
        final double y;
        final int direction;
        final boolean playerShot;
        double x;
        double previousX;
        private int travelTicks;

        Bolt(double x, double y, int direction, boolean playerShot) {
            this.x = x;
            previousX = x;
            this.y = y;
            this.direction = direction;
            this.playerShot = playerShot;
            travelTicks = playerShot ? 28 : 64;
        }

        void advance() {
            previousX = x;
            x += direction * (playerShot ? 5.0 : 3.2);
            travelTicks--;
        }

        double sweepCenter() {
            return (previousX + x) / 2;
        }

        double sweepHalfWidth() {
            return HALF_WIDTH + Math.abs(x - previousX) / 2;
        }
    }
}
