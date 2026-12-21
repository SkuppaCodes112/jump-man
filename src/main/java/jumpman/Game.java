package jumpman;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import jumpman.GameFeedback.Cue;
import jumpman.GameFeedback.Kind;
import jumpman.Level.Chip;
import jumpman.Level.Crusher;
import jumpman.Level.EmberDrop;
import jumpman.Level.Ladder;
import jumpman.Level.Platform;
import jumpman.Level.Spikes;
import jumpman.Level.Sweeper;
import jumpman.Level.Vent;

final class Game {
    static final String TITLE = "SKUPPS JUMP !";
    static final int WIDTH = 320;
    static final int HEIGHT = 224;
    static final int KNOCKOUT_TICKS = 44;
    private static final List<Level> LEVELS = Station.ALL.stream().map(Station::level).toList();

    private static final double RUN_SPEED = 1.95;
    private static final double GROUND_ACCELERATION = 0.78;
    private static final double GROUND_BRAKE = 1.15;
    private static final double AIR_ACCELERATION = 0.68;
    private static final double RISE_GRAVITY = 0.26;
    private static final double FALL_GRAVITY = 0.32;
    private static final double JUMP_SPEED = 3.90;
    private static final double RELEASED_JUMP_SPEED = 2.05;
    private static final double CLIMB_SPEED = 1.45;
    private static final int LADDER_REACH = 8;
    private static final int JUMP_BUFFER_TICKS = 6;
    private static final int COYOTE_TICKS = 4;
    private static final int HALF_WIDTH = 4;
    private static final int PLAYER_HEIGHT = 12;
    private static final int CUTSCENE_PANEL_TICKS = 250;
    private static final int LEVEL_TITLE_TICKS = 96;
    private static final int PLATFORM_REBUILD_TICKS = 145;

    enum Screen { TITLE, INTRO, LEVEL_TITLE, PLAYING, DYING, PAUSED, LEVEL_CLEAR, DRAGON_TEASER, BRIDGE_COLLAPSE, ENDING, CLEARED, GAME_OVER }
    enum IntroScene { TUNING, PORTAL, ON_AIR }
    enum DragonScene { TRANSMISSION, REVEAL, BRIDGE }
    enum EndingScene { SIGN_OFF, BACK_HOME }
    enum Hit {
        FALL("FELL OFF THE DECK"), PATROL("HIT A PATROL"), STEAM("HIT BY STEAM"), SPIKES("LANDED ON SPIKES"),
        CRUSHER("CAUGHT BY A CRUSHER"), EMBER("HIT BY EMBERS"), SENTRY("HIT A SENTRY"), LASER("HIT BY A LASER"),
        DRAGON("HIT KILOHERTZ"), FLAME("HIT BY DRAGON FIRE"), SHOCKWAVE("HIT BY A LANDING WAVE");

        final String label;

        Hit(String label) {
            this.label = label;
        }
    }

    record Input(int horizontal, int vertical, boolean jumpPressed, boolean jumpHeld, boolean fire) {}

    record Checkpoint(int levelNumber, int lives, int score, boolean laser, String chips, String sentries) {
        boolean valid() {
            if (levelNumber < 1 || levelNumber > LEVELS.size() || lives < 1 || lives > 3 || score < 0) {
                return false;
            }
            Level level = LEVELS.get(levelNumber - 1);
            int sentryCount = level.armory() == null ? 0 : level.armory().sentries().size();
            return (level.armory() != null || !laser)
                    && chips.length() == level.chips().size() && chips.chars().allMatch(value -> value == '0' || value == '1')
                    && sentries.length() == sentryCount && sentries.chars().allMatch(value -> value >= '0' && value <= '2');
        }

        String levelName() {
            return LEVELS.get(levelNumber - 1).name();
        }

        boolean bossArena() {
            return LEVELS.get(levelNumber - 1) == Level.ANTENNA_ROOST;
        }
    }

