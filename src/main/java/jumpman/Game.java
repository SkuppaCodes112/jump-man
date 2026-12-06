package jumpman;

import java.util.Arrays;
import java.util.List;

final class Game {
    static final int WIDTH = 320;
    static final int HEIGHT = 224;
    static final int EXIT_X = 291;
    static final int EXIT_Y = 67;
    static final List<Platform> PLATFORMS = List.of(
            new Platform(14, 306, 184),
            new Platform(44, 306, 145),
            new Platform(14, 274, 106),
            new Platform(151, 306, EXIT_Y));
    static final List<Ladder> LADDERS = List.of(
            new Ladder(274, 145, 184),
            new Ladder(68, 106, 145),
            new Ladder(236, EXIT_Y, 106));
    static final List<Chip> CHIPS = List.of(new Chip(211, 176), new Chip(118, 137), new Chip(174, 98));
    static final List<Sweeper> SWEEPERS = List.of(
            new Sweeper(104, 234, 184, 0.79, 45),
            new Sweeper(128, 232, 145, 0.90, 67),
            new Sweeper(91, 196, 106, 0.84, 23),
            new Sweeper(248, 270, EXIT_Y, 0.61, 6));

    private static final double SPEED = 1.65;
    private static final double GRAVITY = 0.21;
    private static final double JUMP_SPEED = 3.25;
    private static final double CLIMB_SPEED = 1.25;
    private static final int HALF_WIDTH = 4;
    private static final int PLAYER_HEIGHT = 12;

    enum Screen { TITLE, PLAYING, PAUSED, CLEARED, GAME_OVER }

    record Platform(int left, int right, int y) {
        boolean supports(double x) {
            return x + HALF_WIDTH > left && x - HALF_WIDTH < right;
        }
    }

    record Ladder(int x, int top, int bottom) {}
    record Chip(int x, int y) {}

    record Sweeper(int left, int right, int y, double speed, int offset) {
        double x(int tick) {
            int range = right - left;
            double distance = (offset + tick * speed) % (2 * range);
            return left + range - Math.abs(range - distance);
        }
    }

    record Input(int horizontal, int vertical, boolean jump) {}

    private final boolean[] collected = new boolean[CHIPS.size()];
    Screen screen = Screen.TITLE;
    double x;
    double feet;
    int facing;
    int tick;
    int lives;
    int chipCount;
    int score;
    int invincible;
    boolean walking;
    boolean grounded;
    Ladder ladder;
    private double fallSpeed;

    Game() {
        lives = 3;
        respawn();
    }

    void start() {
        Arrays.fill(collected, false);
        chipCount = 0;
        score = 0;
        lives = 3;
        tick = 0;
        invincible = 0;
        respawn();
        screen = Screen.PLAYING;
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

        for (int i = 0; i < CHIPS.size(); i++) {
            Chip chip = CHIPS.get(i);
            if (!collected[i] && touches(chip.x, chip.y - 4, chip.y + 4, 4)) {
                collected[i] = true;
                chipCount++;
                score += 100;
            }
        }

        if (invincible == 0) {
            for (Sweeper sweeper : SWEEPERS) {
                if (touches(sweeper.x(tick), sweeper.y - 8, sweeper.y, 6)) {
                    loseLife();
                    return;
                }
            }
        }

        if (chipCount == CHIPS.size() && grounded && feet == EXIT_Y && Math.abs(x - EXIT_X) <= 7) {
            score += 500;
            screen = Screen.CLEARED;
        }
    }

    boolean hasChip(int index) {
        return collected[index];
    }

    private void attachToLadder(int direction) {
        for (Ladder candidate : LADDERS) {
            int entryY = direction < 0 ? candidate.bottom : candidate.top;
            if (feet == entryY && Math.abs(x - candidate.x) <= 6) {
                ladder = candidate;
                x = ladder.x;
                grounded = false;
                return;
            }
        }
    }

    private void climb(int direction) {
        walking = direction != 0;
        feet = Math.clamp(feet + direction * CLIMB_SPEED, ladder.top, ladder.bottom);
        if (feet == ladder.top || feet == ladder.bottom) {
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
            for (Platform platform : PLATFORMS.reversed()) {
                if (feet <= platform.y && nextFeet >= platform.y && platform.supports(x)) {
                    feet = platform.y;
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
        x = 28;
        feet = PLATFORMS.getFirst().y;
        facing = 1;
        ladder = null;
        fallSpeed = 0;
        grounded = true;
        walking = false;
    }
}
