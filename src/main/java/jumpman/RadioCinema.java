package jumpman;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.QuadCurve2D;

import jumpman.SkuppsCinemaArt.Face;
import jumpman.SkuppsCinemaArt.Point;
import jumpman.SkuppsCinemaArt.Pose;

import static jumpman.Cinema.ease;
import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class RadioCinema {
    static final String PORTAL_STATION = "13.7 FM";
    private static final String[] STATIONS = {"88.1 FM", "95.5 FM", "101.7 FM", PORTAL_STATION};
    private static final int SPEAKER_X = 268;
    private static final int SPEAKER_Y = 97;
    private static final int ROOM_FLOOR = 124;
    private static final double ACTOR_SCALE = 1.14;
    private static final int HOME_LAUNCH = 30;
    private static final int HOME_LANDING = 86;
    private static final double HOME_SCALE = 1.11;

    private RadioCinema() {}

    static void tuning(Graphics2D g, double time) {
        int station = Math.min((int) time / 36, STATIONS.length - 1);
        double turn = station == 0 ? 0 : (station - 1 + ease(time % 36, 0, 15)) * Math.PI * 0.8;
        double lean = ease(time, 12, 35);
        double recoil = ease(time, 113, 127);
        double reach = lean * (1 - recoil);
        double interference = ease(time, 108, 128);
        room(g, interference * 0.35);
        radio(g, STATIONS[station], turn, interference);

        Point handOnDial = new Point(60 + Math.cos(turn) * 2, -2 - Math.sin(turn) * 2);
        Pose idle = SkuppsCinemaArt.REST;
        Pose reaching = new Pose(idle.leftHand(), handOnDial, idle.leftFoot(), idle.rightFoot(), 0.19);
        Pose pose = idle.toward(reaching, reach).toward(SkuppsCinemaArt.BRACE, recoil * 0.56);
        boolean blink = (time > 64 && time < 69) || (time > 100 && time < 104);
        SkuppsCinemaArt.draw(g, 140 + 7 * reach, 105, ACTOR_SCALE, -0.07 * recoil, interference,
                pose, time >= 113 ? Face.ALARMED : Face.BORED, blink);
        if (interference > 0) {
            double radius = 3 + (time * 0.32 % 14);
            g.setColor(MID);
            g.draw(new Arc2D.Double(SPEAKER_X - radius, SPEAKER_Y - radius, 2 * radius, 2 * radius, 15, 160, Arc2D.OPEN));
        }
    }

    static void portal(Graphics2D g, double time) {
        double aperture = ease(time, 8, 63) * (1 - ease(time, 157, 198));
        double brace = 0.56 + 0.44 * ease(time, 5, 37);
        double skid = ease(time, 27, 86);
        double flight = Math.clamp((time - 78) / 83, 0.0, 1.0);
        double travel = flight * flight;
        double x = SPEAKER_X - (9 + Math.sin(time / 7) * 1.7) * aperture;
        double y = SPEAKER_Y - 20 * aperture;
        double rx = (26 + 3 * Math.sin(time / 10)) * aperture;
        double ry = (51 + 4 * Math.sin(time / 10)) * aperture;
        room(g, aperture);
        radio(g, PORTAL_STATION, Math.PI * 2.4, aperture);
        if (aperture > 0) {
            wind(g, time, x, y, aperture);
            vortex(g, time, x, y, rx, ry);
        }

        if (flight < 1) {
            double hipX = 140 + 31 * skid;
            double hipY = 105 - 10 * skid;
            double lean = -0.13 * brace + 0.10 * Math.sin(time / 5) * skid + 3.9 * travel;
            double scale = ACTOR_SCALE * (1 - 0.95 * travel);
            Pose stance = SkuppsCinemaArt.REST.toward(SkuppsCinemaArt.BRACE, brace)
                    .toward(flailing(time), ease(time, 77, 107));
            if (time > 25 && time < 91) {
                skidDust(g, hipX - 20, 125, time, (1 - ease(time, 73, 91)) * brace);
            }
            Graphics2D figure = (Graphics2D) g.create();
            if (time >= 143) {
                int rim = (int) Math.round(x + rx * 0.11);
                figure.clipRect(13, 14, rim - 13, 130);
            }
            SkuppsCinemaArt.draw(figure, hipX + (x - hipX) * travel,
                    hipY + (y - hipY) * travel - 20 * Math.sin(Math.PI * flight), scale,
                    lean, aperture, stance, Face.ALARMED, false);
            figure.dispose();
        }
        if (time >= 143 && aperture > 0) {
            g.setColor(BRIGHT);
            g.draw(new Arc2D.Double(x - rx, y - ry, 2 * rx, 2 * ry, -82, 162, Arc2D.OPEN));
        }
    }

    static void signOff(Graphics2D g, double time) {
        fill(g, SHADOW, 13, 14, 294, 130);
        DragonArenaArt.drawEndingBank(g, (int) time);

        double opening = ease(time, 87, 130) * (1 - ease(time, 191, 224));
        double travel = ease(time, 123, 194);
        double portalX = 171;
        double portalY = 75;
        if (opening > 0) {
            g.setColor(MID);
            for (int i = 0; i < 7; i++) {
                double drift = (time * 1.3 + i * 19) % 106;
                double x = portalX + 126 - drift;
                double y = portalY + (i - 3) * (19 - drift / 9);
                g.draw(new Line2D.Double(x, y, x + 12 * opening, y));
            }
            vortex(g, time, portalX, portalY, opening * 25, opening * 46);
        }

        if (travel < 1) {
            Graphics2D figure = (Graphics2D) g.create();
            figure.translate(251 - (251 - portalX) * travel, 0);
            figure.scale(-1, 1);
            double reaction = ease(time, 87, 116);
            Pose pose = SkuppsCinemaArt.SMIRK.toward(SkuppsCinemaArt.BRACE, reaction)
                    .toward(flailing(time), travel);
            SkuppsCinemaArt.draw(figure, 0, 102 - 27 * travel - 15 * Math.sin(Math.PI * travel),
                    1.04 - 0.99 * travel, 1.6 * travel - 0.13 * reaction, opening, pose,
                    time < 100 ? Face.SMUG : Face.ALARMED, time > 59 && time < 64);
            figure.dispose();
        }
    }

    static void backHome(Graphics2D g, double time) {
        double swell = ease(time, 8, 39) * (1 - ease(time, 52, 94));
        room(g, swell);
        String station = time < 98 ? PORTAL_STATION : STATIONS[0];
        radio(g, station, Math.PI * 2.4 * (1 - ease(time, 91, 109)), swell);
        if (swell > 0) {
            double x = SPEAKER_X - 7 * swell;
            double y = SPEAKER_Y - 9 * swell;
            vortex(g, -time, x, y, 22 * swell, 35 * swell);
        }
        if (time > 33 && time < 58) {
            text(g, "PTOO!", 229, 30 - (int) ((time - 33) / 5), 2, WHITE);
        }

        if (time > HOME_LAUNCH) {
            drawHomeLanding(g, time, swell);
        }
        if (time >= 89) {
            double roll = Math.clamp((time - 89) / 48, 0.0, 1.0);
            double travel = 1 - (1 - roll) * (1 - roll);
            double bounce = Math.abs(Math.sin(Math.PI * roll * 2)) * (1 - roll);
            drawRecord(g, SPEAKER_X - 101 * travel, 97 + 24 * travel - 20 * bounce,
                    -Math.PI * 2 * travel, 0.24 + 0.48 * travel);
        }
    }

    private static void drawHomeLanding(Graphics2D g, double time, double light) {
        double launchX = SPEAKER_X - 7;
        double launchY = SPEAKER_Y - 9;
        double skid = ease(time, HOME_LAUNCH, 96);
        double hipX = launchX + (114 - launchX) * skid;
        double flight = ease(time, HOME_LAUNCH, HOME_LANDING);
        double turn = ease(time, HOME_LAUNCH + 4, HOME_LANDING - 6);
        double scale = HOME_SCALE * ease(time, HOME_LAUNCH, 59);

        double compression = ease(time, HOME_LANDING, 95) * (1 - ease(time, 97, 128));
        double shrug = ease(time, 153, 170);
        Pose planted = SkuppsCinemaArt.REST.toward(SkuppsCinemaArt.CROUCH, compression)
                .toward(SkuppsCinemaArt.SMIRK, shrug);
        Pose pose = flailing(time).toward(planted, ease(time, 67, HOME_LANDING));
        double floorHip = SkuppsCinemaArt.hipYOnFloor(planted, HOME_SCALE, ROOM_FLOOR);
        double hipY = launchY + (floorHip - launchY) * flight - 43 * Math.sin(Math.PI * flight);
        Face face = time < HOME_LANDING ? Face.ALARMED : shrug < 0.5 ? Face.DAZED : Face.SMUG;

        double contact = ease(time, 68, HOME_LANDING);
        if (contact > 0) {
            double width = 32 * Math.sqrt(contact);
            g.setColor(BLACK);
            g.fill(new Ellipse2D.Double(hipX - width / 2, ROOM_FLOOR - contact, width, 3 * contact));
        }
        SkuppsCinemaArt.draw(g, hipX, hipY, scale, -1.05 - (Math.PI * 2 - 1.05) * turn,
                light, pose, face, time > 94 && time < 100);
        if (time > HOME_LANDING && time < 107) {
            double dust = ease(time, HOME_LANDING, 90) * (1 - ease(time, 94, 107));
            skidDust(g, hipX - 2, ROOM_FLOOR, time, dust);
        }
    }

    private static Pose flailing(double time) {
        double swing = Math.sin(time / 5);
        return new Pose(new Point(-32 + swing * 6, -23 + swing * 8),
                new Point(24 - swing * 6, -33 - swing * 7),
                new Point(-18 - swing * 8, 16 + swing * 6),
                new Point(15 + swing * 9, 17 - swing * 6), SkuppsCinemaArt.AIRBORNE.headTilt());
    }

    private static void room(Graphics2D g, double signal) {
        fill(g, SHADOW, 13, 14, 294, 130);
        fill(g, DIM, 28, 27, 119, 58);
        fill(g, BLACK, 30, 29, 115, 54);
        fill(g, SHADOW, 32, 31, 111, 50);
        for (int i = 0; i < 10; i++) {
            int height = 11 + (i * 17 % 24);
            fill(g, BLACK, 33 + i * 11, 80 - height, 8, height);
            fill(g, DIM, 36 + i * 11, 83 - height, 1, 2);
        }
        fill(g, DIM, 87, 30, 2, 53);
        fill(g, DIM, 29, 64, 117, 2);
        fill(g, MID, 27, 83, 121, 2);

        g.setColor(DIM);
        g.fillPolygon(new int[]{24, 43, 74, 14}, new int[]{63, 63, 126, 126}, 4);
        fill(g, BLACK, 29, 64, 4, 59);
        fill(g, MID, 31, 66, 1, 55);
        g.setColor(MID);
        g.fillPolygon(new int[]{19, 25, 38, 45}, new int[]{66, 52, 52, 66}, 4);
        fill(g, BRIGHT, 20, 65, 24, 2);
        fill(g, BLACK, 23, 121, 16, 5);

        fill(g, BLACK, 214, 36, 65, 29);
        g.setColor(DIM);
        g.drawOval(234, 39, 23, 23);
        g.drawOval(242, 47, 7, 7);
        for (int y = 93; y <= 108; y += 5) {
            fill(g, DIM, 52, y, 44 - (y % 3) * 3, 3);
            fill(g, MID, 52, y, 20, 1);
        }
        fill(g, BLACK, 20, 113, 76, 11);
        fill(g, DIM, 20, 113, 76, 2);
        fill(g, MID, 51, 120, 45, 1);
        fill(g, DIM, 13, ROOM_FLOOR, 294, 20);
        fill(g, MID, 13, ROOM_FLOOR, 294, 1);
        g.setColor(SHADOW);
        g.fillPolygon(new int[]{81, 209, 245, 58}, new int[]{126, 126, 144, 144}, 4);
        for (int x = 26; x < 309; x += 42) {
            g.drawLine(x, 129, x - 8, 144);
        }
        if (signal > 0.26) {
            g.setColor(signal > 0.65 ? MID : DIM);
            g.fillPolygon(new int[]{249, 278, 295, 182}, new int[]{98, 99, 144, 144}, 4);
        }
        fill(g, BLACK, 202, 114, 94, 8);
        fill(g, MID, 202, 114, 94, 2);
        fill(g, BLACK, 209, 119, 5, 25);
        fill(g, BLACK, 281, 119, 5, 25);
    }

    private static void radio(Graphics2D g, String frequency, double turn, double light) {
        g.setColor(MID);
        g.draw(new QuadCurve2D.Double(271, 79, 284, 54, 291, 45));
        fill(g, BRIGHT, 290, 44, 4, 2);
        g.setColor(BLACK);
        g.fillRoundRect(201, 77, 94, 39, 9, 9);
        g.setColor(DIM);
        g.fillRoundRect(204, 79, 88, 34, 7, 7);
        fill(g, MID, 208, 79, 80, 2);
        fill(g, BLACK, 209, 83, 46, 13);
        text(g, frequency, 211, 86, 1, light > 0.3 ? WHITE : BRIGHT);
        g.setColor(light > 0.35 ? BRIGHT : MID);
        g.fillOval(SPEAKER_X - 12, SPEAKER_Y - 12, 25, 25);
        g.setColor(BLACK);
        g.fillOval(SPEAKER_X - 10, SPEAKER_Y - 10, 21, 21);
        for (int y = -6; y <= 6; y += 3) {
            fill(g, MID, SPEAKER_X - 7, SPEAKER_Y + y, 15, 1);
        }
        g.setColor(BLACK);
        g.fillOval(209, 98, 14, 14);
        g.setColor(BRIGHT);
        g.fillOval(211, 100, 10, 10);
        g.setColor(DIM);
        g.drawLine(215, 105, 215 + (int) Math.round(Math.cos(turn) * 3),
                105 - (int) Math.round(Math.sin(turn) * 3));
        fill(g, light > 0.55 ? WHITE : MID, 231, 103, 13, 2);
        fill(g, MID, 231, 107, 9, 1);
    }

    private static void wind(Graphics2D g, double time, double x, double y, double strength) {
        for (int i = 0; i < 18; i++) {
            double progress = (time * 1.8 + i * 15) % 191 / 191;
            double left = x - (168 + i % 4 * 13) * (1 - progress);
            double top = y + (i - 8.5) * 10 * (1 - progress) - Math.sin(progress * Math.PI) * 12;
            g.setColor(i % 5 == 0 ? BRIGHT : i % 2 == 0 ? MID : DIM);
            g.draw(new QuadCurve2D.Double(left, top, left + 6, top, left + 18 * strength, top + (y - top) / 15));
        }
        double lift = ease(time, 32, 118);
        if (lift > 0 && lift < 1) {
            drawRecord(g, 77 + (x - 77) * lift, 95 - 47 * Math.sin(lift * Math.PI), lift * 9, 1 - lift);
        }
    }

    private static void drawRecord(Graphics2D g, double x, double y, double angle, double scale) {
        Graphics2D record = (Graphics2D) g.create();
        record.translate(x, y);
        record.rotate(angle);
        record.scale(scale, scale);
        record.setColor(BLACK);
        record.fillOval(-12, -9, 24, 18);
        record.setColor(BRIGHT);
        record.drawOval(-12, -9, 24, 18);
        record.drawOval(-4, -3, 8, 6);
        record.dispose();
    }

    private static void vortex(Graphics2D g, double time, double x, double y, double rx, double ry) {
        g.setColor(BLACK);
        g.fill(new Ellipse2D.Double(x - rx, y - ry, 2 * rx, 2 * ry));
        for (int ring = 0; ring < 6; ring++) {
            double radius = 1 - ring * 0.16;
            double a = rx * radius;
            double b = ry * radius;
            double offset = ring * rx * 0.048;
            double angle = (time * 5 + ring * 52) % 360;
            g.setColor(ring % 2 == 0 ? MID : BRIGHT);
            g.setStroke(new BasicStroke(ring == 0 ? 2 : 1));
            g.draw(new Arc2D.Double(x + offset - a, y - b, 2 * a, 2 * b, angle, 266, Arc2D.OPEN));
            g.setColor(WHITE);
            g.draw(new Arc2D.Double(x + offset - a, y - b, 2 * a, 2 * b, angle + 31, 31, Arc2D.OPEN));
        }
        g.setStroke(new BasicStroke(1));
    }

    static void onAir(Graphics2D g, double time) {
        broadcastDeck(g);
        fill(g, BLACK, 190, 31, 84, 23);
        g.setColor(MID);
        g.drawRect(190, 31, 83, 23);
        fill(g, (int) time / 26 % 2 == 0 ? WHITE : MID, 196, 41, 3, 3);
        text(g, "ON AIR", 213, 39, 1, WHITE);

        double land = ease(time, 7, 31);
        double stand = ease(time, 41, 81);
        double poseShift = ease(time, 99, 123);
        double hipY = 115 - 100 * (1 - land) - 9 * stand - 5 * Math.sin(Math.PI * stand);
        if (time > 29 && time < 53) {
            skidDust(g, 84, 127, time * 0.6, 1 - ease(time, 32, 53));
        }
        Pose pose = SkuppsCinemaArt.AIRBORNE.toward(SkuppsCinemaArt.CROUCH, land)
                .toward(SkuppsCinemaArt.REST, stand).toward(SkuppsCinemaArt.SMIRK, poseShift);
        SkuppsCinemaArt.draw(g, 116 - 16 * (1 - land), hipY, 1.12, -0.58 * (1 - land),
                0.42, pose, poseShift > 0.5 ? Face.SMUG : Face.DAZED, time > 78 && time < 84);
    }

    static void broadcastDeck(Graphics2D g) {
        fill(g, SHADOW, 13, 14, 294, 130);
        g.setColor(DIM);
        g.fillPolygon(new int[]{89, 190, 284, 29}, new int[]{14, 14, 130, 130}, 4);
        for (int x = 31; x < 300; x += 38) {
            fill(g, BLACK, x, 96 - x % 17, 26, 34);
            fill(g, DIM, x + 5, 100, 10, 2);
        }
        g.setColor(MID);
        g.drawLine(232, 33, 232, 123);
        g.drawLine(210, 78, 254, 78);
        g.drawLine(215, 92, 248, 92);
        g.draw(new Arc2D.Double(199, 48, 66, 43, 22, 136, Arc2D.OPEN));
        fill(g, BLACK, 13, 129, 294, 15);
        fill(g, MID, 13, 130, 294, 2);
        for (int x = 17; x < 304; x += 15) {
            fill(g, DIM, x, 135, 8, 2);
        }
    }

    private static void skidDust(Graphics2D g, double x, double y, double time, double amount) {
        for (int i = 0; i < 6; i++) {
            double phase = (time * 0.43 + i * 5) % 27;
            g.setColor(i % 3 == 0 ? BRIGHT : MID);
            g.draw(new Line2D.Double(x - phase * 1.5, y - phase * amount / 6 - i % 3,
                    x - phase * 1.5 + (4 + i % 3) * amount, y - phase * amount / 6 - i % 3));
        }
    }
}
