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
        "...GGGGG.....", "..GWGWWGG....", ".GWGWWGWGG...", ".WGWGWGWGWW..",
        "..WWKKKKWW...", "..WGWKKGWWW..", "...GWWWKKG..."
    };
    private static final String[] BACK = {
        "...GGGGG.....", "..GWGWWGG....", ".GWGWWGWGG...", ".WGWGWGWGWW..",
        "..GGGGGGGG...", "..GDDDDDDG...", "...DDDDDD...."
    };
    private static final String[] STUNNED = {
        "...GGGGG.....", "..GWGWWGG....", ".GWGWWGWGG...", ".WGWGWGWGWW..",
        "..WWKWKWWW...", "..WWWWWWWWW..", "...WWWKKWG..."
    };
    private static final String[] STAND = {
        "..DDDDDGD....", "..GDDDGGG....", "...GGGGG.....", "...GG.GG.....", "..WWW.WWW...."
    };
    private static final String[][] WALK = {
        {"..DDDDDDD....", ".GGDDDDGG....", "...GGGGG.....", "..GG...GG....", ".WWW...WWW..."},
        {"...DDDDDD....", "..DDDDGGGG...", "...GGGGG.....", "....GGGG.....", "...WWWWW....."},
        {"..DDDDDD.....", "..GDDDDGG....", "...GGGGG.....", "..GG...GG....", ".WWWW...WW..."},
        {"..DDDDDD.....", "..GGDDDDG....", "...GGGGG.....", "...GG.GG.....", "..WWW.WWW...."}
    };
    private static final String[] JUMP = {
        "..DDDDDD.WW..", ".GGDDDDGGW...", "...GGGGGG....", "...GG.WWW....", "..WWW........"
    };
    private static final String[] FALL = {
        ".GDDDDDD.G...", ".GGDDDDGGG...", "...GGGGG.....", "..GG...GG....", ".WWW...WWW..."
    };
    private static final String[] LAND = {
        "...DDDDDD....", "..GGDDDGGG...", "..GGGGGGG....", ".WWW...WWW...", ".WWWW.WWWW..."
    };
    private static final String[] CLIMB = {
        ".WWDDDDDG....", ".GGDDDDGGG...", "...GGGGG.....", "...GG..GG....", "..WWW..WW...."
    };
    private static final int WIDTH = FACE[0].length();
    private static final int HEIGHT = FACE.length + STAND.length;

    private SkuppsArt() {}

    static void drawRunner(Graphics2D g, Game game, double progress) {
        Graphics2D runner = (Graphics2D) g.create();
        runner.translate(game.previousX + (game.x - game.previousX) * progress,
                game.previousFeet + (game.feet - game.previousFeet) * progress);
        if (game.ladder != null) {
            boolean alternate = (int) (game.animationDistance / 4) % 2 == 0;
            draw(runner, BACK, CLIMB, -WIDTH / 2, -HEIGHT, 1, alternate);
        } else {
            draw(runner, FACE, pose(game), -WIDTH / 2, -HEIGHT, 1, game.facing < 0);
            if (game.combat != null && game.combat.armed) {
                PixelArt.drawLaserGun(runner, game.facing * 3, -LaserCombat.GUN_HEIGHT, game.facing,
                        game.combat.justFired(game.tick));
            }
        }
        runner.dispose();
    }

    static void drawKnockout(Graphics2D g, Game game) {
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

        if (age < 18) {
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