    private int levelIndex;
    private boolean[] collected;
    private int[] dropStartedAt;
    private final List<Cue> feedback = new ArrayList<>();
    private boolean completionPending;
    boolean practice;
    int practiceTicks;
    boolean controllerHints;
    Screen screen = Screen.TITLE;
    IntroScene introScene = IntroScene.TUNING;
    DragonScene dragonScene = DragonScene.TRANSMISSION;
    EndingScene endingScene = EndingScene.SIGN_OFF;
    int sceneTick;
    int knockoutTick;
    Hit lastHit;
    int hitNoticeUntil;
    double x;
    double feet;
    double previousX;
    double previousFeet;
    double animationDistance;
    int facing;
    int tick;
    int lives = 3;
    int chipCount;
    int score;
    int invincible;
    int landingTicks;
    boolean walking;
    boolean grounded;
    Ladder ladder;
    LaserCombat combat;
    DragonFight dragon;
    private int jumpBuffer;
    private int coyoteTime;
    private boolean waitForClimbRelease;
    private double runSpeed;
    private double fallSpeed;
    private Platform riding;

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

    void beginIntro() {
        practice = false;
        introScene = IntroScene.TUNING;
        sceneTick = 0;
        screen = Screen.INTRO;
    }

    void returnToTitle() {
        practice = false;
        sceneTick = 0;
        screen = Screen.TITLE;
    }

    void advanceIntro() {
        sceneTick = 0;
        switch (introScene) {
            case TUNING -> introScene = IntroScene.PORTAL;
            case PORTAL -> introScene = IntroScene.ON_AIR;
            case ON_AIR -> start();
        }
    }

    void advanceDragonTeaser() {
        sceneTick = 0;
        switch (dragonScene) {
            case TRANSMISSION -> dragonScene = DragonScene.REVEAL;
            case REVEAL -> dragonScene = DragonScene.BRIDGE;
            case BRIDGE -> finishLevel();
        }
    }

    void finishLevel() {
        sceneTick = 0;
        screen = levelIndex + 1 < LEVELS.size() ? Screen.LEVEL_CLEAR : Screen.CLEARED;
    }

    void advanceEnding() {
        switch (endingScene) {
            case SIGN_OFF -> {
                endingScene = EndingScene.BACK_HOME;
                sceneTick = 0;
            }
            case BACK_HOME -> finishEnding();
        }
    }

    void finishEnding() {
        screen = Screen.CLEARED;
    }

    void start() {
        practice = false;
        levelIndex = 0;
        score = 0;
        lives = 3;
        resetLevel();
        beginLevelTitle();
    }

    Checkpoint checkpoint() {
        StringBuilder chips = new StringBuilder(collected.length);
        for (boolean chip : collected) {
            chips.append(chip ? '1' : '0');
        }
        StringBuilder sentries = new StringBuilder();
        if (combat != null) {
            for (LaserCombat.Sentry sentry : combat.sentries) {
                sentries.append(sentry.health);
            }
        }
        return new Checkpoint(levelNumber(), lives, score, combat != null && combat.armed,
                chips.toString(), sentries.toString());
    }

    void load(Checkpoint checkpoint) {
        practice = false;
        levelIndex = checkpoint.levelNumber() - 1;
        score = checkpoint.score();
        lives = checkpoint.lives();
        resetLevel();
        for (int i = 0; i < collected.length; i++) {
            collected[i] = checkpoint.chips().charAt(i) == '1';
            if (collected[i]) {
                chipCount++;
            }
        }
        if (combat != null) {
            combat.armed = checkpoint.laser();
            for (int i = 0; i < combat.sentries.size(); i++) {
                combat.sentries.get(i).health = checkpoint.sentries().charAt(i) - '0';
            }
        }
        beginLevelTitle();
    }

    void startPractice(int levelNumber) {
        Level level = Station.at(levelNumber).level();
        String sentries = level.armory() == null ? "" : "2".repeat(level.armory().sentries().size());
        load(new Checkpoint(levelNumber, 3, 0, levelNumber > 6 && level.armory() != null,
                "0".repeat(level.chips().size()), sentries));
        practice = true;
        practiceTicks = 0;
    }

    boolean takeCompletion() {
        boolean pending = completionPending;
        completionPending = false;
        return pending;
    }

    void continueToNextLevel() {
        if (screen == Screen.LEVEL_CLEAR && !practice) {
            boolean carryLaser = combat != null && combat.armed;
            levelIndex++;
            resetLevel();
            if (combat != null) {
                combat.armed = carryLaser;
            }
            beginLevelTitle();
        }
    }

    private void beginLevelTitle() {
        sceneTick = 0;
        screen = Screen.LEVEL_TITLE;
    }

    void dismissLevelTitle() {
        if (screen == Screen.LEVEL_TITLE) {
            screen = Screen.PLAYING;
        }
    }

