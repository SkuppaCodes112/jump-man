package jumpman;

import java.awt.Graphics2D;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.centered;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class Cinema {
    private static final int WORD_BREAK = Game.TITLE.indexOf(' ');
    private static final String FIRST_LINE = Game.TITLE.substring(0, WORD_BREAK);
    private static final String SECOND_LINE = Game.TITLE.substring(WORD_BREAK + 1);
    private static final int[] LETTER_OFFSETS = {2, -2, 0, -3, 0, 3};
    private static final String PORTAL_STATION = "13.7 FM";
    private static final String[] STATIONS = {"88.1 FM", "95.5 FM", "101.7 FM", PORTAL_STATION};

    private Cinema() {}

    static void drawTitle(Graphics2D g, int tick) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        g.setColor(SHADOW);
        g.fillPolygon(new int[]{18, 123, 156, 182, 306, 243, 291, 211, 176, 138, 72, 30, 73},
                new int[]{64, 59, 14, 53, 40, 100, 147, 143, 166, 142, 151, 123, 90}, 13);
        g.setColor(DIM);
        g.drawRect(10, 10, 299, 203);
        g.drawLine(18, 18, 39, 18);
        g.drawLine(18, 18, 18, 31);
        g.drawLine(301, 204, 280, 204);
        g.drawLine(301, 204, 301, 191);

        logoLine(g, FIRST_LINE, 37, 6, tick);
        logoLine(g, SECOND_LINE, 94, 6, tick + 20);
        SkuppsArt.drawStanding(g, 26, 113, 2);
        miniRadio(g, 264, 120 + (int) Math.round(2 * Math.sin(tick * 0.08)));
        g.setColor(BRIGHT);
        g.drawLine(28, 107, 34, 107);
        g.drawLine(31, 104, 31, 110);
        g.drawLine(282, 106, 288, 106);
        g.drawLine(285, 103, 285, 109);

        fill(g, DIM, 91, 166, 142, 23);
        fill(g, WHITE, 88, 163, 142, 23);
        centered(g, "ENTER TO START", 171, 1, BLACK);
        centered(g, "COLLECT CHIPS / REACH THE ANTENNAS", 199, 1, BRIGHT);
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

    static void drawIntro(Graphics2D g, Game.IntroScene scene, int tick) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case TUNING -> tuning(shot, tick);
            case PORTAL -> portal(shot, tick);
            case ON_AIR -> onAir(shot, tick);
        }
        finishShot(g, shot, tick);

        switch (scene) {
            case TUNING -> dialogue(g, tick, "I JUST WANT SOME JAZZ.", "WAIT. SINCE WHEN IS THERE A 13.7?");
            case PORTAL -> dialogue(g, tick, "IS THAT THE BASS DROP?", "OH. I AM THE DROP.");
            case ON_AIR -> dialogue(g, tick, "RADIO - COLLECT THE CHIPS TO TUNE HOME.", "SKUPPS - DO I AT LEAST GET A THEME SONG?");
        }
    }

    static void drawDragonTeaser(Graphics2D g, Game.DragonScene scene, int tick) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case TRANSMISSION -> dragonTransmission(shot, tick);
            case REVEAL -> dragonReveal(shot, tick);
            case BRIDGE -> dragonBridge(shot, tick);
        }
        finishShot(g, shot, tick);

        switch (scene) {
            case TRANSMISSION -> dialogue(g, tick, "RADIO - KILOHERTZ IS ON THE AIR.", "SKUPPS - IS THAT A BAND OR A WARNING?");
            case REVEAL -> dialogue(g, tick, "KILOHERTZ - I EAT LASERS FOR BREAKFAST.", "SKUPPS - SO MUCH FOR THE WARRANTY.");
            case BRIDGE -> dialogue(g, tick, "RADIO - GET PAST HIM. PULL THE SWITCH.", "SKUPPS - FINALLY. A BUTTON I UNDERSTAND.");
        }
    }

    private static Graphics2D openShot(Graphics2D g) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        Graphics2D shot = (Graphics2D) g.create();
        shot.clipRect(13, 14, 294, 130);
        return shot;
    }

    private static void finishShot(Graphics2D g, Graphics2D shot, int tick) {
        int curtain = Math.max(0, 63 - tick * 6);
        fill(shot, BLACK, 13, 14, 294, curtain);
        fill(shot, BLACK, 13, 144 - curtain, 294, curtain);
        shot.dispose();

        g.setColor(MID);
        g.drawRect(12, 13, 295, 131);
        g.drawRect(12, 151, 295, 43);
        text(g, "ENTER / SPACE NEXT", 15, 207, 1, BRIGHT);
        text(g, "ESC SKIP", 258, 207, 1, BRIGHT);
    }

    private static void dialogue(Graphics2D g, int tick, String first, String second) {
        int firstLength = Math.clamp((tick - 8) / 2, 0, first.length());
        int secondLength = Math.clamp((tick - 86) / 2, 0, second.length());
        text(g, first.substring(0, firstLength), 21, 161, 1, WHITE);
        text(g, second.substring(0, secondLength), 21, 176, 1, BRIGHT);
    }

    private static void dragonTransmission(Graphics2D g, int tick) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.drawLine(147, 17, 129, 143);
        g.drawLine(152, 17, 134, 143);
        SkuppsArt.drawPortrait(g, 26, 19, 111, 124);
        fill(g, BLACK, 155, 34, 137, 85);
        g.setColor(MID);
        g.drawRect(155, 34, 136, 84);
        text(g, "INCOMING SIGNAL", 171, 45, 1, BRIGHT);
        fill(g, tick / 12 % 2 == 0 ? WHITE : MID, 278, 45, 3, 3);
        g.setColor(DIM);
        g.drawLine(164, 77, 282, 77);
        for (int x = 168; x < 280; x += 4) {
            int height = 2 + (int) (12 * Math.abs(Math.sin((x + tick * 2) / 13.0) * Math.sin(x / 8.0)));
            fill(g, BRIGHT, x, 77 - height, 2, height * 2 + 1);
        }
        text(g, PORTAL_STATION, 201, 101, 1, MID);
    }

    private static void dragonReveal(Graphics2D g, int tick) {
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
        DragonArt.draw(g, 137, 26 + (int) (2 * Math.sin(tick / 13.0)), 1.11, tick);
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
        SkuppsArt.drawStanding(g, 35, 83, 2);
        fill(g, DIM, 265, 100, 16, 7);
        fill(g, WHITE, 273, 89, 2, 12);
        fill(g, tick / 12 % 2 == 0 ? WHITE : MID, 270, 87, 8, 4);
    }

    private static void tuning(Graphics2D g, int tick) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.drawRect(150, 25, 144, 98);
        for (int y = 33; y < 111; y += 14) {
            g.drawLine(150, y, 294, y);
        }
        fill(g, DIM, 13, 130, 294, 14);
        fill(g, MID, 13, 128, 294, 2);
        SkuppsArt.drawPortrait(g, 25, 17, 113, 124);

        int station = Math.min(tick / 36, STATIONS.length - 1);
        int jiggle = station == STATIONS.length - 1 ? (tick / 4) % 3 - 1 : 0;
        int radioX = 170 + jiggle;
        radio(g, radioX, 70, STATIONS[station], tick);
        g.setColor(DIM);
        g.fillPolygon(new int[]{96, 129, radioX + 14, radioX + 20, 136, 105},
                new int[]{118, 114, 110, 117, 127, 134}, 6);
        g.setColor(MID);
        g.drawLine(104, 119, radioX + 14, 110);
        fill(g, WHITE, radioX + 15, 108 + (tick / 6) % 2, 9, 6);
        if (station == STATIONS.length - 1) {
            g.setColor(BRIGHT);
            g.drawArc(radioX + 62, 35, 38, 40, 15, 100);
            g.drawArc(radioX + 68, 41, 24, 28, 15, 100);
        }
    }

    private static void portal(Graphics2D g, int tick) {
        fill(g, BLACK, 13, 14, 294, 130);
        fill(g, SHADOW, 13, 119, 294, 25);
        radio(g, 179, 84, PORTAL_STATION, tick);

        int centerX = 250;
        int centerY = 70;
        double opening = Math.clamp((tick - 8) / 28.0, 0.0, 1.0);
        int radiusX = (int) (7 + 37 * opening);
        int radiusY = (int) (8 + 43 * opening);
        g.setColor(SHADOW);
        g.fillOval(centerX - radiusX - 4, centerY - radiusY - 4, 2 * radiusX + 8, 2 * radiusY + 8);
        g.setColor(BRIGHT);
        g.drawOval(centerX - radiusX, centerY - radiusY, 2 * radiusX, 2 * radiusY);
        for (int ring = 0; ring < 4; ring++) {
            int inset = 2 + ring * radiusX / 5;
            g.setColor(ring % 2 == 0 ? WHITE : MID);
            g.drawArc(centerX - radiusX + inset, centerY - radiusY + inset,
                    2 * (radiusX - inset), 2 * (radiusY - inset), (tick * 5 + ring * 71) % 360, 198);
        }
        for (int i = 0; i < 7; i++) {
            double path = ((tick + i * 17) % 121) / 121.0;
            int x = 23 + (int) ((centerX - 23) * path);
            int y = centerY + (int) (((i - 3) * 33) * (1 - path));
            g.setColor(i % 2 == 0 ? DIM : MID);
            g.drawLine(x - 8, y, x + 5, y);
        }

        double pull = Math.clamp((tick - 37) / 105.0, 0.0, 1.0);
        if (pull < 1) {
            double distance = pull * pull;
            int x = 61 + (int) ((centerX - 61) * distance);
            int y = 100 - (int) (30 * pull);
            SkuppsArt.drawPulled(g, x, y, 5 - 4.4 * pull, 3.2 * pull);
        }
    }

    private static void onAir(Graphics2D g, int tick) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.fillPolygon(new int[]{164, 306, 306, 119}, new int[]{14, 14, 143, 143}, 4);
        g.setColor(MID);
        g.drawLine(164, 14, 119, 143);
        SkuppsArt.drawPortrait(g, 19, 17, 113, 125);

        fill(g, BLACK, 187, 24, 96, 19);
        g.setColor(BRIGHT);
        g.drawRect(187, 24, 96, 19);
        text(g, "ON AIR", 218, 30, 1, WHITE);

        int mastX = 259;
        g.setColor(MID);
        g.drawArc(mastX - 26, 57, 52, 36, 25, 130);
        g.drawArc(mastX - 18, 63, 36, 24, 25, 130);
        fill(g, WHITE, mastX - 1, 76, 3, 51);
        fill(g, BRIGHT, mastX - 9, 81, 19, 2);
        fill(g, BLACK, 182, 104, 99, 40);
        for (int y = 81; y < 140; y += 14) {
            int left = 173 + (y / 14 % 2) * 14;
            fill(g, MID, left, y, 115 - (left - 173), 3);
        }
        fill(g, BRIGHT, mastX - 3, 73 + (tick / 10) % 2, 7, 5);
    }

    private static void radio(Graphics2D g, int x, int y, String frequency, int tick) {
        fill(g, BLACK, x - 2, y + 2, 123, 46);
        fill(g, BRIGHT, x + 1, y + 3, 117, 41);
        fill(g, MID, x + 3, y + 41, 113, 5);
        fill(g, BLACK, x + 8, y + 10, 63, 15);
        text(g, frequency, x + 12, y + 14, 1, WHITE);
        fill(g, BLACK, x + 77, y + 10, 33, 27);
        for (int line = 0; line < 5; line++) {
            fill(g, MID, x + 81, y + 14 + line * 4, 25, 1);
        }
        g.setColor(DIM);
        g.fillOval(x + 14, y + 28, 13, 13);
        g.setColor(BRIGHT);
        int dialX = x + 20 + (int) Math.round(Math.cos(tick / 5.0) * 4);
        int dialY = y + 34 + (int) Math.round(Math.sin(tick / 5.0) * 4);
        g.drawLine(x + 20, y + 34, dialX, dialY);
        fill(g, MID, x + 34, y + 32, 31, 4);
        fill(g, DIM, x + 38 + (tick / 4) % 21, y + 31, 1, 6);
        g.setColor(BRIGHT);
        g.drawLine(x + 96, y + 1, x + 112, y - 22);
        g.drawLine(x + 112, y - 22, x + 115, y - 22);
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
