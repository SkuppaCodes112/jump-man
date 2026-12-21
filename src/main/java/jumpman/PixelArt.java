package jumpman;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.IdentityHashMap;
import java.util.Map;
import jumpman.GameData.Control;
import jumpman.Level.Chip;
import jumpman.Level.Crusher;
import jumpman.Level.EmberDrop;
import jumpman.Level.Ladder;
import jumpman.Level.Platform;
import jumpman.Level.Spikes;
import jumpman.Level.Sweeper;
import jumpman.Level.Vent;

final class PixelArt {
    static final Color BLACK = Color.BLACK;
    static final Color WHITE = Color.WHITE;
    static final Color BRIGHT = new Color(200, 200, 200);
    static final Color MID = new Color(115, 115, 115);
    static final Color DIM = new Color(50, 50, 50);
    static final Color SHADOW = new Color(25, 25, 25);
    private static final Map<Level, BufferedImage> STAGES = new IdentityHashMap<>();
    private static final int KNOCKOUT_FADE_START = 19;
    private static final int KNOCKOUT_BLACK_AT = Game.KNOCKOUT_TICKS - 8;

    private static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789/-.!?%";
    // Each hex pair encodes one row of a five-pixel-wide character.
    private static final int[][] FONT = decodeFont(
        "0E11111F111111", "1E11111E11111E", "0F10101010100F", "1E11111111111E",
        "1F10101E10101F", "1F10101E101010", "0F10101711110F", "1111111F111111",
        "0E04040404040E", "0702020212120C", "11121418141211", "1010101010101F",
        "111B1515111111", "11191513111111", "0E11111111110E", "1E11111E101010",
        "0E11111115120D", "1E11111E141211", "0F10100E01011E", "1F040404040404",
        "1111111111110E", "11111111110A04", "11111115151B11", "11110A040A1111",
        "11110A04040404", "1F01020408101F", "0E11131519110E", "040C040404040E",
        "0E11010204081F", "1E01010601011E", "02060A121F0202", "1F10101E01011E",
        "0610101E11110E", "1F010204080808", "0E11110E11110E", "0E11110F01010C",
        "01010204081010", "0000001F000000", "00000000000C0C", "0E0E0E04040004",
        "0E110102040004", "191A0204080B13"
    );

    private static final String[] HEART = {".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."};

    private PixelArt() {}

