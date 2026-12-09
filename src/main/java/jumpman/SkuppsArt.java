package jumpman;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;

import static jumpman.PixelArt.BLACK;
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
    private static final BufferedImage PORTRAIT = createPortrait();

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

    static void drawPulled(Graphics2D g, int x, int y, double scale, double angle) {
        Graphics2D skupps = (Graphics2D) g.create();
        skupps.translate(x, y);
        skupps.rotate(angle);
        skupps.scale(scale, scale);
        draw(skupps, FACE, FALL, -WIDTH / 2, -HEIGHT / 2, 1, false);
        skupps.dispose();
    }

    static void drawPortrait(Graphics2D g, int x, int y, int width, int height) {
        g.drawImage(PORTRAIT, x, y, width, height, null);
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

    private static BufferedImage createPortrait() {
        BufferedImage portrait = new BufferedImage(116, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = portrait.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);

        Path2D.Double shirt = new Path2D.Double();
        shirt.moveTo(20, 127);
        shirt.quadTo(24, 108, 45, 99);
        shirt.quadTo(71, 94, 92, 102);
        shirt.quadTo(108, 108, 111, 127);
        shirt.closePath();
        outline(g, shirt, DIM, MID, 2);
        stroke(g, new QuadCurve2D.Double(41, 103, 65, 122, 91, 104), BRIGHT, 2);

        Path2D.Double face = new Path2D.Double();
        face.moveTo(31, 51);
        face.curveTo(47, 35, 83, 33, 99, 49);
        face.curveTo(105, 56, 108, 69, 106, 79);
        face.curveTo(104, 96, 91, 106, 71, 106);
        face.curveTo(49, 106, 36, 98, 29, 86);
        face.quadTo(23, 72, 31, 51);
        face.closePath();
        outline(g, face, WHITE, BLACK, 3);
        outline(g, new Ellipse2D.Double(17, 64, 24, 23), WHITE, BLACK, 3);
        stroke(g, new QuadCurve2D.Double(23, 71, 32, 70, 32, 80), BLACK, 2);
        stroke(g, new QuadCurve2D.Double(28, 79, 27, 75, 31, 75), BLACK, 2);

        drawHat(g);
        drawEye(g, 50, 64, 22);
        drawEye(g, 79, 63, 23);
        stroke(g, new QuadCurve2D.Double(76, 70, 89, 77, 79, 82), BLACK, 2);
        stroke(g, new QuadCurve2D.Double(55, 94, 73, 82, 91, 96), BLACK, 3);
        g.dispose();
        return portrait;
    }

    private static void drawHat(Graphics2D g) {
        Path2D.Double hat = new Path2D.Double();
        hat.moveTo(23, 52);
        hat.curveTo(25, 27, 38, 9, 59, 7);
        hat.curveTo(79, 3, 98, 17, 104, 39);
        hat.lineTo(99, 49);
        hat.lineTo(25, 58);
        hat.closePath();
        outline(g, hat, BRIGHT, BLACK, 3);
        stroke(g, new CubicCurve2D.Double(48, 12, 39, 20, 34, 34, 33, 46), BLACK, 2);
        stroke(g, new QuadCurve2D.Double(56, 8, 48, 24, 49, 41), BLACK, 2);
        stroke(g, new QuadCurve2D.Double(64, 7, 74, 20, 76, 39), BLACK, 2);
        stroke(g, new QuadCurve2D.Double(76, 10, 89, 19, 93, 37), BLACK, 2);

        Path2D.Double cuff = new Path2D.Double();
        cuff.moveTo(21, 52);
        cuff.curveTo(41, 39, 76, 32, 100, 36);
        cuff.quadTo(109, 37, 106, 51);
        cuff.curveTo(85, 44, 44, 54, 25, 67);
        cuff.quadTo(20, 62, 21, 52);
        cuff.closePath();
        outline(g, cuff, WHITE, BLACK, 3);
        int[] stitchingY = {55, 49, 44, 41, 41, 43};
        for (int i = 0; i < stitchingY.length; i++) {
            stroke(g, new Ellipse2D.Double(26 + i * 13, stitchingY[i], 4, 4), BLACK, 1.5f);
        }
    }

    private static void drawEye(Graphics2D g, int x, int y, int width) {
        stroke(g, new QuadCurve2D.Double(x, y + 3, x + width / 2.0, y + 24, x + width, y + 2), BLACK, 2);
        g.setColor(BLACK);
        g.fillOval(x + 7, y + 4, 9, 9);
        stroke(g, new QuadCurve2D.Double(x - 1, y - 2, x + width / 2.0, y + 2, x + width + 1, y), BLACK, 5);
    }

    private static void outline(Graphics2D g, Shape shape, Color color, Color border, float width) {
        g.setColor(color);
        g.fill(shape);
        stroke(g, shape, border, width);
    }

    private static void stroke(Graphics2D g, Shape shape, Color color, float width) {
        g.setColor(color);
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(shape);
    }
}
