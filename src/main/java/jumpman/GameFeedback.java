package jumpman;

import java.awt.Graphics2D;
import java.util.List;

import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.fill;

final class GameFeedback {
    enum Kind { JUMP, LAND, CHIP, SIGNAL, LASER, SENTRY, KNOCKOUT, CLEAR, TUNE }

    record Cue(Kind kind, double x, double y, int tick) {}

    static final int LIFETIME = 32;

    private GameFeedback() {}

    static void draw(Graphics2D g, List<Cue> cues, int tick, double progress) {
        for (Cue cue : cues) {
            double age = Math.max(0, tick + progress - 1 - cue.tick());
            int x = (int) Math.round(cue.x());
            int y = (int) Math.round(cue.y());
            switch (cue.kind()) {
                case JUMP, LAND -> dust(g, x, y, age);
                case CHIP, SIGNAL -> ring(g, x, y, age, cue.kind() == Kind.SIGNAL);
                case SENTRY -> debris(g, x, y, age);
                case LASER, KNOCKOUT, CLEAR, TUNE -> { }
            }
        }
    }

    private static void dust(Graphics2D g, int x, int y, double age) {
        if (age >= 10) return;
        int drift = (int) age;
        var color = age < 4 ? MID : DIM;
        fill(g, color, x - 5 - drift, y - 2 - drift / 3, 3, 1);
        fill(g, color, x + 3 + drift, y - 2 - drift / 2, 3, 1);
    }

    private static void ring(Graphics2D g, int x, int y, double age, boolean last) {
        if (age >= 21) return;
        int radius = 4 + (int) (age * (last ? 1.05 : 0.6));
        g.setColor(age < 6 ? BRIGHT : age < 13 ? MID : DIM);
        g.drawOval(x - radius, y - radius / 2, 2 * radius, radius);
        if (age < 12) {
            fill(g, WHITE, x, y - radius / 2 - 2, 1, 3);
            fill(g, WHITE, x - 1, y - radius / 2 - 1, 3, 1);
        }
    }

    private static void debris(Graphics2D g, int x, int y, double age) {
        if (age >= 19) return;
        for (int piece = -2; piece <= 2; piece++) {
            int left = x + (int) (piece * (2 + age));
            int top = y + (int) (0.06 * age * age - (3 - Math.abs(piece)) * age);
            fill(g, age < 8 ? BRIGHT : MID, left, top, 2, 1);
        }
    }
}
