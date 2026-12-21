package jumpman;

import java.util.List;

record Level(String name, int spawnX, int exitX, int exitY, List<Platform> platforms,
             List<Ladder> ladders, List<Chip> chips, List<Sweeper> sweepers, List<Vent> vents,
             List<Spikes> spikes, Armory armory, List<Crusher> crushers, List<EmberDrop> embers) {
    private Level(String name, int spawnX, int exitX, int exitY, List<Platform> platforms,
                  List<Ladder> ladders, List<Chip> chips, List<Sweeper> sweepers, List<Vent> vents,
                  List<Spikes> spikes) {
        this(name, spawnX, exitX, exitY, platforms, ladders, chips, sweepers, vents, spikes, null, List.of());
    }

    private Level(String name, int spawnX, int exitX, int exitY, List<Platform> platforms,
                  List<Ladder> ladders, List<Chip> chips, List<Sweeper> sweepers, List<Vent> vents,
                  List<Spikes> spikes, Armory armory, List<Crusher> crushers) {
        this(name, spawnX, exitX, exitY, platforms, ladders, chips, sweepers, vents, spikes, armory, crushers, List.of());
    }

    // List platforms from the ground to the roof. Split decks use two platforms at the same height.
    static final Level SIGNAL_TOWER = new Level(
            "SIGNAL TOWER", 28, 291, 67,
            List.of(new Platform(14, 306, 184), new Platform(44, 306, 145),
                    new Platform(14, 274, 106), new Platform(151, 306, 67)),
            List.of(new Ladder(274, 145, 184), new Ladder(68, 106, 145), new Ladder(236, 67, 106)),
            List.of(new Chip(76, 176), new Chip(118, 137), new Chip(174, 98)),
            List.of(new Sweeper(104, 234, 184, 1.12, 45), new Sweeper(128, 232, 145, 1.18, 67),
                    new Sweeper(91, 196, 106, 1.20, 23), new Sweeper(248, 270, 67, 0.94, 6)),
            List.of(), List.of());

    static final Level RELAY_WORKS = new Level(
            "RELAY WORKS", 28, 214, 67,
            List.of(new Platform(14, 306, 184), new Platform(32, 133, 145), new Platform(167, 306, 145),
                    new Platform(14, 125, 106), new Platform(158, 287, 106), new Platform(14, 230, 67)),
            List.of(new Ladder(80, 145, 184), new Ladder(269, 106, 145), new Ladder(48, 67, 106),
                    new Ladder(190, 145, 184)),
            List.of(new Chip(64, 176), new Chip(208, 137), new Chip(104, 98), new Chip(192, 59)),
            List.of(new Sweeper(114, 233, 184, 1.12, 34), new Sweeper(205, 246, 145, 1.30, 12),
                    new Sweeper(178, 234, 106, 1.30, 31), new Sweeper(76, 99, 106, 1.05, 5),
                    new Sweeper(106, 172, 67, 1.30, 17)),
            List.of(), List.of());

    static final Level STEAM_SHAFT = new Level(
            "STEAM SHAFT", 28, 293, 68,
            List.of(new Platform(14, 306, 184), new Platform(85, 306, 142),
                    new Platform(14, 144, 100), new Platform(177, 270, 100), new Platform(205, 306, 68)),
            List.of(new Ladder(248, 142, 184), new Ladder(105, 100, 142), new Ladder(246, 68, 100)),
            List.of(new Chip(123, 176), new Chip(138, 134), new Chip(187, 92), new Chip(286, 60)),
            List.of(new Sweeper(156, 206, 184, 1.30, 18), new Sweeper(205, 226, 142, 1.32, 7),
                    new Sweeper(208, 228, 100, 1.18, 8)),
            List.of(new Vent(92, 184, 6), new Vent(172, 142, 54), new Vent(269, 68, 90)), List.of());

    static final Level STATIC_YARD = new Level(
            "STATIC YARD", 28, 294, 67,
            List.of(new Platform(14, 306, 184), new Platform(20, 101, 145),
                    new Platform(116, 158, 145, 54), new Platform(181, 306, 145),
                    new Platform(14, 277, 106), new Platform(45, 306, 67)),
            List.of(new Ladder(90, 145, 184), new Ladder(260, 106, 145), new Ladder(64, 67, 106)),
            List.of(new Chip(83, 176), new Chip(136, 137), new Chip(153, 98), new Chip(258, 59)),
            List.of(new Sweeper(207, 239, 145, 1.22, 8), new Sweeper(98, 133, 106, 1.27, 11),
                    new Sweeper(143, 199, 67, 1.34, 25)),
            List.of(), List.of(new Spikes(51, 69, 184), new Spikes(178, 197, 106)));

    static final Level ECHO_CORE = new Level(
            "ECHO CORE", 28, 30, 67,
            List.of(new Platform(14, 306, 184), new Platform(20, 104, 145),
                    new Platform(128, 175, 145, 32), new Platform(199, 306, 145),
                    new Platform(14, 138, 106), new Platform(173, 297, 106), new Platform(14, 306, 67)),
            List.of(new Ladder(241, 145, 184), new Ladder(64, 106, 145), new Ladder(249, 67, 106)),
            List.of(new Chip(109, 176), new Chip(152, 137), new Chip(184, 98),
                    new Chip(183, 59), new Chip(43, 59)),
            List.of(new Sweeper(141, 184, 184, 1.39, 12), new Sweeper(84, 111, 106, 1.37, 16),
                    new Sweeper(147, 169, 67, 1.46, 3)),
            List.of(new Vent(216, 145, 61), new Vent(214, 67, 31), new Vent(110, 67, 103)),
            List.of(new Spikes(78, 100, 184), new Spikes(207, 224, 106), new Spikes(61, 80, 67)));

    static final Level DEAD_AIR = new Level(
            "DEAD AIR", 27, 38, 67,
            List.of(new Platform(14, 306, 184), new Platform(20, 134, 145),
                    new Platform(158, 194, 145, 27), new Platform(218, 306, 145),
                    new Platform(20, 110, 106), new Platform(134, 172, 106, 23),
                    new Platform(197, 306, 106), new Platform(23, 306, 67)),
            List.of(new Ladder(279, 145, 184), new Ladder(54, 106, 145), new Ladder(282, 67, 106)),
            List.of(new Chip(151, 174), new Chip(176, 135), new Chip(38, 135),
                    new Chip(154, 96), new Chip(246, 96), new Chip(124, 57)),
            List.of(new Sweeper(77, 97, 106, 1.49, 8)),
            List.of(new Vent(164, 67, 57)),
            List.of(new Spikes(104, 124, 184), new Spikes(240, 260, 145),
                    new Spikes(214, 233, 106), new Spikes(211, 233, 67)),
            new Armory(54, 184, List.of(new Sentry(226, 184, -1, 86), new Sentry(91, 145, 1, 78),
                    new Sentry(264, 106, -1, 71), new Sentry(88, 67, 1, 64))), List.of());

    static final Level SIGNAL_PRESS = new Level(
            "SIGNAL PRESS", 29, 33, 67,
            List.of(new Platform(14, 306, 184), new Platform(18, 117, 145),
                    new Platform(144, 182, 145, 20), new Platform(206, 306, 145),
                    new Platform(22, 126, 106), new Platform(152, 189, 106, 18),
                    new Platform(214, 306, 106), new Platform(18, 306, 67)),
            List.of(new Ladder(278, 145, 184), new Ladder(43, 106, 145), new Ladder(285, 67, 106)),
            List.of(new Chip(172, 174), new Chip(293, 135), new Chip(161, 135), new Chip(32, 135),
                    new Chip(170, 96), new Chip(257, 96), new Chip(108, 57)),
            List.of(), List.of(),
            List.of(new Spikes(124, 146, 184), new Spikes(58, 76, 145),
                    new Spikes(83, 106, 106), new Spikes(240, 262, 67)),
            new Armory(41, 184, List.of(new Sentry(225, 184, -1, 74), new Sentry(93, 145, 1, 67),
                    new Sentry(274, 106, -1, 60), new Sentry(199, 67, -1, 56), new Sentry(72, 67, 1, 54))),
            List.of(new Crusher(74, 184, 46), new Crusher(247, 145, 13),
                    new Crusher(239, 106, 71), new Crusher(143, 67, 107)));

    static final Level EMBER_RELAY = new Level(
            "EMBER RELAY", 289, 290, 67,
            List.of(new Platform(14, 306, 184), new Platform(18, 116, 145),
                    new Platform(142, 180, 145, 18), new Platform(206, 306, 145),
                    new Platform(18, 129, 106), new Platform(154, 190, 106, 16),
                    new Platform(216, 306, 106), new Platform(18, 306, 67)),
            List.of(new Ladder(43, 145, 184), new Ladder(278, 106, 145), new Ladder(45, 67, 106)),
            List.of(new Chip(279, 174), new Chip(128, 174), new Chip(162, 135), new Chip(236, 135),
                    new Chip(279, 96), new Chip(171, 96), new Chip(78, 96), new Chip(250, 57)),
            List.of(), List.of(),
            List.of(new Spikes(171, 193, 184), new Spikes(73, 94, 145),
                    new Spikes(91, 110, 106), new Spikes(218, 240, 67)),
            new Armory(277, 184, List.of(new Sentry(87, 184, 1, 64), new Sentry(263, 145, -1, 57),
                    new Sentry(241, 106, 1, 56), new Sentry(61, 106, 1, 53),
                    new Sentry(82, 67, -1, 51), new Sentry(264, 67, -1, 48))),
            List.of(new Crusher(155, 67, 41)),
            List.of(new EmberDrop(260, 184, 56), new EmberDrop(222, 145, 19),
                    new EmberDrop(118, 106, 71), new EmberDrop(193, 67, 96)));

    static final Level CARRIER_BAY = new Level(
            "CARRIER BAY", 29, 30, 67,
            List.of(new Platform(14, 306, 184),
                    new Platform(19, 101, 145), new Platform(111, 141, 145, new Shuttle(67, 62, 16)),
                    new Platform(218, 306, 145),
                    new Platform(19, 114, 106), new Platform(125, 152, 106, new Shuttle(49, 52, 70)),
                    new Platform(214, 306, 106), new Platform(18, 306, 67)),
            List.of(new Ladder(282, 145, 184), new Ladder(43, 106, 145), new Ladder(285, 67, 106)),
            List.of(new Chip(147, 174), new Chip(264, 174), new Chip(288, 135),
                    new Chip(162, 135), new Chip(33, 135), new Chip(165, 96),
                    new Chip(268, 96), new Chip(217, 57), new Chip(49, 57)),
            List.of(), List.of(),
            List.of(new Spikes(100, 123, 184), new Spikes(66, 84, 106), new Spikes(100, 122, 67)),
            new Armory(42, 184, List.of(new Sentry(207, 184, -1, 55),
                    new Sentry(251, 145, 1, 55), new Sentry(62, 145, 1, 53),
                    new Sentry(100, 106, -1, 52), new Sentry(241, 106, -1, 50),
                    new Sentry(239, 67, 1, 49), new Sentry(70, 67, 1, 46))),
            List.of(new Crusher(191, 67, 44)),
            List.of(new EmberDrop(167, 184, 56), new EmberDrop(265, 106, 77), new EmberDrop(151, 67, 23)));

    static final Level ANTENNA_KEEP = new Level(
            "ANTENNA KEEP", 290, 292, 67,
            List.of(new Platform(14, 306, 184), new Platform(19, 104, 145),
                    new Platform(130, 166, 145, 16), new Platform(195, 306, 145),
                    new Platform(19, 116, 106), new Platform(123, 149, 106, new Shuttle(52, 48, 36)),
                    new Platform(212, 306, 106), new Platform(18, 306, 67)),
            List.of(new Ladder(43, 145, 184), new Ladder(279, 106, 145), new Ladder(42, 67, 106)),
            List.of(new Chip(272, 174), new Chip(207, 174), new Chip(62, 174), new Chip(148, 135),
                    new Chip(256, 135), new Chip(292, 96), new Chip(162, 96), new Chip(34, 96),
                    new Chip(163, 57), new Chip(238, 57)),
            List.of(), List.of(),
            List.of(new Spikes(172, 194, 184), new Spikes(216, 236, 145),
                    new Spikes(77, 96, 106), new Spikes(178, 200, 67)),
            new Armory(278, 184, List.of(new Sentry(231, 184, 1, 49), new Sentry(90, 184, 1, 46),
                    new Sentry(68, 145, -1, 49), new Sentry(267, 145, -1, 44),
                    new Sentry(237, 106, 1, 46), new Sentry(58, 106, 1, 43),
                    new Sentry(80, 67, -1, 43), new Sentry(268, 67, -1, 40))),
            List.of(new Crusher(88, 145, 51), new Crusher(143, 67, 97)),
            List.of(new EmberDrop(141, 184, 54), new EmberDrop(261, 106, 77), new EmberDrop(222, 67, 32)));

    static final Platform ROOST_BRIDGE = new Platform(56, 266, DragonFight.FLOOR);
    static final Level ANTENNA_ROOST = new Level(
            "ANTENNA ROOST", 26, DragonFight.SWITCH_X, DragonFight.FLOOR,
            List.of(new Platform(14, ROOST_BRIDGE.left(), DragonFight.FLOOR), ROOST_BRIDGE,
                    new Platform(ROOST_BRIDGE.right(), 306, DragonFight.FLOOR)),
            List.of(), List.of(), List.of(), List.of(), List.of(),
            new Armory(39, DragonFight.FLOOR, List.of()), List.of(),
            List.of(new EmberDrop(108, DragonFight.FLOOR, 58), new EmberDrop(247, DragonFight.FLOOR, 86)));

    record Armory(int x, int y, List<Sentry> sentries) {}
    record Sentry(int x, int y, int facing, int cooldown) {}

    record Platform(int left, int right, int y, int dropDelay, Shuttle shuttle) {
        Platform(int left, int right, int y) {
            this(left, right, y, 0);
        }

        Platform(int left, int right, int y, int dropDelay) {
            this(left, right, y, dropDelay, null);
        }

        Platform(int left, int right, int y, Shuttle shuttle) {
            this(left, right, y, 0, shuttle);
        }

        boolean canDrop() {
            return dropDelay > 0;
        }

        double travelAt(double tick) {
            return shuttle == null ? 0 : shuttle.travelAt(tick);
        }

        boolean supports(double x, int halfWidth, int tick) {
            double travel = travelAt(tick);
            return x + halfWidth > left + travel && x - halfWidth < right + travel;
        }
    }

    record Shuttle(int distance, int travelTicks, int offset) {
        private static final int HOLD_TICKS = 22;

        double travelAt(double tick) {
            int leg = HOLD_TICKS + travelTicks;
            double elapsed = (tick + offset) % (2 * leg);
            double progress = Math.clamp((elapsed % leg - HOLD_TICKS) / travelTicks, 0.0, 1.0);
            return distance * (elapsed < leg ? progress : 1 - progress);
        }
    }

    record Ladder(int x, int top, int bottom) {}
    record Chip(int x, int y) {}
    record Spikes(int left, int right, int y) {
        static final int HEIGHT = 6;
    }

    record Crusher(int x, int floor, int offset) {
        static final int HALF_WIDTH = 8;
        private static final int CYCLE_TICKS = 140;
        private static final int WARNING_START = 63;
        private static final int DROP_START = 86;
        private static final int DROP_END = 96;
        private static final int LIFT_START = 122;
        private static final int TRAVEL = 28;

        int top() {
            return floor - 35;
        }

        int warningAge(int tick) {
            int elapsed = elapsed(tick);
            return elapsed >= WARNING_START && elapsed < DROP_START ? elapsed - WARNING_START : -1;
        }

        boolean fullyRaised(int tick) {
            return bottom(tick) == floor - TRAVEL;
        }

        int bottom(int tick) {
            int elapsed = elapsed(tick);
            int raised = floor - TRAVEL;
            if (elapsed < DROP_START) {
                return raised;
            }
            if (elapsed < DROP_END) {
                return raised + TRAVEL * (elapsed - DROP_START) / (DROP_END - DROP_START);
            }
            if (elapsed < LIFT_START) {
                return floor;
            }
            return floor - TRAVEL * (elapsed - LIFT_START) / (CYCLE_TICKS - LIFT_START);
        }

        private int elapsed(int tick) {
            return Math.floorMod(tick + offset, CYCLE_TICKS);
        }
    }

    record EmberDrop(int x, int floor, int offset) {
        static final int RADIUS = 4;
        static final int BURN_HALF_WIDTH = 9;
        static final int BURN_HEIGHT = 5;
        private static final int CYCLE = 142;
        private static final int WARNING_START = 60;
        private static final int FALL_START = 86;
        private static final int LAND_AT = 104;
        private static final int COOL_AT = 128;
        private static final int TRAVEL = 28;

        enum Phase { IDLE, WARNING, FALLING, BURNING }

        Phase phase(int tick) {
            int age = age(tick);
            if (age < WARNING_START || age >= COOL_AT) {
                return Phase.IDLE;
            }
            if (age < FALL_START) {
                return Phase.WARNING;
            }
            return age < LAND_AT ? Phase.FALLING : Phase.BURNING;
        }

        int sourceY() {
            return floor - RADIUS - TRAVEL;
        }

        int fallingY(int tick) {
            double progress = (age(tick) - FALL_START) / (double) (LAND_AT - FALL_START);
            return sourceY() + (int) (TRAVEL * progress * progress);
        }

        private int age(int tick) {
            return Math.floorMod(tick + offset, CYCLE);
        }
    }

    record Sweeper(int left, int right, int y, double speed, int offset) {
        double x(double tick) {
            int range = right - left;
            double distance = (offset + tick * speed) % (2 * range);
            return left + range - Math.abs(range - distance);
        }
    }

    record Vent(int x, int y, int offset) {
        static final int HALF_WIDTH = 8;
        static final int STEAM_HEIGHT = 34;
        private static final int CYCLE_TICKS = 160;
        private static final int WARNING_START = 88;
        private static final int ACTIVE_START = 115;

        enum Phase { IDLE, WARNING, ACTIVE }

        Phase phase(int tick) {
            int elapsed = Math.floorMod(tick + offset, CYCLE_TICKS);
            if (elapsed < WARNING_START) {
                return Phase.IDLE;
            }
            return elapsed < ACTIVE_START ? Phase.WARNING : Phase.ACTIVE;
        }
    }
}