    boolean canPullBridgeSwitch() {
        return dragon != null && screen == Screen.PLAYING && grounded && feet == DragonFight.FLOOR
                && Math.abs(x - DragonFight.SWITCH_X) <= 9;
    }

    void pullBridgeSwitch() {
        if (canPullBridgeSwitch()) {
            score += 1_000;
            completionPending = true;
            sceneTick = 0;
            screen = Screen.BRIDGE_COLLAPSE;
        }
    }

    private void resetLevel() {
        completionPending = false;
        lastHit = null;
        hitNoticeUntil = 0;
        collected = new boolean[level().chips().size()];
        dropStartedAt = new int[level().platforms().size()];
        combat = level().armory() == null ? null : new LaserCombat(level().armory());
        dragon = level() == Level.ANTENNA_ROOST ? new DragonFight() : null;
        chipCount = 0;
        tick = 0;
        knockoutTick = 0;
        invincible = 0;
        respawn();
    }

    void pause() {
        if (screen == Screen.PLAYING) {
            jumpBuffer = 0;
            previousX = x;
            previousFeet = feet;
            screen = Screen.PAUSED;
        }
    }

    void resume() {
        if (screen == Screen.PAUSED) {
            screen = Screen.PLAYING;
        }
    }

    void step(Input input) {
        if (screen == Screen.TITLE || screen == Screen.INTRO) {
            sceneTick++;
            if (screen == Screen.INTRO && sceneTick >= CUTSCENE_PANEL_TICKS) {
                advanceIntro();
            }
            return;
        }
        if (screen == Screen.DRAGON_TEASER) {
            if (++sceneTick >= CUTSCENE_PANEL_TICKS) {
                advanceDragonTeaser();
            }
            return;
        }
        if (screen == Screen.LEVEL_TITLE) {
            if (++sceneTick >= LEVEL_TITLE_TICKS) {
                dismissLevelTitle();
            }
            return;
        }
        if (screen == Screen.LEVEL_CLEAR) {
            sceneTick = Math.min(sceneTick + 1, GameFeedback.LIFETIME);
            return;
        }
        if (screen == Screen.BRIDGE_COLLAPSE) {
            if (++sceneTick == DragonFight.COLLAPSE_TICKS) {
                endingScene = EndingScene.SIGN_OFF;
                sceneTick = 0;
                screen = Screen.ENDING;
            }
            return;
        }
        if (screen == Screen.ENDING) {
            if (++sceneTick >= CUTSCENE_PANEL_TICKS) {
                advanceEnding();
            }
            return;
        }
        if (screen == Screen.DYING) {
            if (++knockoutTick == KNOCKOUT_TICKS) {
                finishKnockout();
            }
            return;
        }
        if (screen != Screen.PLAYING) {
            return;
        }
        previousX = x;
        previousFeet = feet;
        tick++;
        if (practice) practiceTicks++;
        feedback.removeIf(cue -> tick - cue.tick() >= GameFeedback.LIFETIME);
        if (invincible > 0) {
            invincible--;
        }
        if (landingTicks > 0) {
            landingTicks--;
        }
        if (input.jumpPressed) {
            jumpBuffer = JUMP_BUFFER_TICKS;
        }

        if (input.vertical == 0) {
            waitForClimbRelease = false;
        }
        if (ladder != null && (jumpBuffer > 0 || (input.horizontal != 0 && input.vertical == 0))) {
            ladder = null;
            // Holding Up while jumping away should not immediately catch the same ladder.
            waitForClimbRelease = input.vertical != 0;
            if (jumpBuffer > 0) {
                startJump();
            }
        } else if (ladder == null && !waitForClimbRelease && input.vertical != 0 && jumpBuffer == 0
                && (grounded || input.horizontal == 0)) {
            attachToLadder(input.vertical);
        }
        if (ladder != null) {
            climb(input.vertical);
        } else {
            move(input.horizontal, input.jumpHeld);
        }
        if (jumpBuffer > 0) {
            jumpBuffer--;
        }

        if (feet > HEIGHT) {
            loseLife(Hit.FALL);
            return;
        }

        Level level = level();
        for (int i = 0; i < level.chips().size(); i++) {
            Chip chip = level.chips().get(i);
            if (!collected[i] && touches(chip.x(), chip.y() - 4, chip.y() + 4, 4)) {
                collected[i] = true;
                chipCount++;
                score += 100;
                addFeedback(chipCount == level.chips().size() ? Kind.SIGNAL : Kind.CHIP, chip.x(), chip.y());
            }
        }

        if (combat != null) {
            Hit hit = combat.step(this, input.fire);
            if (hit != null) {
                loseLife(hit);
                return;
            }
        }
        if (dragon != null) {
            Hit hit = dragon.step(this);
            if (hit != null) {
                loseLife(hit);
                return;
            }
        }

        if (invincible == 0) {
            for (Sweeper sweeper : level.sweepers()) {
                if (touchesDeckHazard(sweeper.x(tick), sweeper.y(), 8, 6)) {
                    loseLife(Hit.PATROL);
                    return;
                }
            }
            for (Vent vent : level.vents()) {
                if (vent.phase(tick) == Vent.Phase.ACTIVE
                        && touchesDeckHazard(vent.x(), vent.y(), Vent.STEAM_HEIGHT, Vent.HALF_WIDTH)) {
                    loseLife(Hit.STEAM);
                    return;
                }
            }
            for (Spikes spikes : level.spikes()) {
                double halfWidth = (spikes.right() - spikes.left()) / 2.0;
                if (touchesDeckHazard(spikes.left() + halfWidth, spikes.y(), Spikes.HEIGHT, halfWidth)) {
                    loseLife(Hit.SPIKES);
                    return;
                }
            }
            for (Crusher crusher : level.crushers()) {
                if (feet <= crusher.floor()
                        && touches(crusher.x(), crusher.top(), crusher.bottom(tick), Crusher.HALF_WIDTH)) {
                    loseLife(Hit.CRUSHER);
                    return;
                }
            }
            for (EmberDrop ember : level.embers()) {
                if (touchesEmber(ember)) {
                    loseLife(Hit.EMBER);
                    return;
                }
            }
        }

        if (dragon == null && chipCount == level.chips().size() && grounded
                && feet == level.exitY() && Math.abs(x - level.exitX()) <= 7) {
            score += 500;
            completionPending = true;
            addFeedback(Kind.CLEAR, x, feet);
            if (level == Level.EMBER_RELAY && !practice) {
                dragonScene = DragonScene.TRANSMISSION;
                sceneTick = 0;
                screen = Screen.DRAGON_TEASER;
            } else {
                finishLevel();
            }
        }
    }