    static void draw(Graphics2D g, Game game, double progress, GameData data) {
        if (game.screen == Game.Screen.TITLE) {
            Cinema.drawTitle(g, data.reducedMotion() ? 0 : game.sceneTick);
            return;
        }
        double sceneTime = Math.max(0, game.sceneTick - 1 + progress);
        if (game.screen == Game.Screen.INTRO) {
            Cinema.drawIntro(g, game.introScene, game.sceneTick, sceneTime, game.controllerHints);
            return;
        }
        if (game.screen == Game.Screen.DRAGON_TEASER) {
            Cinema.drawDragonTeaser(g, game.dragonScene, game.sceneTick, sceneTime, game.controllerHints);
            return;
        }
        if (game.screen == Game.Screen.ENDING) {
            Cinema.drawEnding(g, game.endingScene, game.sceneTick, sceneTime, game.controllerHints);
            return;
        }
        if (game.screen == Game.Screen.CLEARED) {
            Cinema.drawHomeBackdrop(g);
            drawCard(g, "HOME SIGNAL FOUND", "GAME CLEAR", 2,
                    "FINAL SCORE " + score(game), "NEXT TIME - A PLAYLIST.",
                    exitAction(game));
            return;
        }
        Level level = game.level();
        BufferedImage stage = STAGES.computeIfAbsent(level, PixelArt::createStage);
        if (game.screen == Game.Screen.LEVEL_TITLE) {
            drawLevelTitle(g, game, stage);
            return;
        }
        g.drawImage(stage, 0, 0, null);

        Graphics2D playfield = (Graphics2D) g.create();
        playfield.clipRect(0, 29, Game.WIDTH, 170);
        boolean motion = !data.reducedMotion();
        double renderTick = Math.max(0, game.tick - 1 + progress);
        if (level == Level.SIGNAL_TOWER) {
            drawTowerSignals(playfield, game.chipCount, motion ? game.tick : 0);
        }
        StageSignals.draw(playfield, game, motion);
        for (int i = 0; i < level.platforms().size(); i++) {
            Platform platform = level.platforms().get(i);
            if (platform.canDrop()) {
                drawFallingPlatform(playfield, platform, game.collapseAge(i));
            } else if (platform.shuttle() != null) {
                drawShuttle(playfield, platform, renderTick);
            }
        }
        for (Vent vent : level.vents()) {
            drawVent(playfield, vent, game.tick);
        }
        for (Crusher crusher : level.crushers()) {
            drawCrusher(playfield, crusher, game.tick);
        }
        for (EmberDrop ember : level.embers()) {
            drawEmber(playfield, ember, game.tick);
        }
        if (game.dragon == null) {
            drawAntenna(playfield, level, game.chipCount);
        } else {
            DragonArenaArt.draw(playfield, game, renderTick);
        }

        for (int i = 0; i < level.chips().size(); i++) {
            Chip chip = level.chips().get(i);
            if (!game.hasChip(i)) {
                int bounce = motion ? (game.tick / 12 + i) % 4 : 0;
                drawChip(playfield, chip.x(), chip.y() - Math.min(bounce, 4 - bounce), WHITE);
            }
        }
        for (Sweeper sweeper : level.sweepers()) {
            drawSweeper(playfield, sweeper, renderTick);
        }
        if (game.combat != null) {
            drawCombat(playfield, game.combat, game.tick, progress);
        }
        if (motion) {
            GameFeedback.draw(playfield, game.feedback(), game.tick, progress);
        }
        if (game.screen == Game.Screen.DYING) {
            SkuppsArt.drawKnockout(playfield, game, motion);
        } else if (!motion || game.invincible == 0 || game.invincible % 12 < 7) {
            SkuppsArt.drawRunner(playfield, game, progress, motion);
        }
        playfield.dispose();
        drawHud(g, game, data);

        switch (game.screen) {
            case DYING -> {
                drawKnockoutFade(g, game.knockoutTick);
                if (game.lastHit != null) centered(g, game.lastHit.label, 207, 1, WHITE);
            }
            case LEVEL_CLEAR -> {
                if (game.practice) {
                    drawCard(g, Station.at(game.levelNumber()).frequency(), "STATION CLEAR", 2,
                            "PRACTICE SCORE " + score(game), "", exitAction(game));
                    break;
                }
                Level next = game.nextLevel();
                String hint = "SCORE " + score(game);
                if (next == Level.ANTENNA_ROOST) {
                    hint = "GET PAST HIM / ENTER AT THE SWITCH";
                } else if (next.platforms().stream().anyMatch(platform -> platform.shuttle() != null)) {
                    hint = "RIDE THE SHUTTLE PLATFORMS";
                } else if (!next.embers().isEmpty()) {
                    hint = "WATCH FOR FALLING EMBERS";
                } else if (!next.crushers().isEmpty()) {
                    hint = "WAIT FOR CRUSHERS TO RISE";
                } else if (next.armory() != null) {
                    hint = "GRAB THE LASER / FIRE " + keyName(data, Control.FIRE);
                } else if (!next.spikes().isEmpty()) {
                    hint = "CRACKED DECKS DROP / JUMP SPIKES";
                } else if (!next.vents().isEmpty()) {
                    hint = "WAIT FOR THE STEAM TO STOP";
                }
                if (motion && game.sceneTick < GameFeedback.LIFETIME) {
                    int radius = 12 + 5 * game.sceneTick;
                    Graphics2D pulse = (Graphics2D) g.create();
                    pulse.clipRect(0, 29, Game.WIDTH, 170);
                    pulse.setColor(game.sceneTick < 14 ? MID : DIM);
                    pulse.drawOval(level.exitX() - radius, level.exitY() - radius / 2, radius * 2, radius);
                    pulse.dispose();
                }
                String heading = level == Level.SIGNAL_TOWER ? "13.7 FM / SIGNAL LOCKED" : level.name();
                drawCard(g, heading, "LEVEL CLEAR", 2, "NEXT - " + next.name(), hint,
                        game.controllerHints ? "A TO CONTINUE" : "ENTER TO CONTINUE");
            }
            case GAME_OVER -> drawCard(g, "SIGNAL LOST", "GAME OVER", 3,
                    "FINAL SCORE " + score(game), game.lastHit == null ? "" : game.lastHit.label, exitAction(game));
            case TITLE, INTRO, LEVEL_TITLE, DRAGON_TEASER, PLAYING, PAUSED, BRIDGE_COLLAPSE, ENDING, CLEARED -> { }
        }
    }

    private static String exitAction(Game game) {
        return (game.controllerHints ? "A" : "ENTER") + (game.practice ? " FOR FREQUENCY MAP" : " FOR MAIN MENU");
    }

    private static void drawLevelTitle(Graphics2D g, Game game, BufferedImage stage) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        Graphics2D backdrop = (Graphics2D) g.create();
        backdrop.setComposite(AlphaComposite.SrcOver.derive(0.28f));
        backdrop.drawImage(stage, 0, 0, null);
        backdrop.dispose();

        fill(g, SHADOW, 25, 72, 275, 84);
        fill(g, BLACK, 21, 68, 274, 84);
        g.setColor(MID);
        g.drawRect(21, 68, 273, 83);
        g.setColor(WHITE);
        g.drawLine(21, 68, 42, 68);
        g.drawLine(21, 68, 21, 80);
        g.drawLine(294, 151, 273, 151);
        g.drawLine(294, 151, 294, 139);

