package jumpman;

import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import javax.imageio.ImageIO;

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
    private static final String PORTAL_STATION = "13.7 FM";
    private static final String[] STATIONS = {"88.1 FM", "95.5 FM", "101.7 FM", PORTAL_STATION};

    private enum Pose {
        ARMCHAIR("armchair"), FIST("fist"), RECLINING("reclining"),
        THUMBS_UP("thumbs-up"), UNIMPRESSED("unimpressed");

        private final BufferedImage image;

        Pose(String file) {
            String path = "jumpman/cutscene/" + file + ".png";
            try (InputStream source = openPose(path)) {
                image = ImageIO.read(source);
                if (image == null) {
                    throw new IOException("Expected a PNG image");
                }
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read cutscene art " + path, e);
            }
        }

        private static InputStream openPose(String path) throws IOException {
            InputStream source = Cinema.class.getResourceAsStream("/" + path);
            if (source != null) {
                return source;
            }
            String location = Cinema.class.getProtectionDomain().getCodeSource().getLocation().toExternalForm();
            if (!location.contains("!/") || location.endsWith("/")) {
                throw new FileNotFoundException(path);
            }
            // The Windows app folder ends in "!". Escape it so only the JAR separator uses "!/".
            return URI.create("jar:" + location.replace("!", "%21") + "!/" + path).toURL().openStream();
        }

        void draw(Graphics2D g, double x, double y, double height, double angle) {
            double scale = height / image.getHeight();
            AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
            transform.rotate(angle);
            transform.scale(scale, scale);
            transform.translate(-image.getWidth() / 2.0, -image.getHeight() / 2.0);
            g.drawImage(image, transform, null);
        }
    }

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

        logoLine(g, FIRST_LINE, 37, 6, tick);
        logoLine(g, SECOND_LINE, 94, 6, tick + 20);
        SkuppsArt.drawStanding(g, 26, 113, 2);
        miniRadio(g, 264, 120 + (int) Math.round(2 * Math.sin(tick * 0.08)));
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

    static void drawIntro(Graphics2D g, Game.IntroScene scene, int tick, double time) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case TUNING -> tuning(shot, time);
            case PORTAL -> portal(shot, time);
            case ON_AIR -> onAir(shot, time);
        }
        finishShot(g, shot, time);

        switch (scene) {
            case TUNING -> dialogue(g, tick, 111, "SKUPPS - I JUST WANT SOME JAZZ.", "WAIT. SINCE WHEN IS THERE A 13.7?");
            case PORTAL -> dialogue(g, tick, 80, "IS THAT THE BASS DROP?", "OH. I AM THE DROP.");
            case ON_AIR -> dialogue(g, tick, 107, "RADIO - COLLECT THE CHIPS TO TUNE HOME.", "SKUPPS - DO I AT LEAST GET A THEME SONG?");
        }
    }

    static void drawDragonTeaser(Graphics2D g, Game.DragonScene scene, int tick, double time) {
        Graphics2D shot = openShot(g);
        switch (scene) {
            case TRANSMISSION -> dragonTransmission(shot, time);
            case REVEAL -> dragonReveal(shot, tick, time);
            case BRIDGE -> dragonBridge(shot, tick);
        }
        finishShot(g, shot, time);

        switch (scene) {
            case TRANSMISSION -> dialogue(g, tick, 86, "RADIO - KILOHERTZ IS ON THE AIR.", "SKUPPS - IS THAT A BAND OR A WARNING?");
            case REVEAL -> dialogue(g, tick, 86, "KILOHERTZ - I EAT LASERS FOR BREAKFAST.", "SKUPPS - SO MUCH FOR THE WARRANTY.");
            case BRIDGE -> dialogue(g, tick, 86, "RADIO - GET PAST HIM. PULL THE SWITCH.", "SKUPPS - FINALLY. A BUTTON I UNDERSTAND.");
        }
    }

    private static Graphics2D openShot(Graphics2D g) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        Graphics2D shot = (Graphics2D) g.create();
        shot.clipRect(13, 14, 294, 130);
        return shot;
    }

    private static void finishShot(Graphics2D g, Graphics2D shot, double time) {
        int curtain = (int) Math.round(65 * (1 - ease(time, 0, 16)));
        if (curtain > 0) {
            fill(shot, BLACK, 13, 14, 294, curtain);
            fill(shot, BLACK, 13, 144 - curtain, 294, curtain);
        }
        shot.dispose();

        g.setColor(MID);
        g.drawRect(12, 13, 295, 131);
        g.drawRect(12, 151, 295, 43);
        text(g, "ENTER / SPACE NEXT", 15, 207, 1, BRIGHT);
        text(g, "ESC SKIP", 258, 207, 1, BRIGHT);
    }

    private static void dialogue(Graphics2D g, int tick, int replyAt, String first, String second) {
        int firstLength = Math.clamp((tick - 12) / 2, 0, first.length());
        int secondLength = Math.clamp((tick - replyAt) / 2, 0, second.length());
        text(g, first.substring(0, firstLength), 21, 161, 1, WHITE);
        text(g, second.substring(0, secondLength), 21, 176, 1, BRIGHT);
    }

    private static void dragonTransmission(Graphics2D g, double time) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.drawLine(147, 17, 129, 143);
        g.drawLine(152, 17, 134, 143);
        Pose.UNIMPRESSED.draw(g, 79 + 12 * ease(time, 8, 63), 88, 123, 0);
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
        text(g, PORTAL_STATION, 201, 101, 1, MID);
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
        SkuppsArt.drawStanding(g, 35, 83, 2);
        fill(g, DIM, 265, 100, 16, 7);
        fill(g, WHITE, 273, 89, 2, 12);
        fill(g, tick / 12 % 2 == 0 ? WHITE : MID, 270, 87, 8, 4);
    }

    private static void tuning(Graphics2D g, double time) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.drawRect(170, 27, 119, 31);
        for (int x = 178; x < 288; x += 8) {
            int height = x % 16 == 2 ? 9 : 5;
            g.drawLine(x, 49 - height, x, 49);
        }
        fill(g, DIM, 161, 122, 136, 15);
        fill(g, MID, 161, 121, 136, 3);
        fill(g, BLACK, 171, 137, 117, 7);
        double pan = ease(time, 10, 110);
        Pose.ARMCHAIR.draw(g, 77 + 6 * pan, 82, 124 + 6 * pan, 0);

        int station = Math.min((int) time / 36, STATIONS.length - 1);
        double dial = ease(time % 36, 0, 12);
        double marker = station == 0 ? 0 : (station - 1 + dial) * 32;
        int indicator = 181 + (int) Math.round(marker);
        fill(g, WHITE, indicator, 35, 2, 17);
        double noise = ease(time, 108, 132);
        int radioX = 174 + (int) Math.round(2 * noise * Math.sin(time / 2.7));
        radio(g, radioX, 76, STATIONS[station], Math.PI * marker / 32);
        if (noise > 0) {
            g.setColor(BRIGHT);
            g.drawArc(radioX + 76, 64, 34, 33, 42, 141);
            g.drawArc(radioX + 70, 57, 46, 42, 55, 119);
        }
    }

    private static void portal(Graphics2D g, double time) {
        fill(g, BLACK, 13, 14, 294, 130);
        fill(g, SHADOW, 13, 122, 294, 22);
        fill(g, DIM, 13, 122, 294, 1);
        double aperture = ease(time, 13, 55) * (1 - ease(time, 155, 190));
        int radioX = 174 + (int) Math.round(2 * aperture * Math.sin(time / 2.4));
        radio(g, radioX, 76, PORTAL_STATION, Math.PI * 3);
        double centerX = radioX + 93 - aperture * 12;
        double centerY = 98 - aperture * 26;
        if (aperture > 0) {
            vortex(g, time, centerX, centerY, aperture);
        }

        double pull = Math.clamp((time - 51) / 107, 0.0, 1.0);
        if (pull < 1) {
            double travel = pull * pull;
            double x = 80 + (centerX - 80) * travel;
            double y = 86 + (centerY - 86) * travel - 20 * Math.sin(Math.PI * pull);
            double height = 111 * (1 - travel);
            double angle = 0.12 * Math.sin(time / 9) * (1 - pull) + 2.8 * travel;
            Pose.FIST.draw(g, x, y, height, angle);
        }
    }

    private static void vortex(Graphics2D g, double time, double x, double y, double aperture) {
        for (int i = 0; i < 12; i++) {
            double travel = ((time * 1.45 + i * 13) % 156) / 156;
            double left = 16 + (x - 16) * travel;
            double top = y + (i - 5.5) * 17 * (1 - travel);
            g.setColor(i % 2 == 0 ? DIM : MID);
            g.draw(new Line2D.Double(left, top, left + 14 * aperture, top + (y - top) / 15));
        }
        double width = (68 + 7 * Math.sin(time / 7)) * aperture;
        double height = (109 + 5 * Math.sin(time / 7)) * aperture;
        g.setColor(SHADOW);
        g.fill(new Ellipse2D.Double(x - width / 2, y - height / 2, width, height));
        for (int ring = 0; ring < 5; ring++) {
            double fraction = 1 - ring * 0.17;
            double w = width * fraction;
            double h = height * fraction;
            double angle = (time * 5 + ring * 54) % 360;
            g.setColor(ring % 2 == 0 ? BRIGHT : MID);
            g.draw(new Arc2D.Double(x - w / 2, y - h / 2, w, h, angle, 228, Arc2D.OPEN));
            g.setColor(WHITE);
            g.draw(new Arc2D.Double(x - w / 2, y - h / 2, w, h, angle + 31, 47, Arc2D.OPEN));
        }
    }

    private static void onAir(Graphics2D g, double time) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.fillPolygon(new int[]{164, 306, 306, 119}, new int[]{14, 14, 143, 143}, 4);
        g.setColor(MID);
        g.drawLine(164, 14, 119, 143);
        Graphics2D reaction = (Graphics2D) g.create();
        reaction.clipRect(13, 14, 145, 130);
        double slide = ease(time, 96, 113);
        if (slide < 1) {
            double landing = (1 - ease(time, 4, 28)) * 30;
            Pose.RECLINING.draw(reaction, 86 - slide * 145, 89 - landing, 109, 0);
        }
        if (slide > 0) {
            Pose.THUMBS_UP.draw(reaction, 86 + (1 - slide) * 145, 89, 121, 0);
        }
        reaction.dispose();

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
        fill(g, (int) (time / 20) % 2 == 0 ? BRIGHT : MID, mastX - 3, 73, 7, 5);
    }

    private static double ease(double time, double start, double end) {
        double progress = Math.clamp((time - start) / (end - start), 0.0, 1.0);
        return progress * progress * (3 - 2 * progress);
    }

    private static void radio(Graphics2D g, int x, int y, String frequency, double dial) {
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
        int dialX = x + 20 + (int) Math.round(Math.cos(dial) * 4);
        int dialY = y + 34 - (int) Math.round(Math.sin(dial) * 4);
        g.drawLine(x + 20, y + 34, dialX, dialY);
        fill(g, MID, x + 34, y + 32, 31, 4);
        fill(g, DIM, x + 38 + (int) Math.round(dial * 21 / (3 * Math.PI)), y + 31, 1, 6);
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