    boolean hasChip(int index) {
        return collected[index];
    }

    void addFeedback(Kind kind, double x, double y) {
        feedback.add(new Cue(kind, x, y, tick));
    }

    List<Cue> feedback() {
        return feedback;
    }

    boolean isFalling() {
        return fallSpeed > 0;
    }

    int collapseAge(int index) {
        int elapsed = tick - dropStartedAt[index];
        return dropStartedAt[index] == 0 || elapsed >= level().platforms().get(index).dropDelay() + PLATFORM_REBUILD_TICKS
                ? -1 : elapsed;
    }

    private void attachToLadder(int direction) {
        for (Ladder candidate : level().ladders()) {
            int entryY = direction < 0 ? candidate.bottom() : candidate.top();
            boolean inReach = Math.abs(x - candidate.x()) <= LADDER_REACH;
            boolean atEntry = grounded ? feet == entryY : candidate.top() < feet && feet < candidate.bottom();
            if (inReach && atEntry) {
                ladder = candidate;
                riding = null;
                x = ladder.x();
                runSpeed = 0;
                fallSpeed = 0;
                coyoteTime = 0;
                landingTicks = 0;
                animationDistance = 0;
                grounded = false;
                return;
            }
        }
    }

    private void climb(int direction) {
        walking = false;
        feet = Math.clamp(feet + direction * CLIMB_SPEED, ladder.top(), ladder.bottom());
        animationDistance += Math.abs(feet - previousFeet);
        if (feet == ladder.top() || feet == ladder.bottom()) {
            grounded = true;
            fallSpeed = 0;
            ladder = null;
        }
    }

    private void startJump() {
        addFeedback(Kind.JUMP, x, feet);
        fallSpeed = -JUMP_SPEED;
        jumpBuffer = 0;
        coyoteTime = 0;
        landingTicks = 0;
    }

