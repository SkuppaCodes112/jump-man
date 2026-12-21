package jumpman;

import java.util.List;

record Station(String frequency, Level level, String hint) {
    static final List<Station> ALL = List.of(
            new Station("13.7 FM", Level.SIGNAL_TOWER, "COLLECT CHIPS AND CLIMB"),
            new Station("22.4 FM", Level.RELAY_WORKS, "TAKE THE LOWER OR UPPER ROUTE"),
            new Station("34.8 FM", Level.STEAM_SHAFT, "CROSS AFTER THE STEAM CLEARS"),
            new Station("47.2 FM", Level.STATIC_YARD, "KEEP MOVING ON CRACKED DECKS"),
            new Station("55.6 FM", Level.ECHO_CORE, "FOLLOW THE SIGNAL PULSES"),
            new Station("66.3 FM", Level.DEAD_AIR, "PICK UP THE LASER"),
            new Station("74.8 FM", Level.SIGNAL_PRESS, "CROSS AS THE CRUSHERS RISE"),
            new Station("83.6 FM", Level.EMBER_RELAY, "WAIT FOR THE EMBERS TO COOL"),
            new Station("92.2 FM", Level.CARRIER_BAY, "BOARD WHEN A SHUTTLE DOCKS"),
            new Station("101.7 FM", Level.ANTENNA_KEEP, "COMBINE WHAT YOU LEARNED"),
            new Station("107.9 FM", Level.ANTENNA_ROOST, "GET PAST KILOHERTZ"));

    static Station at(int levelNumber) {
        return ALL.get(levelNumber - 1);
    }
}
