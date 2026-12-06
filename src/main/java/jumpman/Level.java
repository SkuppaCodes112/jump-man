package jumpman;

import java.util.List;

record Level(String name, int spawnX, int exitX, int exitY, List<Platform> platforms,
             List<Ladder> ladders, List<Chip> chips, List<Sweeper> sweepers) {
    // List platforms from the ground to the roof. Split decks use two platforms at the same height.
    static final Level SIGNAL_TOWER = new Level(
            "SIGNAL TOWER", 28, 291, 67,
            List.of(new Platform(14, 306, 184), new Platform(44, 306, 145),
                    new Platform(14, 274, 106), new Platform(151, 306, 67)),
            List.of(new Ladder(274, 145, 184), new Ladder(68, 106, 145), new Ladder(236, 67, 106)),
            List.of(new Chip(211, 176), new Chip(118, 137), new Chip(174, 98)),
            List.of(new Sweeper(104, 234, 184, 0.79, 45), new Sweeper(128, 232, 145, 0.90, 67),
                    new Sweeper(91, 196, 106, 0.84, 23), new Sweeper(248, 270, 67, 0.61, 6)));

    static final Level RELAY_WORKS = new Level(
            "RELAY WORKS", 28, 214, 67,
            List.of(new Platform(14, 306, 184), new Platform(32, 137, 145), new Platform(167, 306, 145),
                    new Platform(14, 125, 106), new Platform(152, 287, 106), new Platform(14, 230, 67)),
            List.of(new Ladder(80, 145, 184), new Ladder(269, 106, 145), new Ladder(48, 67, 106)),
            List.of(new Chip(64, 176), new Chip(208, 137), new Chip(104, 98), new Chip(192, 59)),
            List.of(new Sweeper(114, 233, 184, 0.86, 34), new Sweeper(207, 246, 145, 0.87, 12),
                    new Sweeper(178, 234, 106, 0.91, 31), new Sweeper(106, 172, 67, 0.96, 17)));

    record Platform(int left, int right, int y) {
        boolean supports(double x, int halfWidth) {
            return x + halfWidth > left && x - halfWidth < right;
        }
    }

    record Ladder(int x, int top, int bottom) {}
    record Chip(int x, int y) {}

    record Sweeper(int left, int right, int y, double speed, int offset) {
        double x(int tick) {
            int range = right - left;
            double distance = (offset + tick * speed) % (2 * range);
            return left + range - Math.abs(range - distance);
        }
    }
}
