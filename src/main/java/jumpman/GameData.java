package jumpman;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Properties;

final class GameData {
    static final int SLOTS = 3;

    enum Control {
        LEFT("MOVE LEFT", KeyEvent.VK_LEFT, KeyEvent.VK_A),
        RIGHT("MOVE RIGHT", KeyEvent.VK_RIGHT, KeyEvent.VK_D),
        UP("CLIMB UP", KeyEvent.VK_UP, KeyEvent.VK_W),
        DOWN("CLIMB DOWN", KeyEvent.VK_DOWN, KeyEvent.VK_S),
        JUMP("JUMP", KeyEvent.VK_SPACE, 0),
        FIRE("FIRE", KeyEvent.VK_X, 0);

        final String label;
        final int primary;
        final int alternate;

        Control(String label, int primary, int alternate) {
            this.label = label;
            this.primary = primary;
            this.alternate = alternate;
        }
    }

    private static final Control[] CONTROLS = Control.values();
    private record Settings(boolean fullscreen, int music, int sound, boolean reducedMotion) {}
    record PracticeRecord(int bestTicks, int bestScore) {}

    private final Path directory;
    private Settings settings;
    private Properties progress;
    private int unlockedLevel;
    private EnumMap<Control, Integer> keys = defaults();

    static GameData open() {
        String appData = System.getenv("LOCALAPPDATA");
        Path base = appData == null || appData.isBlank() ? Path.of(System.getProperty("user.home")) : Path.of(appData);
        return new GameData(base.resolve("SkuppsJump"));
    }

    GameData(Path directory) {
        this.directory = directory;
        Properties file = read(directory.resolve("settings.properties"));
        int music = Math.clamp(integer(file, "volume", 45), 0, 100);
        int sound = Math.clamp(integer(file, "sound", music == 0 ? 0 : 55), 0, 100);
        settings = new Settings(Boolean.parseBoolean(file.getProperty("fullscreen")), music, sound,
                Boolean.parseBoolean(file.getProperty("reducedMotion")));
        progress = read(progressPath());
        unlockedLevel = Math.clamp(integer(progress, "unlocked", 1), 1, Station.ALL.size());
        int reached = unlockedLevel;
        for (int slot = 0; slot < SLOTS; slot++) {
            Game.Checkpoint checkpoint = loadSlot(slot);
            if (checkpoint != null) reached = Math.max(reached, checkpoint.levelNumber());
        }
        unlockThrough(reached);
        EnumMap<Control, Integer> stored = new EnumMap<>(Control.class);
        for (Control control : CONTROLS) {
            int key = integer(file, control.name(), control.primary);
            if (!assignable(key) || stored.containsValue(key)) {
                return;
            }
            stored.put(control, key);
        }
        keys = stored;
    }

    boolean fullscreen() {
        return settings.fullscreen();
    }

    int volume() {
        return settings.music();
    }

    int soundVolume() {
        return settings.sound();
    }

    boolean reducedMotion() {
        return settings.reducedMotion();
    }

    boolean setFullscreen(boolean enabled) {
        return saveSettings(new Settings(enabled, volume(), soundVolume(), reducedMotion()), keys);
    }

    boolean setVolume(int amount) {
        return saveSettings(new Settings(fullscreen(), Math.clamp(amount, 0, 100), soundVolume(), reducedMotion()), keys);
    }

    boolean setSoundVolume(int amount) {
        return saveSettings(new Settings(fullscreen(), volume(), Math.clamp(amount, 0, 100), reducedMotion()), keys);
    }

    boolean setReducedMotion(boolean enabled) {
        return saveSettings(new Settings(fullscreen(), volume(), soundVolume(), enabled), keys);
    }

    int primary(Control control) {
        return keys.get(control);
    }

    Control primaryAction(int key) {
        for (Control control : CONTROLS) {
            if (primary(control) == key) {
                return control;
            }
        }
        return null;
    }

    Control action(int key) {
        Control action = primaryAction(key);
        if (action == null) {
            for (Control control : CONTROLS) {
                if (control.alternate == key && primary(control) == control.primary) {
                    return control;
                }
            }
        }
        return action;
    }

    String bindingLabel(Control control) {
        String label = keyName(primary(control));
        if (control.alternate != 0 && action(control.alternate) == control) {
            label += " / " + keyName(control.alternate);
        }
        return label;
    }

    boolean bind(Control control, int key) {
        Control owner = primaryAction(key);
        if (!assignable(key) || (owner != null && owner != control)) {
            return false;
        }
        EnumMap<Control, Integer> updated = new EnumMap<>(keys);
        updated.put(control, key);
        return saveSettings(settings, updated);
    }

    boolean resetControls() {
        return saveSettings(settings, defaults());
    }

    static boolean assignable(int key) {
        return (key >= KeyEvent.VK_A && key <= KeyEvent.VK_Z && key != KeyEvent.VK_P && key != KeyEvent.VK_R)
                || (key >= KeyEvent.VK_0 && key <= KeyEvent.VK_9)
                || (key >= KeyEvent.VK_LEFT && key <= KeyEvent.VK_DOWN)
                || key == KeyEvent.VK_SPACE;
    }

    static String keyName(int key) {
        return switch (key) {
            case KeyEvent.VK_LEFT -> "LEFT";
            case KeyEvent.VK_RIGHT -> "RIGHT";
            case KeyEvent.VK_UP -> "UP";
            case KeyEvent.VK_DOWN -> "DOWN";
            case KeyEvent.VK_SPACE -> "SPACE";
            default -> Character.toString(key);
        };
    }

