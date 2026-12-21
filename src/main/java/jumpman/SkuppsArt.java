package jumpman;

import java.awt.Color;
import java.awt.Graphics2D;

import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.WHITE;

final class SkuppsArt {
    // The head stays recognizable while the body changes pose. Dots are transparent.
    private static final String[] FACE = {
        "....KGGGK......", "...KGWGWGK.....", "..KGWGWGWGK....", "..KGGGGGGGGK...",
        ".KGWKGWKGWGGK..", "..KKGGGGGKK....", "..GGWKKGKWGWK..", "..KGGGGGGGGK...", "...KKGGKKKK...."
    };
    private static final String[] BLINK = {
        "....KGGGK......", "...KGWGWGK.....", "..KGWGWGWGK....", "..KGGGGGGGGK...",
        ".KGWKGWKGWGGK..", "..KKGGGGGKK....", "..GGKKKGKKGWK..", "..KGGGGGGGGK...", "...KKGGKKKK...."
    };
    private static final String[] BACK = {
        "....KGGGK......", "...KGWGWGK.....", "..KGWGWGWGK....", "..KGGGGGGGGK...",
        ".KGWKGWKGWGGK..", "..KKGGGGGKK....", "..KDDDDDDDDK...", "..KDGDDGDDDK...", "...KKDDDKKK...."
    };
    private static final String[] STUNNED = {
        "....KGGGK......", "...KGWGWGK.....", "..KGWGWGWGK....", "..KGGGGGGGGK...",
        ".KGWKGWKGWGGK..", "..KKGGGGGKK....", "..GGKGKGKGWWK..", "..KGGGGKGWGK...", "...KKGGKKKK...."
    };
    private static final String[] STAND = {
        "...KDDDDDK.....", "..KDDGGDDG.....", ".KDDDDDDKG.....", "...KGGGGGK.....",
        "...GGK.GGK.....", "..WWGK.WWGK...."
    };
    private static final String[][] WALK = {
        {"...KDDDDDK.....", "..KGGDDDDGK....", ".KDDDDDDDG.....", "...KGGGGGK.....", "..GGK...GGK....", ".WWGK...WWGK..."},
        {"...KDDDDDK.....", "...KDDDDGGK....", "..KDDDDDGG.....", "...KGGGGGK.....", "....KGGGGK.....", "....WWWWGK....."},
        {"...KDDDDDK.....", "..KDDDDGGK.....", "..GGDDDDDDK....", "...KGGGGGK.....", "...GGK.GGGK....", "..WWGK..WWGK..."},
        {"...KDDDDDK.....", "...KGGDDDK.....", "..KDDDDDDGK....", "...KGGGGGK.....", "...GGKGK.......", "..WWWGWGK......"}
    };
    private static final String[] JUMP = {
        "...KDDDDDK..WG.", "..KDDDDDDG.WGK.", ".KDDDDDDGGGGK..", "...KGGGGGGK....",
        "...GGK.WWGK....", "..WWGK........."
    };
    private static final String[] FALL = {
        "..GKDDDDDK..GG.", ".GGKDDDDDK.GGK.", "..KDDDDDDGGK...", "...KGGGGGK.....",
        "..GGK...GGK....", ".WWGK...WWGK..."
    };
    private static final String[] LAND = {
        "...............", "...KDDDDDK.....", "..GGKDDDDGGK...", "..KGGGGGGGGK...",
        ".KGGK...KGGK...", ".WWWGK.WWWGK..."
    };
    private static final String[] CLIMB = {
        "..WWKDDDDDK....", "..GGKDDDDDG....", "..KDDDDDGGG....", "...KGGGGGK.....",
        "...GGK..GGK....", "..WWGK..WWGK..."
    };
    private static final int WIDTH = FACE[0].length();
    private static final int HEIGHT = FACE.length + STAND.length;

    private SkuppsArt() {}

    static void drawRunner(Graphics2D g, Game game, double progress, boolean motion) {
        Graphics2D runner = (Graphics2D) g.create();
        runner.translate(game.previousX + (game.x - game.previousX) * progress,
                game.previousFeet + (game.feet - game.previousFeet) * progress);
        if (game.ladder != null) {
            boolean alternate = (int) (game.animationDistance / 4) % 2 == 0;
            draw(runner, BACK, CLIMB, -WIDTH / 2, -HEIGHT, 1, alternate);
        } else {
            String[] body = pose(game);
            boolean idle = body == STAND && motion;
            boolean mirror = game.facing < 0;
            boolean blink = idle && game.tick % 157 >= 152;
            int nod = body == LAND || (idle && game.tick / 20 % 3 == 1) ? 1 : 0;
            drawRows(runner, blink ? BLINK : FACE, -WIDTH / 2, -HEIGHT + nod, 1, mirror);
            drawRows(runner, body, -WIDTH / 2, -body.length, 1, mirror);
            if (game.combat != null && game.combat.armed) {
                boolean recoil = game.combat.justFired(game.tick);
                PixelArt.drawLaserGun(runner, game.facing * (recoil ? 2 : 3), -LaserCombat.GUN_HEIGHT, game.facing, recoil);
            }
        }
        runner.dispose();
    }

    static void drawKnockout(Graphics2D g, Game game, boolean motion) {
        int age = game.knockoutTick;
        int fall = Math.min(age, 20);
        int direction = -game.facing;
        int origin = (int) Math.round(game.x);
        int baseline = Math.min((int) Math.round(game.feet), 197);
        int hop = fall * (20 - fall) / 11;
        Graphics2D runner = (Graphics2D) g.create();
        runner.translate(origin + direction * fall / 2, baseline - HEIGHT / 2 - hop);
        runner.rotate(direction * (fall / 5) * Math.PI / 8);
        draw(runner, STUNNED, FALL, -WIDTH / 2, -HEIGHT / 2, 1, game.facing < 0);
        runner.dispose();

        if (motion && age < 18) {
            Color spark = age < 9 ? WHITE : MID;
            drawImpactStar(g, origin + 8 + age / 3, baseline - 14 - age / 2, spark);
            drawImpactStar(g, origin - 7 - age / 3, baseline - 10 - age / 3, spark);
        }
    }

    private static void drawImpactStar(Graphics2D g, int x, int y, Color color) {
        PixelArt.fill(g, color, x - 1, y, 3, 1);
        PixelArt.fill(g, color, x, y - 1, 1, 3);
    }

    private static String[] pose(Game game) {
        if (!game.grounded) {
            return game.isFalling() ? FALL : JUMP;
        }
        if (game.landingTicks > 0) {
            return LAND;
        }
        if (game.walking) {
            return WALK[(int) (game.animationDistance / 5) % WALK.length];
        }
        return STAND;
    }

    static void drawStanding(Graphics2D g, int x, int y, int scale) {
        draw(g, FACE, STAND, x, y, scale, false);
    }

    private static void draw(Graphics2D g, String[] head, String[] body, int x, int y, int scale, boolean mirror) {
        drawRows(g, head, x, y, scale, mirror);
        drawRows(g, body, x, y + head.length * scale, scale, mirror);
    }

    private static void drawRows(Graphics2D g, String[] rows, int x, int y, int scale, boolean mirror) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                Color color = switch (rows[row].charAt(column)) {
                    case 'W' -> WHITE;
                    case 'G' -> BRIGHT;
                    case 'D' -> MID;
                    case 'K' -> DIM;
                    default -> null;
                };
                if (color != null) {
                    int offset = mirror ? WIDTH - 1 - column : column;
                    PixelArt.fill(g, color, x + offset * scale, y + row * scale, scale, scale);
                }
            }
        }
    }
}
