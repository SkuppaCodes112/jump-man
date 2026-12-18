package jumpman;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Polygon;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.fill;

final class DragonArt {
    private DragonArt() {}

    static void draw(Graphics2D g, int x, int y, double scale, int tick) {
        Graphics2D dragon = (Graphics2D) g.create();
        dragon.translate(x, y);
        dragon.scale(scale, scale);

        polygon(dragon, MID, 72, 81, 81, 36, 143, 4, 129, 27, 149, 43, 125, 45, 136, 65, 110, 63, 117, 82);
        polygon(dragon, DIM, 78, 76, 86, 39, 136, 12, 123, 27, 142, 41, 118, 40, 130, 61, 104, 57, 110, 77);
        dragon.setColor(MID);
        dragon.drawLine(87, 43, 123, 27);
        dragon.drawLine(87, 43, 118, 40);
        dragon.drawLine(87, 43, 104, 57);

        polygon(dragon, MID, 49, 45, 77, 41, 91, 51, 96, 72, 114, 81, 139, 77, 149, 92, 141, 103,
                94, 103, 70, 90, 60, 75, 58, 60);
        polygon(dragon, DIM, 76, 49, 86, 55, 93, 79, 111, 87, 138, 82, 144, 90, 137, 99,
                99, 99, 76, 84, 66, 66);
        polygon(dragon, BRIGHT, 55, 55, 66, 61, 71, 76, 84, 89, 105, 99, 92, 99, 73, 88, 59, 70);
        dragon.setColor(MID);
        dragon.drawLine(64, 69, 70, 67);
        dragon.drawLine(70, 79, 77, 76);
        dragon.drawLine(80, 88, 86, 84);
        dragon.drawLine(91, 94, 96, 90);

        polygon(dragon, MID, 37, 34, 39, 18, 54, 7, 52, 18, 49, 34);
        polygon(dragon, WHITE, 55, 35, 54, 20, 64, 8, 77, 5, 68, 17, 66, 36);
        polygon(dragon, MID, 60, 29, 61, 19, 70, 11, 66, 21, 64, 32);

        int jaw = tick / 7 % 4;
        polygon(dragon, BLACK, 10, 52, 64, 48, 71, 58 + jaw, 49, 70 + jaw, 22, 68 + jaw, 11, 61 + jaw);
        polygon(dragon, MID, 12, 58 + jaw, 31, 62 + jaw, 57, 57 + jaw, 66, 53 + jaw, 62, 61 + jaw,
                49, 68 + jaw, 23, 66 + jaw);
        polygon(dragon, BRIGHT, 4, 45, 15, 41, 27, 43, 38, 34, 55, 28, 73, 32, 83, 42,
                77, 51, 67, 55, 52, 52, 32, 58, 13, 57, 4, 53);
        polygon(dragon, MID, 5, 51, 18, 48, 33, 50, 56, 44, 75, 44, 68, 53, 51, 52, 30, 57, 11, 56);
        polygon(dragon, WHITE, 21, 55, 26, 55, 24, 61);
        polygon(dragon, WHITE, 34, 54, 39, 53, 37, 59);
        polygon(dragon, BLACK, 42, 40, 62, 35, 56, 43, 48, 45);
        fill(dragon, WHITE, 48, 39, 7, 2);
        fill(dragon, BLACK, 50, 38, 2, 4);
        fill(dragon, BLACK, 11, 46, 4, 2);
        fill(dragon, DIM, 58, 47, 4, 2);

        dragon.dispose();
    }

    private static void polygon(Graphics2D g, Color color, int... coordinates) {
        Polygon polygon = new Polygon();
        for (int i = 0; i < coordinates.length; i += 2) {
            polygon.addPoint(coordinates[i], coordinates[i + 1]);
        }
        g.setColor(color);
        g.fillPolygon(polygon);
    }
}