    Game.Checkpoint loadSlot(int slot) {
        Game.Checkpoint primary = checkpoint(read(slotPath(slot)));
        return primary == null ? checkpoint(read(backupPath(slot))) : primary;
    }

    int unlockedLevel() {
        return unlockedLevel;
    }

    boolean unlockThrough(int level) {
        unlockedLevel = Math.max(unlockedLevel, Math.clamp(level, 1, Station.ALL.size()));
        if (unlockedLevel == integer(progress, "unlocked", 1)) return true;
        Properties updated = new Properties();
        updated.putAll(progress);
        updated.setProperty("unlocked", Integer.toString(unlockedLevel));
        return writeProgress(updated);
    }

    PracticeRecord practiceRecord(int level) {
        int ticks = integer(progress, "time." + level, 0);
        int score = integer(progress, "score." + level, -1);
        return ticks > 0 && score >= 0 ? new PracticeRecord(ticks, score) : null;
    }

    boolean recordPractice(int level, int ticks, int score) {
        if (level < 1 || level > unlockedLevel || ticks <= 0 || score < 0) return false;
        PracticeRecord previous = practiceRecord(level);
        int bestTime = previous == null ? ticks : Math.min(ticks, previous.bestTicks());
        int bestScore = previous == null ? score : Math.max(score, previous.bestScore());
        if (previous != null && previous.bestTicks() == bestTime && previous.bestScore() == bestScore) return true;
        Properties updated = new Properties();
        updated.putAll(progress);
        updated.setProperty("unlocked", Integer.toString(unlockedLevel));
        updated.setProperty("time." + level, Integer.toString(bestTime));
        updated.setProperty("score." + level, Integer.toString(bestScore));
        return writeProgress(updated);
    }

    private boolean writeProgress(Properties updated) {
        if (!write(progressPath(), updated)) return false;
        progress = updated;
        return true;
    }

    boolean slotHasFiles(int slot) {
        return Files.exists(slotPath(slot)) || Files.exists(backupPath(slot));
    }

    private static Game.Checkpoint checkpoint(Properties file) {
        Game.Checkpoint checkpoint = new Game.Checkpoint(integer(file, "level", 0), integer(file, "lives", 0),
                integer(file, "score", -1), Boolean.parseBoolean(file.getProperty("laser")),
                file.getProperty("chips", ""), file.getProperty("sentries", ""));
        return checkpoint.valid() ? checkpoint : null;
    }

    boolean saveSlot(int slot, Game.Checkpoint checkpoint) {
        if (!checkpoint.valid()) {
            return false;
        }
        Properties file = new Properties();
        file.setProperty("level", Integer.toString(checkpoint.levelNumber()));
        file.setProperty("lives", Integer.toString(checkpoint.lives()));
        file.setProperty("score", Integer.toString(checkpoint.score()));
        file.setProperty("laser", Boolean.toString(checkpoint.laser()));
        file.setProperty("chips", checkpoint.chips());
        file.setProperty("sentries", checkpoint.sentries());
        Path slotFile = slotPath(slot);
        Properties previous = read(slotFile);
        if (checkpoint(previous) != null && !write(backupPath(slot), previous)) {
            return false;
        }
        if (!write(slotFile, file)) return false;
        unlockThrough(checkpoint.levelNumber());
        return true;
    }

    private Path slotPath(int slot) {
        return directory.resolve("slot-" + (slot + 1) + ".properties");
    }

    private Path backupPath(int slot) {
        return directory.resolve("slot-" + (slot + 1) + ".backup.properties");
    }

    private Path progressPath() {
        return directory.resolve("frequencies.properties");
    }

    private boolean saveSettings(Settings updated, EnumMap<Control, Integer> bindings) {
        Properties file = new Properties();
        file.setProperty("fullscreen", Boolean.toString(updated.fullscreen()));
        file.setProperty("volume", Integer.toString(updated.music()));
        file.setProperty("sound", Integer.toString(updated.sound()));
        file.setProperty("reducedMotion", Boolean.toString(updated.reducedMotion()));
        bindings.forEach((control, key) -> file.setProperty(control.name(), Integer.toString(key)));
        if (!write(directory.resolve("settings.properties"), file)) {
            return false;
        }
        settings = updated;
        keys = bindings;
        return true;
    }

    private static EnumMap<Control, Integer> defaults() {
        EnumMap<Control, Integer> result = new EnumMap<>(Control.class);
        for (Control control : CONTROLS) {
            result.put(control, control.primary);
        }
        return result;
    }

    private static Properties read(Path path) {
        Properties file = new Properties();
        try (var input = Files.newInputStream(path)) {
            file.load(input);
        } catch (IOException | IllegalArgumentException ignored) {
            file.clear();
        }
        return file;
    }

    private static int integer(Properties file, String key, int fallback) {
        try {
            return Integer.parseInt(file.getProperty(key));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private boolean write(Path path, Properties file) {
        try {
            Files.createDirectories(directory);
            Path temporary = Files.createTempFile(directory, "save-", ".tmp");
            try {
                try (var output = Files.newOutputStream(temporary)) {
                    file.store(output, "SKUPPS JUMP !");
                }
                try {
                    Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            return true;
        } catch (IOException ignored) {
            return false;
        }
    }
}
