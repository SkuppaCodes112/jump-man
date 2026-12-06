package jumpman;

import java.util.List;
import jumpman.Level.Chip;
import jumpman.Level.Ladder;
import jumpman.Level.Platform;
import jumpman.Level.Sweeper;
import jumpman.Level.Vent;

final class Game {
    static final int WIDTH = 320;
    static final int HEIGHT = 224;
    private static final List<Level> LEVELS = List.of(Level.SIGNAL_TOWER, Level.RELAY_WORKS, Level.STEAM_SHAFT);

    private static final double SPEED = 1.65;
    private static final double GRAVITY = 0.21;
    private static final double JUMP_SPEED = 3.50;
    private static final double CLIMB_SPEED = 1.25;
    private static final int HALF_WIDTH = 4;
    private static final int PLAYER_HEIGHT = 12;

    enum Screen { TITLE, PLAYING, PAUSED, LEVEL_CLEAR, CLEARED, GAME_OVER }

    record Input(int horizontal, int vertical, boolean jump) {}

    private int levelIndex;
    private boolean[] collected;
    Screen screen = Screen.TITLE;
    double x;
    double feet;
    int facing;
    int tick;
    int lives = 3;
    int chipCount;
    int score;
    int invincible;
    boolean walking;
    boolean grounded;
    Ladder ladder;
    private double fallSpeed;

    Game() {
        resetLevel();
    }

    Level level() {
        return LEVELS.get(levelIndex);
    }

    int levelNumber() {
        return levelIndex + 1;
    }

    Level nextLevel() {
        return LEVELS.get(levelIndex + 1);
    }

    void start() {
        levelIndex = 0;
        score = 0;
        lives = 3;
        resetLevel();
        screen = Screen.PLAYING;
    }

    void continueToNextLevel() {
        if (screen == Screen.LEVEL_CLEAR) {
            levelIndex++;
            resetLevel();
            screen = Screen.PLAYING;
        }
    }

    private void resetLevel() {
        collected = new boolean[level().chips().size()];
        chipCount = 0;
        tick = 0;
        invincible = 0;
        respawn();
    }

    void pause() {
        if (screen == Screen.PLAYING) {
            screen = Screen.PAUSED;
        }
    }

    void resume() {
        if (screen == Screen.PAUSED) {
            screen = Screen.PLAYING;
        }
    }

    void step(Input input) {
        if (screen != Screen.PLAYING) {
            return;
        }
        tick++;
        if (invincible > 0) {
            invincible--;
        }

        if (ladder == null && grounded && input.vertical != 0) {
            attachToLadder(input.vertical);
        }
        if (ladder != null) {
            climb(input.vertical);
        } else {
            move(input);
        }

        if (feet > HEIGHT) {
            loseLife();
            return;
        }

        Level level = level();
        for (int i = 0; i < level.chips().size(); i++) {
            Chip chip = level.chips().get(i);
            if (!collected[i] && touches(chip.x(), chip.y() - 4, chip.y() + 4, 4)) {
                collected[i] = true;
                chipCount++;
                score += 100;
            }
        }

        if (invincible == 0) {
            for (Sweeper sweeper : level.sweepers()) {
                if (touches(sweeper.x(tick), sweeper.y() - 8, sweeper.y(), 6)) {
                    loseLife();
                    return;
                }
            }
            for (Vent vent : level.vents()) {
                if (vent.phase(tick) == Vent.Phase.ACTIVE
                        && touches(vent.x(), vent.y() - Vent.STEAM_HEIGHT, vent.y(), Vent.HALF_WIDTH)) {
                    loseLife();
                    return;
                }
            }
        }

        if (chipCount == level.chips().size() && grounded && feet == level.exitY() && Math.abs(x - level.exitX()) <= 7) {
            score += 500;
            screen = levelIndex + 1 < LEVELS.size() ? Screen.LEVEL_CLEAR : Screen.CLEARED;
        }
    }

    boolean hasChip(int index) {
        return collected[index];
    }

    private void attachToLadder(int direction) {
        for (Ladder candidate : level().ladders()) {
            int entryY = direction < 0 ? candidate.bottom() : candidate.top();
            if (feet == entryY && Math.abs(x - candidate.x()) <= 6) {
                ladder = candidate;
                x = ladder.x();
                grounded = false;
                return;
            }
        }
    }

    private void climb(int direction) {
        walking = direction != 0;
        feet = Math.clamp(feet + direction * CLIMB_SPEED, ladder.top(), ladder.bottom());
        if (feet == ladder.top() || feet == ladder.bottom()) {
            grounded = true;
            fallSpeed = 0;
            ladder = null;
        }
    }

    private void move(Input input) {
        walking = input.horizontal != 0;
        if (walking) {
            facing = input.horizontal;
        }
        x = Math.clamp(x + input.horizontal * SPEED, 9.0, WIDTH - 9.0);
        if (grounded && input.jump) {
            fallSpeed = -JUMP_SPEED;
        }

        double nextFeet = feet + fallSpeed;
        grounded = false;
        if (fallSpeed >= 0) {
            // Check from top to bottom so a fall lands on the first deck it crosses.
            for (Platform platform : level().platforms().reversed()) {
                if (feet <= platform.y() && nextFeet >= platform.y() && platform.supports(x, HALF_WIDTH)) {
                    feet = platform.y();
                    fallSpeed = 0;
                    grounded = true;
                    return;
                }
            }
        }
        feet = nextFeet;
        fallSpeed += GRAVITY;
    }

    private boolean touches(double center, int top, int bottom, int halfWidth) {
        return Math.abs(x - center) < HALF_WIDTH + halfWidth && feet > top && feet - PLAYER_HEIGHT < bottom;
    }

    private void loseLife() {
        lives--;
        if (lives == 0) {
            screen = Screen.GAME_OVER;
        } else {
            respawn();
            invincible = 100;
        }
    }

    private void respawn() {
        x = level().spawnX();
        feet = level().platforms().getFirst().y();
        facing = 1;
        ladder = null;
        fallSpeed = 0;
        grounded = true;
        walking = false;
    }
}
