package jumpman;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Standalone regression checks for the packaged Java game. */
public final class RefinementChecks {
    private static final Game.Input CLIMB_UP = new Game.Input(0, -1, false, false, false);

    private RefinementChecks() {}

    public static void main(String[] args) throws Exception {
        Path scratch = Files.createTempDirectory("skupps-refinement-");
        checkMovement();
        checkSaveRecovery(scratch.resolve("saves"));
        checkSound();
        SwingUtilities.invokeAndWait(() -> {
            try {
                checkPauseInput(scratch.resolve("input"));
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        System.out.println("Passed movement, Signal Tower onboarding, save recovery, audio, and pause input checks.");
    }

    private static void checkMovement() {
        double tap = jumpHeight(0);
        double medium = jumpHeight(4);
        double held = jumpHeight(60);
        check(tap > 8 && tap < 11 && medium > tap && medium < held, "tap and hold produce distinct heights");
        check(Math.abs(held - 31.2) < 0.0001, "full jump height preserves the existing platforms' clearance");

        Game game = playing();
        game.x = Level.SIGNAL_TOWER.ladders().getFirst().x();
        for (int tick = 0; tick < 9; tick++) game.step(CLIMB_UP);
        check(game.ladder != null, "climb begins at the ladder base");
        double feet = game.feet;
        game.step(new Game.Input(0, -1, true, true, false));
        check(game.ladder == null && game.feet < feet, "jump detaches Skupps from the ladder");
        game.step(CLIMB_UP);
        check(game.ladder == null, "held climb cannot cancel the jump");
        game.step(new Game.Input(0, 0, false, true, false));
        game.step(CLIMB_UP);
        check(game.ladder != null, "a fresh climb input reattaches midair");

        var chip = Level.SIGNAL_TOWER.chips().getFirst();
        var firstPatrol = Level.SIGNAL_TOWER.sweepers().getFirst();
        check(chip.x() + 10 < firstPatrol.left() && chip.y() < firstPatrol.y(),
                "the first collectible precedes the patrol on the opening deck");
    }

    private static Game playing() {
        Game game = new Game();
        game.start();
        game.dismissLevelTitle();
        return game;
    }

    private static double jumpHeight(int holdTicks) {
        Game game = playing();
        double floor = game.feet;
        double highest = floor;
        for (int tick = 0; tick < 60; tick++) {
            game.step(new Game.Input(0, 0, tick == 0, tick < holdTicks, false));
            highest = Math.min(highest, game.feet);
            if (game.grounded) return floor - highest;
        }
        throw new AssertionError("Jump did not return to the opening deck");
    }

    private static void checkSaveRecovery(Path directory) throws Exception {
        Files.createDirectory(directory);
        Path settings = directory.resolve("settings.properties");
        Files.writeString(settings, "volume=0\nJUMP=90\n");
        Path current = directory.resolve("slot-1.properties");
        Files.writeString(current, "level=1\nlives=3\nscore=100\nlaser=false\nchips=100\nsentries=\n");
        GameData data = new GameData(directory);
        check(data.volume() == 0 && data.soundVolume() == 0 && data.primary(GameData.Control.JUMP) == KeyEvent.VK_Z,
                "legacy muted settings and custom binding load");
        Game.Checkpoint older = data.loadSlot(0);
        check(older != null && older.score() == 100, "legacy checkpoint loads");
        Game.Checkpoint recent = new Game.Checkpoint(1, 2, 200, false, "110", "");
        check(data.saveSlot(0, recent) && recent.equals(data.loadSlot(0)), "new checkpoint takes precedence");
        Files.writeString(current, "level=broken\n");
        check(older.equals(data.loadSlot(0)), "a corrupted current file falls back to the previous valid save");
        check(data.saveSlot(0, recent), "saving after recovery repairs the current checkpoint");
        Files.writeString(current, "chips=bad\n");
        check(older.equals(data.loadSlot(0)), "a failed current file could not overwrite the recovery copy");
        Files.writeString(directory.resolve("slot-1.backup.properties"), "level=broken\n");
        check(data.loadSlot(0) == null && data.slotHasFiles(0), "damaged slot is distinguishable from an empty slot");

        check(data.setSoundVolume(45) && data.setVolume(35) && data.setReducedMotion(true), "new settings writes succeed");
        GameData loaded = new GameData(directory);
        check(loaded.volume() == 35 && loaded.soundVolume() == 45 && loaded.reducedMotion()
                && loaded.primary(GameData.Control.JUMP) == KeyEvent.VK_Z, "new settings round-trip without losing bindings");
    }

    private static void checkSound() {
        short[][] tower = ArcadeMusic.renderSignalTower();
        short[][] echo = ArcadeMusic.renderEchoCore();
        int samples = ArcadeMusic.renderLoop().length;
        checkTrack(tower, samples);
        checkTrack(echo, samples);
        check(!Arrays.deepEquals(tower, echo), "each layered station has its own sound");
        for (GameFeedback.Kind cue : GameFeedback.Kind.values()) {
            short[] effect = ArcadeMusic.renderEffect(cue);
            check(effect[0] == 0 && effect[effect.length - 1] == 0, "effect fades at both ends");
        }
    }

    private static void checkTrack(short[][] layers, int samples) {
        check(layers.length == 4, "a track has four layers");
        for (short[] layer : layers) check(layer.length == samples, "all layers share a clock");
        int[] peaks = new int[layers.length];
        for (int i = 0; i < samples; i++) {
            int mix = 0;
            for (int layer = 0; layer < layers.length; layer++) {
                int sample = layers[layer][i];
                peaks[layer] = Math.max(peaks[layer], Math.abs(sample));
                mix += sample;
            }
            check(Math.abs(mix) < Short.MAX_VALUE, "music layers have headroom");
        }
        for (int peak : peaks) check(peak > 100, "every generated layer contains audible samples");
    }

    private static void checkPauseInput(Path directory) throws ReflectiveOperationException {
        GameData data = new GameData(directory);
        check(data.bind(GameData.Control.JUMP, KeyEvent.VK_Z), "remap jump");
        check(data.bind(GameData.Control.FIRE, KeyEvent.VK_SPACE), "remap fire to the menu confirm key");

        GamePanel panel = new GamePanel(data, ignored -> {});
        var gameField = GamePanel.class.getDeclaredField("game");
        gameField.setAccessible(true);
        Game game = (Game) gameField.get(panel);
        panel.loadSlot(0, new Game.Checkpoint(11, 3, 0, true, "", ""));
        game.dismissLevelTitle();

        key(panel, KeyEvent.VK_ESCAPE, false);
        key(panel, KeyEvent.VK_ESCAPE, true);
        check(game.screen == Game.Screen.PAUSED, "pause opens after Escape");
        key(panel, KeyEvent.VK_SPACE, false);
        check(game.screen == Game.Screen.PLAYING, "Space confirms resume");
        tick(panel);
        check(game.combat.bolts.isEmpty(), "holding the menu confirmation must not fire");
        key(panel, KeyEvent.VK_SPACE, true);
        key(panel, KeyEvent.VK_SPACE, false);
        tick(panel);
        check(game.combat.bolts.stream().anyMatch(shot -> shot.playerShot), "a fresh gameplay press fires");
        key(panel, KeyEvent.VK_SPACE, true);
    }

    private static void key(GamePanel panel, int key, boolean released) {
        var action = panel.getActionMap().get(KeyStroke.getKeyStroke(key, 0, released));
        action.actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, "check"));
    }

    private static void tick(GamePanel panel) throws ReflectiveOperationException {
        var next = GamePanel.class.getDeclaredField("nextTick");
        var update = GamePanel.class.getDeclaredMethod("update");
        next.setAccessible(true);
        update.setAccessible(true);
        next.setLong(panel, System.nanoTime());
        update.invoke(panel);
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
