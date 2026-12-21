package jumpman;

import java.awt.Graphics2D;
import java.util.Locale;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.SHADOW;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.centered;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class FrequencyMap {
    private static final int LEFT = 21;
    private static final int TOP = 49;
    private static final int WIDTH = 135;
    private static final int HEIGHT = 14;
    private static final int COLUMN = 143;
    private static final int ROW = 17;

    private FrequencyMap() {}

    static int hit(int x, int y) {
        int left = x - LEFT;
        int top = y - TOP;
        if (left < 0 || left >= 2 * COLUMN || top < 0 || left % COLUMN >= WIDTH || top % ROW >= HEIGHT) return -1;
        int index = top / ROW * 2 + left / COLUMN;
        return index < Station.ALL.size() ? index : -1;
    }

    static void draw(Graphics2D g, GameData data, int selected, boolean pad, String status) {
        fill(g, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
        fill(g, SHADOW, 12, 12, 296, 200);
        g.setColor(MID);
        g.drawRect(12, 12, 295, 199);
        centered(g, "FREQUENCY MAP", 22, 2, WHITE);
        g.drawLine(23, 41, 297, 41);
        for (int i = 0; i < Station.ALL.size(); i++) {
            int x = LEFT + i % 2 * COLUMN;
            int y = TOP + i / 2 * ROW;
            boolean open = i < data.unlockedLevel();
            var shade = i == selected ? WHITE : open ? DIM : BLACK;
            var ink = i == selected ? BLACK : open ? BRIGHT : MID;
            fill(g, shade, x, y, WIDTH, HEIGHT);
            text(g, Station.ALL.get(i).frequency(), x + 7, y + 4, 1, ink);
            text(g, open ? "OPEN" : "LOCKED", x + (open ? 106 : 94), y + 4, 1, ink);
        }
        Station station = Station.ALL.get(selected);
        centered(g, station.level().name(), 153, 1, WHITE);
        boolean unlocked = selected < data.unlockedLevel();
        var best = data.practiceRecord(selected + 1);
        String details = unlocked ? (best == null ? station.hint() : recordLabel(best)) : "REACH THIS LEVEL IN THE CAMPAIGN";
        centered(g, details, 165, 1, BRIGHT);
        if (!status.isEmpty()) centered(g, status, 180, 1, WHITE);
        centered(g, pad ? "A PRACTICE   B BACK" : "ENTER PRACTICE   ESC BACK", 195, 1, BRIGHT);
    }

    private static String recordLabel(GameData.PracticeRecord record) {
        int seconds = record.bestTicks() / 60;
        return String.format(Locale.ROOT, "BEST %dM %02dS   SCORE %d", seconds / 60, seconds % 60, record.bestScore());
    }
}
