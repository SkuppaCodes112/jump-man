package jumpman;

import java.awt.Graphics2D;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class Cinema {
    private static final int WORD_BREAK = Game.TITLE.indexOf(' ');
    private static final String FIRST_LINE = Game.TITLE.substring(0, WORD_BREAK);
    private static final String SECOND_LINE = Game.TITLE.substring(WORD_BREAK + 1);
    private static final int[] LETTER_OFFSETS = {2, -2, 0, -3, 0, 3};

    private Cinema() {}

    static void drawTitle(Graphics2D g, int tick) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        g.setColor(SHADOW);
        g.fillPolygon(new int[]{18, 123, 156, 182, 306, 243, 291, 211, 176, 138, 72, 30, 73},
                new int[]{64, 59, 14, 53, 40, 100, 147, 143, 166, 142, 151, 123, 90}, 13);
        g.setColor(DIM);
        g.drawRect(10, 10, 299, 196);
        g.drawLine(18, 18, 39, 18);
        g.drawLine(18, 18, 18, 31);
        g.drawLine(301, 204, 280, 204);
        g.drawLine(301, 204, 301, 191);

        logoLine(g, FIRST_LINE, 25, 6, tick);
        logoLine(g, SECOND_LINE, 77, 6, tick + 20);
        SkuppsArt.drawStanding(g, 26, 106, 2);
        miniRadio(g, 264, 116 + (int) Math.round(2 * Math.sin(tick * 0.08)));
        fill(g, BLACK, 120, 124, 80, 14);
        g.setColor(MID);
        g.drawRect(120, 124, 79, 13);
        text(g, "13.7 FM", 140, 128, 1, WHITE);
        int needle = 87 + (int) (17 * (1 + Math.sin(tick * 0.04)));
        g.drawLine(87, 136, 120, 136);
        fill(g, BRIGHT, needle, 132, 2, 5);
        g.setColor(BRIGHT);
        g.drawLine(28, 107, 34, 107);
        g.drawLine(31, 104, 31, 110);
        g.drawLine(282, 106, 288, 106);
        g.drawLine(285, 103, 285, 109);
    }

    private static void logoLine(Graphics2D g, String word, int y, int scale, int tick) {
        int left = (Game.WIDTH - (word.length() * 6 - 1) * scale) / 2;
        for (int letter = 0; letter < word.length(); letter++) {
            String glyph = word.substring(letter, letter + 1);
            int x = left + letter * 6 * scale;
            int bounce = (int) Math.round(2 * Math.sin(tick * 0.10 - letter * 0.9));
            int top = y + LETTER_OFFSETS[letter % LETTER_OFFSETS.length] + bounce;
            text(g, glyph, x + 3, top + 5, scale, MID);
            text(g, glyph, x + 1, top + 2, scale, BRIGHT);
            text(g, glyph, x, top, scale, WHITE);
        }
    }

    static void drawIntro(Graphics2D g, Game.IntroScene scene, int tick, double time, boolean controller) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case TUNING -> RadioCinema.tuning(shot, time);
            case PORTAL -> RadioCinema.portal(shot, time);
            case ON_AIR -> RadioCinema.onAir(shot, time);
        }
        finishShot(g, shot, time, controller);

        switch (scene) {
            case TUNING -> dialogue(g, tick, 111, "SKUPPS - I JUST WANT SOME JAZZ.", "WAIT. SINCE WHEN IS THERE A 13.7?");
            case PORTAL -> dialogue(g, tick, 80, "IS THAT THE BASS DROP?", "OH. I AM THE DROP.");
            case ON_AIR -> dialogue(g, tick, 107, "RADIO - COLLECT THE CHIPS TO TUNE HOME.", "SKUPPS - DO I AT LEAST GET A THEME SONG?");
        }
    }

    static void drawDragonTeaser(Graphics2D g, Game.DragonScene scene, int tick, double time, boolean controller) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case TRANSMISSION -> dragonTransmission(shot, time);
            case REVEAL -> dragonReveal(shot, tick, time);
            case BRIDGE -> dragonBridge(shot, tick);
        }
        finishShot(g, shot, time, controller);

        switch (scene) {
            case TRANSMISSION -> dialogue(g, tick, 86, "RADIO - KILOHERTZ IS ON THE AIR.", "SKUPPS - IS THAT A BAND OR A WARNING?");
            case REVEAL -> dialogue(g, tick, 86, "KILOHERTZ - I EAT LASERS FOR BREAKFAST.", "SKUPPS - SO MUCH FOR THE WARRANTY.");
            case BRIDGE -> dialogue(g, tick, 86, "RADIO - GET PAST HIM. PULL THE SWITCH.", "SKUPPS - FINALLY. A BUTTON I UNDERSTAND.");
        }
    }

    static void drawEnding(Graphics2D g, Game.EndingScene scene, int tick, double time, boolean controller) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case SIGN_OFF -> RadioCinema.signOff(shot, time);
            case BACK_HOME -> RadioCinema.backHome(shot, time);
        }
        finishShot(g, shot, time, controller);

        switch (scene) {
            case SIGN_OFF -> dialogue(g, tick, 86, "SKUPPS - GUESS I WON THE REQUEST HOUR.", "RADIO - RETURNING ONE UNPAID GUEST.");
            case BACK_HOME -> dialogue(g, tick, 138, "RADIO - PLEASE RATE YOUR EXIT.", "SKUPPS - ONE STAR. TOO MANY DRAGONS.");
        }
    }

    static void drawHomeBackdrop(Graphics2D g) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        Graphics2D room = (Graphics2D) g.create();
        room.translate(0, 40);
        room.clipRect(13, 14, 294, 130);
        RadioCinema.backHome(room, 250);
        room.dispose();
    }

    private static Graphics2D openShot(Graphics2D g) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        Graphics2D shot = (Graphics2D) g.create();
        shot.clipRect(13, 14, 294, 130);
        return shot;
    }

    private static void finishShot(Graphics2D g, Graphics2D shot, double time, boolean controller) {
        int curtain = (int) Math.round(65 * (1 - ease(time, 0, 16)));
        if (curtain > 0) {
            fill(shot, BLACK, 13, 14, 294, curtain);
            fill(shot, BLACK, 13, 144 - curtain, 294, curtain);
        }
        shot.dispose();

        g.setColor(MID);
        g.drawRect(12, 13, 295, 131);
        g.drawRect(12, 151, 295, 43);
        text(g, controller ? "A NEXT" : "ENTER / SPACE NEXT", 15, 207, 1, BRIGHT);
        text(g, controller ? "B SKIP" : "ESC SKIP", controller ? 270 : 258, 207, 1, BRIGHT);
    }

    private static void dialogue(Graphics2D g, int tick, int replyAt, String first, String second) {
        int firstLength = Math.clamp((tick - 12) / 2, 0, first.length());
        int secondLength = Math.clamp((tick - replyAt) / 2, 0, second.length());
        text(g, first.substring(0, firstLength), 21, 161, 1, WHITE);
        text(g, second.substring(0, secondLength), 21, 176, 1, BRIGHT);
    }

    private static void dragonTransmission(Graphics2D g, double time) {
        RadioCinema.broadcastDeck(g);
        SkuppsCinemaArt.draw(g, 84 + 5 * ease(time, 12, 49), 125, 1.53, 0.02, 0.5,
                SkuppsCinemaArt.REST, SkuppsCinemaArt.Face.BORED, time > 74 && time < 80);
        fill(g, BLACK, 155, 34, 137, 85);
        g.setColor(MID);
        g.drawRect(155, 34, 136, 84);
        text(g, "INCOMING SIGNAL", 171, 45, 1, BRIGHT);
        fill(g, (int) (time / 24) % 2 == 0 ? WHITE : MID, 278, 45, 3, 3);
        g.setColor(DIM);
        g.drawLine(164, 77, 282, 77);
        for (int x = 168; x < 280; x += 4) {
            int height = 2 + (int) (12 * Math.abs(Math.sin((x + time * 2) / 13.0) * Math.sin(x / 8.0)));
            fill(g, BRIGHT, x, 77 - height, 2, height * 2 + 1);
        }
        text(g, RadioCinema.PORTAL_STATION, 201, 101, 1, MID);
    }

    private static void dragonReveal(Graphics2D g, int tick, double time) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.fillPolygon(new int[]{145, 306, 306, 99}, new int[]{14, 14, 144, 144}, 4);
        g.setColor(MID);
        for (int radius = 30; radius <= 90; radius += 18) {
            g.drawArc(219 - radius, 68 - radius, radius * 2, radius * 2, 54, 144);
        }
        text(g, "ON AIR", 34, 42, 1, BRIGHT);
        text(g, "KILOHERTZ", 31, 57, 2, WHITE);
        text(g, "ANTENNA ROOST", 34, 80, 1, BRIGHT);
        double entrance = ease(time, 8, 55);
        DragonArt.draw(g, 137 + (int) (28 * (1 - entrance)),
                24 + (int) (5 * Math.sin(time / 19.0)), 1.03 + 0.08 * entrance, tick);
        for (int i = 0; i < 5; i++) {
            int drift = (tick / 2 + i * 11) % 46;
            fill(g, i % 2 == 0 ? BRIGHT : MID, 141 - drift, 92 + i * 3 - drift / 5, 2, 1);
        }
    }

    private static void dragonBridge(Graphics2D g, int tick) {
        fill(g, SHADOW, 13, 14, 294, 130);
        text(g, "AFTER LEVEL 10", 27, 27, 1, BRIGHT);
        g.setColor(DIM);
        g.drawLine(24, 58, 295, 58);
        g.drawLine(24, 82, 295, 82);
        DragonArt.draw(g, 121, 36, 0.65, tick);
        fill(g, MID, 24, 107, 47, 11);
        fill(g, MID, 251, 107, 45, 11);
        for (int plank = 71; plank < 251; plank += 10) {
            fill(g, BRIGHT, plank, 107, 9, 3);
            fill(g, DIM, plank, 110, 9, 4);
        }
        g.setColor(MID);
        for (int x : new int[]{70, 250}) {
            g.drawLine(x, 54, x, 107);
            g.drawLine(x, 54, 160, 100);
        }
        SkuppsArt.drawStanding(g, 35, 77, 2);
        fill(g, DIM, 265, 100, 16, 7);
        fill(g, WHITE, 273, 89, 2, 12);
        fill(g, tick / 12 % 2 == 0 ? WHITE : MID, 270, 87, 8, 4);
    }

    static double ease(double time, double start, double end) {
        double progress = Math.clamp((time - start) / (end - start), 0.0, 1.0);
        return progress * progress * (3 - 2 * progress);
    }

    private static void miniRadio(Graphics2D g, int x, int y) {
        fill(g, BRIGHT, x, y, 25, 13);
        fill(g, BLACK, x + 3, y + 3, 10, 3);
        fill(g, MID, x + 15, y + 3, 7, 7);
        fill(g, DIM, x + 4, y + 8, 5, 2);
        g.setColor(WHITE);
        g.drawLine(x + 19, y, x + 23, y - 6);
    }
}