    private void move(int horizontal, boolean jumpHeld) {
        if (riding != null) {
            x += riding.travelAt(tick) - riding.travelAt(tick - 1);
            riding = null;
        }
        double carriedX = x;
        double target = horizontal * RUN_SPEED;
        double groundAcceleration = horizontal == 0 ? GROUND_BRAKE : GROUND_ACCELERATION;
        double acceleration = grounded ? groundAcceleration : AIR_ACCELERATION;
        runSpeed += Math.clamp(target - runSpeed, -acceleration, acceleration);
        x = Math.clamp(x + runSpeed, 9.0, WIDTH - 9.0);
        double distance = Math.abs(x - carriedX);
        walking = distance > 0.01;
        if (walking) {
            facing = runSpeed < 0 ? -1 : 1;
        }

        if (grounded) {
            // Give a jump pressed just after walking off a ledge a few ticks of grace.
            coyoteTime = COYOTE_TICKS;
        }
        if (jumpBuffer > 0 && coyoteTime > 0) {
            startJump();
        } else if (!grounded && coyoteTime > 0) {
            coyoteTime--;
        }
        if (!jumpHeld && fallSpeed < -RELEASED_JUMP_SPEED) {
            fallSpeed = -RELEASED_JUMP_SPEED;
        }

        double nextFeet = feet + fallSpeed;
        grounded = false;
        if (fallSpeed >= 0) {
            // Check from top to bottom so a fall lands on the first deck it crosses.
            List<Platform> platforms = level().platforms();
            for (int i = platforms.size() - 1; i >= 0; i--) {
                Platform platform = platforms.get(i);
                if (feet > platform.y() || nextFeet < platform.y() || !platform.supports(x, HALF_WIDTH, tick)) {
                    continue;
                }
                int age = collapseAge(i);
                if (age >= platform.dropDelay()) {
                    continue;
                }
                if (platform.canDrop() && age < 0) {
                    dropStartedAt[i] = tick;
                }
                feet = platform.y();
                if (fallSpeed > 1.0) {
                    landingTicks = 4;
                    animationDistance = 0;
                    addFeedback(Kind.LAND, x, feet);
                }
                fallSpeed = 0;
                grounded = true;
                if (platform.shuttle() != null) {
                    riding = platform;
                }
                animationDistance += distance;
                return;
            }
        }
        feet = nextFeet;
        fallSpeed += isFalling() ? FALL_GRAVITY : RISE_GRAVITY;
    }

    boolean touches(double center, double top, double bottom, double halfWidth) {
        return Math.abs(x - center) < HALF_WIDTH + halfWidth && feet > top && feet - PLAYER_HEIGHT < bottom;
    }

    boolean touchesDeckHazard(double center, int deckY, int height, double halfWidth) {
        return feet <= deckY && touches(center, deckY - height, deckY, halfWidth);
    }

    private boolean touchesEmber(EmberDrop ember) {
        return switch (ember.phase(tick)) {
            case FALLING -> {
                int y = ember.fallingY(tick);
                yield feet <= ember.floor() && touches(ember.x(), y - EmberDrop.RADIUS,
                        y + EmberDrop.RADIUS, EmberDrop.RADIUS);
            }
            case BURNING -> touchesDeckHazard(ember.x(), ember.floor(), EmberDrop.BURN_HEIGHT, EmberDrop.BURN_HALF_WIDTH);
            case IDLE, WARNING -> false;
        };
    }

    private void loseLife(Hit hit) {
        addFeedback(Kind.KNOCKOUT, x, feet);
        lastHit = hit;
        lives--;
        knockoutTick = 0;
        screen = Screen.DYING;
    }

    private void finishKnockout() {
        if (lives == 0) {
            screen = Screen.GAME_OVER;
        } else {
            if (dragon != null) {
                dragon = new DragonFight();
                tick = 0;
            }
            respawn();
            hitNoticeUntil = tick + 90;
            invincible = dragon == null ? 78 : 0;
            screen = Screen.PLAYING;
        }
    }

    private void respawn() {
        feedback.clear();
        Arrays.fill(dropStartedAt, 0);
        if (combat != null) {
            combat.clearFire(tick);
        }
        x = level().spawnX();
        feet = level().platforms().getFirst().y();
        previousX = x;
        previousFeet = feet;
        facing = 1;
        ladder = null;
        riding = null;
        runSpeed = 0;
        fallSpeed = 0;
        jumpBuffer = 0;
        coyoteTime = 0;
        waitForClimbRelease = false;
        landingTicks = 0;
        animationDistance = 0;
        grounded = true;
        walking = false;
    }
}