        int number = game.levelNumber();
        String levelNumber = game.dragon != null ? "BOSS" : "LEVEL " + (number < 10 ? "0" : "") + number;
        centered(g, levelNumber, 83, 1, BRIGHT);
        centered(g, game.level().name(), 102, 3, MID);
        centered(g, game.level().name(), 100, 3, WHITE);
        int width = Math.min(114, game.sceneTick * 9);
        fill(g, MID, (Game.WIDTH - width) / 2, 135, width, 1);
        int curtain = Math.max(0, 31 - game.sceneTick * 4);
        fill(g, BLACK, 28, 79, 263, curtain);
        fill(g, BLACK, 28, 142 - curtain, 263, curtain);
        centered(g, game.controllerHints ? "A START   B SKIP" : "ENTER / SPACE SKIP", 203, 1, BRIGHT);
    }

    private static void drawKnockoutFade(Graphics2D g, int tick) {
        float darkness = Math.clamp((float) (tick - KNOCKOUT_FADE_START)
                / (KNOCKOUT_BLACK_AT - KNOCKOUT_FADE_START), 0.0f, 1.0f);
        if (darkness > 0) {
            Graphics2D fade = (Graphics2D) g.create();
            fade.setComposite(AlphaComposite.SrcOver.derive(darkness));
            fill(fade, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
            fade.dispose();
        }
    }

    private static BufferedImage createStage(Level level) {
        BufferedImage stage = new BufferedImage(Game.WIDTH, Game.HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = stage.createGraphics();
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        drawBackdrop(g, level);
        for (Ladder ladder : level.ladders()) {
            fill(g, MID, ladder.x() - 5, ladder.top(), 1, ladder.bottom() - ladder.top());
            fill(g, MID, ladder.x() + 5, ladder.top(), 1, ladder.bottom() - ladder.top());
            for (int y = ladder.top() + 5; y < ladder.bottom(); y += 5) {
                fill(g, BRIGHT, ladder.x() - 4, y, 9, 1);
            }
        }
        for (Platform platform : level.platforms()) {
            if (platform.shuttle() != null) {
                drawShuttleRail(g, platform);
            } else if (!platform.canDrop() && platform != Level.ROOST_BRIDGE) {
                drawPlatform(g, platform, platform.y());
            }
        }
        for (Spikes spikes : level.spikes()) {
            drawSpikes(g, spikes);
        }
        g.dispose();
        return stage;
    }

    private static void drawBackdrop(Graphics2D g, Level level) {
        g.setColor(SHADOW);
        for (int x = 20; x < Game.WIDTH; x += 16) {
            for (int y = 39; y < 193; y += 8) {
                g.fillRect(x, y, 1, 1);
            }
        }
        if (level == Level.RELAY_WORKS) {
            drawRelayBanks(g);
        } else if (level == Level.STEAM_SHAFT) {
            drawSteamPipes(g);
        } else if (level == Level.STATIC_YARD) {
            drawSwitchyard(g);
        } else if (level == Level.ECHO_CORE) {
            drawEchoCore(g);
        } else if (level == Level.DEAD_AIR) {
            drawDeadAir(g);
        } else if (level == Level.SIGNAL_PRESS) {
            drawSignalPress(g);
        } else if (level == Level.EMBER_RELAY) {
            drawEmberRelay(g);
        } else if (level == Level.CARRIER_BAY) {
            drawCarrierBay(g);
        } else if (level == Level.ANTENNA_KEEP) {
            drawAntennaKeep(g);
        } else if (level == Level.ANTENNA_ROOST) {
            DragonArenaArt.drawBackdrop(g);
        } else {
            drawTowerBeams(g);
        }
        g.setColor(DIM);
        g.drawRect(5, 33, 309, 162);
        for (Platform platform : level.platforms()) {
            int y = platform.y();
            g.drawLine(5, y, 8, y);
            g.drawLine(311, y, 314, y);
        }
    }

    private static void drawTowerBeams(Graphics2D g) {
        for (int x : new int[]{25, 99, 174, 245}) {
            g.setColor(SHADOW);
            g.fillRoundRect(x, 38, 42, 149, 10, 10);
            fill(g, BLACK, x + 3, 43, 36, 140);
            g.setColor(SHADOW);
            g.drawOval(x + 7, 42, 28, 28);
            g.drawOval(x + 10, 45, 22, 22);
            g.drawLine(x + 21, 70, x + 21, 176);
            g.drawLine(x + 33, 75, x + 33, 174);
            for (int y = 74; y < 178; y += 13) {
                g.drawLine(x + 8, y, x + 31, y);
                fill(g, DIM, x + 6, y, 2, 1);
            }
        }
        g.setColor(DIM);
        for (int wire = 0; wire < 3; wire++) {
            int y = 72 + wire * 40;
            g.drawPolyline(new int[]{10, 77, 89, 152, 162, 225, 233, 309},
                    new int[]{y, y, y + 11, y + 11, y + 2, y + 2, y + 9, y + 9}, 8);
        }
    }

    private static void drawTowerSignals(Graphics2D g, int chips, int tick) {
        int[] panels = {80, 153, 226};
        for (int i = 0; i < panels.length; i++) {
            int x = panels[i];
            fill(g, DIM, x - 1, 45, 11, 12);
            fill(g, SHADOW, x, 46, 9, 10);
            if (i < chips) {
                int phase = (tick / 6 + i) % 4;
                for (int bar = 0; bar < 3; bar++) {
                    int height = 2 + (phase + bar * 2) % 4;
                    fill(g, MID, x + 1 + 3 * bar, 54 - height, 1, height);
                }
            }
        }
    }

    private static void drawRelayBanks(Graphics2D g) {
        g.drawRect(20, 42, 279, 146);
        g.drawLine(20, 45, 299, 45);
        for (int x : new int[]{31, 94, 155, 215, 272}) {
            g.drawRect(x, 48, 16, 136);
            for (int y = 50; y < 176; y += 18) {
                g.drawRect(x + 3, y, 10, 7);
                g.drawLine(x + 5, y + 2, x + 11, y + 2);
                g.drawLine(x + 5, y + 5, x + 8, y + 5);
            }
        }
    }

    private static void drawSteamPipes(Graphics2D g) {
        for (int y : new int[]{45, 93, 164}) {
            g.drawRect(16, y, 287, 6);
        }
        for (int x : new int[]{37, 114, 198, 288}) {
            g.drawRect(x, 36, 7, 156);
            for (int y : new int[]{45, 93, 164}) {
                g.drawRect(x - 2, y - 2, 11, 10);
                g.drawLine(x, y + 3, x + 7, y + 3);
            }
        }
    }

    private static void drawSwitchyard(Graphics2D g) {
        for (int x : new int[]{24, 81, 146, 205, 279}) {
            g.drawRect(x, 38, 12, 151);
            for (int y = 44; y < 186; y += 14) {
                g.drawLine(x - 5, y, x + 17, y);
                g.drawLine(x + 2, y + 3, x + 10, y + 3);
            }
        }
        g.drawLine(18, 54, 300, 54);
        g.drawLine(18, 84, 300, 84);
    }

    private static void drawEchoCore(Graphics2D g) {
        for (int radius = 18; radius <= 72; radius += 18) {
            g.drawOval(160 - radius, 111 - radius, radius * 2, radius * 2);
        }
        g.drawLine(20, 111, 300, 111);
        g.drawLine(160, 38, 160, 187);
        g.drawRect(20, 39, 279, 146);
    }

    private static void drawDeadAir(Graphics2D g) {
        for (int x : new int[]{36, 124, 212}) {
            g.drawRect(x, 37, 71, 151);
            for (int y : new int[]{52, 91, 130, 169}) {
                g.drawRoundRect(x + 5, y - 10, 61, 20, 4, 4);
                g.drawPolyline(new int[]{x + 10, x + 23, x + 30, x + 39, x + 47, x + 61},
                        new int[]{y, y, y - 5, y + 5, y, y}, 6);
            }
        }
    }

    private static void drawSignalPress(Graphics2D g) {
        for (int x : new int[]{30, 106, 182, 258}) {
            g.drawRect(x, 41, 31, 145);
            g.drawLine(x + 5, 42, x + 5, 184);
            g.drawLine(x + 26, 42, x + 26, 184);
            for (int y = 49; y < 181; y += 14) {
                g.drawLine(x + 7, y, x + 24, y);
                g.drawLine(x + 7, y, x + 24, y + 9);
            }
        }
    }

    private static void drawEmberRelay(Graphics2D g) {
        for (int x : new int[]{30, 122, 214}) {
            g.drawRect(x, 38, 72, 152);
            for (int y = 44; y < 172; y += 38) {
                g.drawRoundRect(x + 7, y, 58, 24, 16, 16);
                for (int slat = x + 17; slat < x + 60; slat += 8) {
                    g.drawLine(slat, y + 5, slat, y + 18);
                }
            }
        }
    }

    private static void drawCarrierBay(Graphics2D g) {
        for (int x : new int[]{43, 119, 195, 271}) {
            g.drawRect(x - 10, 40, 20, 148);
            for (int y = 42; y < 172; y += 14) {
                g.drawLine(x - 9, y, x + 9, y + 13);
                g.drawLine(x + 9, y, x - 9, y + 13);
            }
        }
        g.drawOval(118, 72, 84, 84);
        g.drawOval(129, 83, 62, 62);
    }

    private static void drawAntennaKeep(Graphics2D g) {
        for (int x : new int[]{43, 119, 195, 271}) {
            g.drawRect(x - 13, 47, 26, 141);
            g.drawLine(x, 35, x, 190);
            for (int y = 52; y < 184; y += 14) {
                g.drawLine(x - 12, y + 6, x, y);
                g.drawLine(x, y, x + 12, y + 6);
            }
        }
    }

    private static void drawHud(Graphics2D g, Game game, GameData data) {
        String stage = game.dragon != null ? "BOSS" : "%02d".formatted(game.levelNumber());
        text(g, stage + " / " + game.level().name(), 12, 10, 1, WHITE);
        if (game.dragon == null) {
            drawChip(g, 209, 13, WHITE);
            text(g, game.chipCount + "/" + game.level().chips().size(), 218, 10, 1, WHITE);
        } else {
            text(g, "KILOHERTZ", 186, 10, 1, BRIGHT);
        }
        for (int i = 0; i < 3; i++) {
            sprite(g, HEART, 274 + i * 10, 10, game.lives > i ? WHITE : DIM, false, 1);
        }
        fill(g, DIM, 0, 28, Game.WIDTH, 1);
        fill(g, DIM, 0, 199, Game.WIDTH, 1);
        text(g, "SCORE " + score(game), 12, 208, 1, BRIGHT);
        if (game.screen == Game.Screen.PLAYING) {
            String hint = actionHint(game, data);
            text(g, hint, 308 - 6 * hint.length(), 208, 1, WHITE);
        }
    }

    private static String actionHint(Game game, GameData data) {
        if (game.canPullBridgeSwitch()) return game.controllerHints ? "Y PULL SWITCH" : "ENTER PULL SWITCH";
        if (game.lastHit != null && game.tick < game.hitNoticeUntil) return game.lastHit.label;
        if (game.dragon != null) {
            return switch (game.dragon.phase(game.tick)) {
                case BREATH_TELL -> "FLAME INCOMING";
                case LEAP_TELL -> "WATCH FOR THE LEAP";
                case RECOVERY -> "WATCH THE LANDING WAVE";
                case WATCHING -> game.tick < 45 ? "GET PAST KILOHERTZ" : "";
                case BREATH, LEAP -> "";
            };
        }
        if (game.dragon == null && game.chipCount == game.level().chips().size()) return "EXIT SIGNAL READY";
        if (game.level() == Level.SIGNAL_TOWER) {
            Ladder ladder = game.level().ladders().getFirst();
            if (game.ladder == ladder) return "JUMP OR MOVE OFF LADDER";
            if (game.feet >= ladder.top() && Math.abs(game.x - ladder.x()) < 23) {
                return game.controllerHints ? "CLIMB STICK UP/DOWN" : "CLIMB " + keyName(data, Control.UP) + "/" + keyName(data, Control.DOWN);
            }
            if (game.chipCount == 0 && Math.abs(game.x - game.level().chips().getFirst().x()) < 23) {
                return "COLLECT A SIGNAL CHIP";
            }
            if (game.x < 59 && game.feet == 184) {
                return game.controllerHints ? "MOVE WITH STICK OR D PAD"
                        : "MOVE " + keyName(data, Control.LEFT) + "/" + keyName(data, Control.RIGHT);
            }
            if (game.x < 128 && game.feet >= 145) {
                return "TAP / HOLD " + (game.controllerHints ? "A" : keyName(data, Control.JUMP)) + " TO JUMP";
            }
        }
        if (game.level() == Level.DEAD_AIR) {
            if (!game.combat.armed) return "PICK UP THE LASER";
            if (game.chipCount < 2) return game.controllerHints ? "FIRE X OR RT" : "FIRE " + keyName(data, Control.FIRE);
        }
        if (game.tick < 125 && game.level() != Level.SIGNAL_TOWER) return Station.at(game.levelNumber()).hint();
        return "";
    }

    private static String keyName(GameData data, Control control) {
        return GameData.keyName(data.primary(control));
    }

    private static String score(Game game) {
        String value = Integer.toString(game.score);
        return "0".repeat(Math.max(0, 5 - value.length())) + value;
    }

    private static void drawPlatform(Graphics2D g, Platform platform, int y) {
        int width = platform.right() - platform.left();
        int x = platform.left();
        fill(g, WHITE, x, y, width, 1);
        fill(g, DIM, x, y + 1, width, 5);
        fill(g, MID, x, y + 6, width, 1);
        g.setColor(BRIGHT);
        for (int bolt = x + 4; bolt < platform.right() - 4; bolt += 10) {
            g.drawLine(bolt, y + 5, bolt + 3, y + 2);
        }
    }

    private static void drawShuttleRail(Graphics2D g, Platform platform) {
        int left = (platform.left() + platform.right()) / 2;
        int right = left + platform.shuttle().distance();
        int y = platform.y() + 8;
        fill(g, DIM, left, y, right - left, 1);
        fill(g, DIM, left, y + 3, right - left, 1);
        for (int x = left; x <= right; x += 8) {
            fill(g, MID, x, y + 1, 1, 2);
        }
        fill(g, MID, left - 1, y - 2, 3, 7);
        fill(g, MID, right - 1, y - 2, 3, 7);
    }

    private static void drawShuttle(Graphics2D g, Platform platform, double tick) {
        int x = platform.left() + (int) Math.round(platform.travelAt(tick));
        int width = platform.right() - platform.left();
        int y = platform.y();
        fill(g, BLACK, x, y, width, 9);
        fill(g, WHITE, x, y, width, 2);
        fill(g, DIM, x + 1, y + 2, width - 2, 5);
        fill(g, BRIGHT, x + 2, y + 7, width - 4, 1);
        g.setColor(BRIGHT);
        g.drawPolyline(new int[]{x + 6, x + 3, x + 6}, new int[]{y + 3, y + 5, y + 6}, 3);
        g.drawPolyline(new int[]{x + width - 7, x + width - 4, x + width - 7},
                new int[]{y + 3, y + 5, y + 6}, 3);
        fill(g, MID, x + width / 2 - 3, y + 8, 7, 3);
    }

    private static void drawFallingPlatform(Graphics2D g, Platform platform, int age) {
        int y = platform.y();
        boolean dropping = age >= platform.dropDelay();
        if (dropping) {
            int elapsed = age - platform.dropDelay();
            y += 2 * elapsed + elapsed * elapsed / 8;
            for (int slot = platform.left(); slot < platform.right() - 3; slot += 7) {
                fill(g, DIM, slot, platform.y(), 3, 1);
            }
        }
        if (y >= 199) {
            return;
        }
        drawPlatform(g, platform, y);
        int center = (platform.left() + platform.right()) / 2;
        g.setColor(BLACK);
        g.drawPolyline(new int[]{center - 3, center + 1, center - 1, center + 3},
                new int[]{y, y + 2, y + 4, y + 6}, 4);
        if (age >= 0 && !dropping) {
            int shake = (age / 5) % 2;
            fill(g, BRIGHT, platform.left() + 3, y + 3, 4, 2);
            fill(g, BRIGHT, platform.right() - 7, y + 3, 4, 2);
            fill(g, MID, center - 5, y + 8 + shake, 2, 1);
            fill(g, MID, center + 4, y + 10 - shake, 1, 2);
        }
    }

    private static void drawSpikes(Graphics2D g, Spikes spikes) {
        int floor = spikes.y();
        g.setColor(WHITE);
        for (int x = spikes.left(); x < spikes.right(); x += 6) {
            int right = Math.min(x + 6, spikes.right());
            g.fillPolygon(new int[]{x, (x + right) / 2, right},
                    new int[]{floor, floor - Spikes.HEIGHT, floor}, 3);
        }
    }

    private static void drawCrusher(Graphics2D g, Crusher crusher, int tick) {
        int x = crusher.x();
        int top = crusher.top();
        int bottom = crusher.bottom(tick);
        int width = Crusher.HALF_WIDTH * 2;
        int left = x - Crusher.HALF_WIDTH;
        int warning = crusher.warningAge(tick);
        Color lamp = warning >= 0 && warning / 4 % 2 == 0 ? WHITE : MID;

        fill(g, DIM, left - 3, top, 1, crusher.floor() - top);
        fill(g, DIM, left + width + 2, top, 1, crusher.floor() - top);
        fill(g, BLACK, left, top, width, bottom - top);
        fill(g, BRIGHT, left, top, 2, bottom - top);
        fill(g, MID, left + width - 2, top, 2, bottom - top);
        for (int y = top + 5; y < bottom - 4; y += 4) {
            fill(g, DIM, left + 3, y, width - 6, 1);
        }
        fill(g, WHITE, left, bottom - 2, width, 2);
        fill(g, BRIGHT, left - 3, top - 1, width + 6, 3);
        fill(g, lamp, left - 5, top + 3, 3, 3);
        fill(g, lamp, left + width + 2, top + 3, 3, 3);
        if (bottom == crusher.floor() && crusher.bottom(tick - 4) < bottom) {
            fill(g, WHITE, left - 5, bottom - 3, 2, 1);
            fill(g, WHITE, left + width + 3, bottom - 5, 2, 1);
        }
    }

    private static void drawEmber(Graphics2D g, EmberDrop ember, int tick) {
        int x = ember.x();
        int floor = ember.floor();
        int source = ember.sourceY();
        EmberDrop.Phase phase = ember.phase(tick);
        fill(g, BLACK, x - 6, source - 5, 13, 5);
        fill(g, BRIGHT, x - 6, source - 5, 13, 1);
        fill(g, phase == EmberDrop.Phase.WARNING ? WHITE : MID, x - 3, source - 3, 7, 2);
        switch (phase) {
            case WARNING -> {
                Color cue = tick / 4 % 2 == 0 ? BRIGHT : MID;
                for (int y = source + 3; y < floor - 6; y += 5) {
                    fill(g, cue, x, y, 1, 2);
                }
                g.setColor(cue);
                g.drawPolyline(new int[]{x - 3, x, x + 3}, new int[]{floor - 5, floor - 2, floor - 5}, 3);
            }
            case FALLING -> {
                int y = ember.fallingY(tick);
                fill(g, MID, x, y - 6, 1, 4);
                fill(g, BRIGHT, x - 4, y - 2, 8, 4);
                fill(g, WHITE, x - 2, y - 3, 4, 7);
                fill(g, DIM, x - 1, y + 1, 2, 2);
            }
            case BURNING -> {
                fill(g, MID, x - EmberDrop.BURN_HALF_WIDTH, floor - 2, EmberDrop.BURN_HALF_WIDTH * 2, 2);
                for (int flame = -7; flame <= 7; flame += 5) {
                    int height = 3 + Math.floorMod(tick / 3 + flame, 3);
                    fill(g, WHITE, x + flame, floor - height, 2, height);
                }
            }
            case IDLE -> { }
        }
    }

    private static void drawAntenna(Graphics2D g, Level level, int chips) {
        int x = level.exitX();
        int y = level.exitY();
        boolean active = chips == level.chips().size();
        fill(g, BRIGHT, x - 5, y - 2, 11, 2);
        fill(g, WHITE, x, y - 12, 1, 11);
        fill(g, active ? WHITE : chips > 0 ? BRIGHT : MID, x - 1, y - 15, 3, 3);
        g.setColor(active ? WHITE : chips * 3 >= level.chips().size() ? BRIGHT : DIM);
        g.drawLine(x - 4, y - 16, x - 4, y - 12);
        g.drawLine(x + 4, y - 16, x + 4, y - 12);
        g.setColor(active ? WHITE : chips * 3 >= level.chips().size() * 2 ? MID : DIM);
        g.drawLine(x - 7, y - 18, x - 7, y - 10);
        g.drawLine(x + 7, y - 18, x + 7, y - 10);
    }

    private static void drawChip(Graphics2D g, int x, int y, Color color) {
        g.setColor(color);
        g.drawPolygon(new int[]{x, x + 4, x, x - 4}, new int[]{y - 4, y, y + 4, y}, 4);
        fill(g, color, x, y - 1, 1, 3);
    }

    private static void drawSweeper(Graphics2D g, Sweeper sweeper, double tick) {
        double x = sweeper.x(tick);
        int eye = sweeper.x(tick + 0.25) >= x ? 2 : -2;
        int tread = (int) (x / 2) % 2;
        Graphics2D robot = (Graphics2D) g.create();
        robot.translate(x, sweeper.y());
        fill(robot, BLACK, -5, -7, 11, 7);
        fill(robot, MID, -5, -7, 11, 1);
        fill(robot, BRIGHT, -6, -6, 13, 4);
        fill(robot, BLACK, -3, -5, 7, 2);
        fill(robot, WHITE, eye, -5, 1, 2);
        fill(robot, MID, -5, -2, 11, 2);
        fill(robot, WHITE, -4 + tread, -2, 2, 2);
        fill(robot, WHITE, 2 + tread, -2, 2, 2);
        robot.dispose();
    }

    private static void drawCombat(Graphics2D g, LaserCombat combat, int tick, double progress) {
        if (!combat.armed) {
            int x = combat.armory.x();
            int y = combat.armory.y();
            text(g, "LASER", x - 14, y - 21, 1, WHITE);
            fill(g, MID, x - 6, y - 3, 13, 3);
            drawLaserGun(g, x - 4, y - 10 - tick / 12 % 2, 1, false);
        }
        for (LaserCombat.Sentry sentry : combat.sentries) {
            drawSentry(g, sentry, tick);
        }
        for (LaserCombat.Bolt bolt : combat.bolts) {
            int x = (int) Math.round(bolt.previousX + (bolt.x - bolt.previousX) * progress);
            int y = (int) Math.round(bolt.y);
            if (bolt.playerShot) {
                fill(g, MID, x - 3, y - 1, 7, 3);
                fill(g, WHITE, x - 3, y, 7, 1);
            } else {
                fill(g, BLACK, x - 4, y - 2, 9, 5);
                fill(g, WHITE, x - 3, y - 1, 7, 3);
                fill(g, DIM, x - bolt.direction * 2, y, 2, 1);
            }
        }
    }

    private static void drawSentry(Graphics2D g, LaserCombat.Sentry sentry, int tick) {
        int x = sentry.x();
        int y = sentry.y();
        fill(g, MID, x - 6, y - 2, 13, 2);
        if (sentry.health == 0) {
            fill(g, DIM, x - 4, y - 4, 8, 2);
            if (tick - sentry.hitAt < 7) {
                fill(g, WHITE, x - 2, y - 9, 4, 2);
                fill(g, BRIGHT, x - 5, y - 7, 2, 1);
                fill(g, BRIGHT, x + 4, y - 10, 2, 1);
            }
            return;
        }

        Color shell = tick - sentry.hitAt < 4 ? WHITE : BRIGHT;
        fill(g, shell, x - 5, y - 11, 11, 9);
        fill(g, BLACK, x - 4, y - 9, 9, 6);
        int barrelX = x + sentry.facing * 6;
        fill(g, BRIGHT, barrelX - 2, y - LaserCombat.GUN_HEIGHT - 1, 5, 3);
        if (sentry.fireAt != 0) {
            int remaining = sentry.fireAt - tick;
            fill(g, WHITE, barrelX - 2, y - LaserCombat.GUN_HEIGHT, 5, 1);
            for (int i = 0; i < 3; i++) {
                fill(g, remaining <= 6 * (3 - i) ? WHITE : MID, x - 4 + 3 * i, y - 15, 2, 2);
            }
        } else {
            fill(g, WHITE, x + sentry.facing * 2, y - 8, 2, 2);
        }
    }

    static void drawLaserGun(Graphics2D g, int x, int y, int facing, boolean flash) {
        Graphics2D gun = (Graphics2D) g.create();
        gun.translate(x, y);
        gun.scale(facing, 1);
        fill(gun, MID, 1, 1, 2, 3);
        fill(gun, BLACK, 0, -2, 8, 4);
        fill(gun, WHITE, 0, -1, 7, 2);
        fill(gun, BRIGHT, 6, 1, 2, 1);
        if (flash) {
            fill(gun, WHITE, 9, -1, 3, 3);
            fill(gun, BRIGHT, 10, -2, 1, 5);
        }
        gun.dispose();
    }

    private static void drawVent(Graphics2D g, Vent vent, int tick) {
        int x = vent.x();
        int y = vent.y();
        int left = x - Vent.HALF_WIDTH;
        int width = Vent.HALF_WIDTH * 2 + 1;
        Vent.Phase phase = vent.phase(tick);
        fill(g, BLACK, left, y, width, 6);
        fill(g, BRIGHT, left, y, width, 1);
        for (int slot = left + 2; slot < left + width - 1; slot += 4) {
            fill(g, phase == Vent.Phase.IDLE ? MID : WHITE, slot, y + 2, 2, 2);
        }

        if (phase == Vent.Phase.WARNING) {
            int rise = (tick / 4) % 4;
            fill(g, BRIGHT, x - 4, y - 4 - rise, 3, 2);
            fill(g, MID, x + 2, y - 8 - rise, 3, 2);
        } else if (phase == Vent.Phase.ACTIVE) {
            int top = y - Vent.STEAM_HEIGHT;
            fill(g, MID, left, top, width, Vent.STEAM_HEIGHT);
            for (int row = 0; row < Vent.STEAM_HEIGHT; row += 4) {
                int shift = (tick / 3 + row / 4) % 4;
                fill(g, WHITE, left + shift, top + row, width - 4, 2);
            }
        }
    }

    private static void drawCard(Graphics2D g, String heading, String title, int size,
                                 String lineOne, String lineTwo, String action) {
        fill(g, SHADOW, 59, 52, 210, 133);
        fill(g, BLACK, 55, 48, 210, 133);
        g.setColor(WHITE);
        g.drawRect(55, 48, 209, 132);
        drawChip(g, 74, 62, MID);
        drawChip(g, 246, 62, MID);
        centered(g, heading, 59, 1, BRIGHT);
        centered(g, title, 79, size, MID);
        centered(g, title, 77, size, WHITE);
        centered(g, lineOne, 114, 1, WHITE);
        centered(g, lineTwo, 127, 1, BRIGHT);
        int buttonWidth = action.length() * 6 + 17;
        fill(g, WHITE, (Game.WIDTH - buttonWidth) / 2, 149, buttonWidth, 19);
        centered(g, action, 155, 1, BLACK);
    }

    static BufferedImage icon() {
        BufferedImage icon = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = icon.createGraphics();
        fill(g, BLACK, 0, 0, 32, 32);
        SkuppsArt.drawStanding(g, 1, 1, 2);
        g.dispose();
        return icon;
    }

    private static void sprite(Graphics2D g, String[] rows, int x, int y, Color color, boolean mirror, int scale) {
        g.setColor(color);
        for (int row = 0; row < rows.length; row++) {
            int width = rows[row].length();
            for (int column = 0; column < width; column++) {
                if (rows[row].charAt(column) == '#') {
                    int offset = mirror ? width - 1 - column : column;
                    g.fillRect(x + offset * scale, y + row * scale, scale, scale);
                }
            }
        }
    }

    static void centered(Graphics2D g, String value, int y, int scale, Color color) {
        int width = (value.length() * 6 - 1) * scale;
        text(g, value, (Game.WIDTH - width) / 2, y, scale, color);
    }

    static void text(Graphics2D g, String value, int x, int y, int scale, Color color) {
        g.setColor(color);
        for (int index = 0; index < value.length(); index++) {
            int glyph = GLYPHS.indexOf(value.charAt(index));
            if (glyph < 0) {
                continue;
            }
            for (int row = 0; row < 7; row++) {
                int pixels = FONT[glyph][row];
                for (int column = 0; column < 5; column++) {
                    if ((pixels & (16 >> column)) != 0) {
                        g.fillRect(x + (index * 6 + column) * scale, y + row * scale, scale, scale);
                    }
                }
            }
        }
    }

    private static int[][] decodeFont(String... glyphs) {
        int[][] rows = new int[glyphs.length][7];
        for (int glyph = 0; glyph < glyphs.length; glyph++) {
            for (int row = 0; row < 7; row++) {
                rows[glyph][row] = Integer.parseInt(glyphs[glyph], 2 * row, 2 * row + 2, 16);
            }
        }
        return rows;
    }

    static void fill(Graphics2D g, Color color, int x, int y, int width, int height) {
        g.setColor(color);
        g.fillRect(x, y, width, height);
    }
}
