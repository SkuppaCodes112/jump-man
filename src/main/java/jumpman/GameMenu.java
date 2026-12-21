package jumpman;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import jumpman.GameData.Control;

import static jumpman.PixelArt.BLACK;
import static jumpman.PixelArt.BRIGHT;
import static jumpman.PixelArt.DIM;
import static jumpman.PixelArt.MID;
import static jumpman.PixelArt.WHITE;
import static jumpman.PixelArt.centered;
import static jumpman.PixelArt.fill;
import static jumpman.PixelArt.text;

final class GameMenu {
    private enum Page { CLOSED, TITLE, LOAD, NEW_GAME, REPLACE, SETTINGS, CONTROLS, PAUSED, RESTART }

    private record Row(String label, String value, Runnable choose) {}

    private static final int ROW_HEIGHT = 16;
    private static final int LEFT = 29;
    private static final int WIDTH = 262;
    private final GamePanel panel;
    private final GameData data;
    private Page page = Page.CLOSED;
    private Page settingsBack;
    private List<Row> rows = List.of();
    private int selected;
    private int pendingSlot;
    private Control rebind;
    private String status = "";

    GameMenu(GamePanel panel, GameData data) {
        this.panel = panel;
        this.data = data;
        title();
    }

    boolean open() {
        return page != Page.CLOSED;
    }

    void title() {
        show(Page.TITLE);
        for (int slot = 0; slot < GameData.SLOTS; slot++) {
            if (data.loadSlot(slot) != null) {
                return;
            }
        }
        selected = 1;
    }

    void pause(String notice) {
        show(Page.PAUSED);
        status = notice.isEmpty() ? "SAVES RESUME AT THE LEVEL START" : notice;
    }

    void restart() {
        show(Page.RESTART);
    }

    void close() {
        show(Page.CLOSED);
    }

    void displayChanged(boolean saved) {
        if (!saved) {
            status = "COULD NOT SAVE DISPLAY MODE";
        }
        if (page == Page.SETTINGS) {
            refresh();
        }
    }

    void keyPressed(int key) {
        if (rebind != null) {
            captureBinding(key);
            return;
        }
        if (rows.isEmpty()) {
            return;
        }
        switch (key) {
            case KeyEvent.VK_UP -> moveSelection(-1);
            case KeyEvent.VK_DOWN -> moveSelection(1);
            case KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT -> adjust(key == KeyEvent.VK_RIGHT ? 1 : -1);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> rows.get(selected).choose().run();
            case KeyEvent.VK_ESCAPE -> back();
            case KeyEvent.VK_P -> {
                if (page == Page.PAUSED) {
                    panel.resumeGame();
                }
            }
            case KeyEvent.VK_R -> {
                if (page == Page.PAUSED) {
                    restart();
                }
            }
            default -> { }
        }
    }

    private void moveSelection(int direction) {
        selected = Math.floorMod(selected + direction, rows.size());
        panel.tuneMenu();
    }

    void click(int x, int y) {
        int index = (y - firstRow()) / ROW_HEIGHT;
        if (rebind == null && x >= LEFT && x < LEFT + WIDTH && y >= firstRow() && index < rows.size()) {
            selected = index;
            rows.get(index).choose().run();
        }
    }

    void draw(Graphics2D g) {
        int top = (Game.HEIGHT - cardHeight()) / 2;
        if (page != Page.TITLE) {
            Graphics2D shade = (Graphics2D) g.create();
            shade.setComposite(AlphaComposite.SrcOver.derive(0.65f));
            fill(shade, BLACK, 0, 0, Game.WIDTH, Game.HEIGHT);
            shade.dispose();
            fill(g, DIM, 23, top + 3, 278, cardHeight());
            fill(g, BLACK, 20, top, 278, cardHeight());
            g.setColor(MID);
            g.drawRect(20, top, 277, cardHeight() - 1);
            centered(g, heading(), top + 10, 2, WHITE);
        }
        for (int index = 0; index < rows.size(); index++) {
            Row row = rows.get(index);
            int y = firstRow() + index * ROW_HEIGHT;
            boolean active = index == selected;
            fill(g, active ? WHITE : DIM, LEFT, y, WIDTH, 14);
            var color = active ? BLACK : BRIGHT;
            text(g, row.label(), LEFT + 7, y + 4, 1, color);
            text(g, row.value(), LEFT + WIDTH - 7 - row.value().length() * 6, y + 4, 1, color);
        }
        int footer = firstRow() + rows.size() * ROW_HEIGHT;
        if (!status.isEmpty()) {
            centered(g, status, page == Page.TITLE ? 211 : footer + 5, 1, WHITE);
        }
        String controls = page == Page.TITLE ? "UP / DOWN SELECT   ENTER CONFIRM"
                : page == Page.SETTINGS ? "LEFT / RIGHT ADJUST   ESC BACK" : "ENTER CONFIRM   ESC BACK";
        if (page != Page.TITLE || status.isEmpty()) {
            centered(g, controls, page == Page.TITLE ? 211 : footer + 17, 1, BRIGHT);
        }
    }

    private int firstRow() {
        return page == Page.TITLE ? 143 : (Game.HEIGHT - cardHeight()) / 2 + 35;
    }

    private int cardHeight() {
        return rows.size() * ROW_HEIGHT + 70;
    }

    private String heading() {
        return switch (page) {
            case LOAD -> "SAVE SLOTS";
            case NEW_GAME -> "NEW GAME";
            case REPLACE -> "REPLACE SLOT " + (pendingSlot + 1);
            case SETTINGS -> "SETTINGS";
            case CONTROLS -> "CONTROLS";
            case PAUSED -> "PAUSED";
            case RESTART -> "RESTART RUN?";
            case CLOSED, TITLE -> "";
        };
    }

    private void show(Page next) {
        page = next;
        selected = 0;
        status = "";
        rebind = null;
        refresh();
    }

    private void refresh() {
        rows = switch (page) {
            case CLOSED -> List.of();
            case TITLE -> List.of(
                    new Row("CONTINUE", "SAVE SLOTS", () -> show(Page.LOAD)),
                    row("NEW GAME", () -> show(Page.NEW_GAME)),
                    row("SETTINGS", () -> settings(Page.TITLE)),
                    row("QUIT", panel::quit));
            case LOAD, NEW_GAME -> slotRows(page == Page.NEW_GAME);
            case REPLACE -> List.of(row("KEEP SAVE", () -> show(Page.NEW_GAME)),
                    row("START NEW GAME", () -> start(pendingSlot)));
            case SETTINGS -> List.of(
                    new Row("DISPLAY", data.fullscreen() ? "FULLSCREEN" : "WINDOWED", this::changeDisplay),
                    new Row("MUSIC VOLUME", volumeLabel(data.volume()),
                            () -> changeMusic(data.volume() == 100 ? -100 : 5)),
                    new Row("SOUND EFFECTS", volumeLabel(data.soundVolume()),
                            () -> changeSound(data.soundVolume() == 100 ? -100 : 5)),
                    new Row("REDUCED MOTION", data.reducedMotion() ? "ON" : "OFF", this::changeMotion),
                    row("CONTROLS", () -> show(Page.CONTROLS)),
                    row("BACK", () -> show(settingsBack)));
            case CONTROLS -> controlRows();
            case PAUSED -> List.of(
                    row("RESUME", panel::resumeGame),
                    row("SAVE GAME", () -> status = panel.saveProgress() ? "CHECKPOINT SAVED" : "COULD NOT SAVE GAME"),
                    row("SETTINGS", () -> settings(Page.PAUSED)),
                    row("SAVE AND EXIT", () -> {
                        if (panel.saveProgress()) {
                            panel.returnToTitle();
                        } else {
                            status = "COULD NOT SAVE GAME";
                        }
                    }));
            case RESTART -> List.of(row("KEEP PLAYING", panel::cancelRestart),
                    row("RESTART AND REPLACE SAVE", () -> {
                        if (!panel.restartCurrentSlot()) {
                            status = "COULD NOT SAVE GAME";
                        }
                    }));
        };
    }

    private static Row row(String label, Runnable choose) {
        return new Row(label, "", choose);
    }

    private List<Row> slotRows(boolean newGame) {
        List<Row> result = new ArrayList<>();
        for (int index = 0; index < GameData.SLOTS; index++) {
            int slot = index;
            Game.Checkpoint save = data.loadSlot(slot);
            String label = save == null ? (data.slotHasFiles(slot) ? "DAMAGED" : "EMPTY")
                    : save.bossArena() ? "BOSS  " + save.levelName() : "LV " + save.levelNumber() + "  " + save.levelName();
            result.add(new Row("SLOT " + (slot + 1), label, () -> chooseSlot(slot, newGame)));
        }
        result.add(row("BACK", this::title));
        return result;
    }

    private void chooseSlot(int slot, boolean newGame) {
        Game.Checkpoint save = data.loadSlot(slot);
        if (newGame && (save != null || data.slotHasFiles(slot))) {
            pendingSlot = slot;
            show(Page.REPLACE);
            status = "THIS REPLACES THE CHECKPOINT";
        } else if (newGame) {
            start(slot);
        } else if (save == null) {
            status = data.slotHasFiles(slot) ? "CHECKPOINT COULD NOT BE READ" : "THIS SLOT IS EMPTY";
        } else {
            panel.loadSlot(slot, save);
        }
    }

    private void start(int slot) {
        if (!panel.startNewSlot(slot)) {
            status = "COULD NOT SAVE GAME";
        }
    }

    private void settings(Page back) {
        settingsBack = back;
        show(Page.SETTINGS);
    }

    private void adjust(int direction) {
        if (page == Page.SETTINGS) {
            switch (selected) {
                case 0 -> changeDisplay();
                case 1 -> changeMusic(direction * 5);
                case 2 -> changeSound(direction * 5);
                case 3 -> changeMotion();
                default -> { }
            }
        }
    }

    private void changeDisplay() {
        status = panel.toggleFullscreen() ? "" : "COULD NOT SAVE SETTINGS";
        refresh();
    }

    private static String volumeLabel(int volume) {
        return volume == 0 ? "MUTED" : volume + "%";
    }

    private void changeMusic(int delta) {
        status = panel.setMusicVolume(data.volume() + delta) ? "" : "COULD NOT SAVE SETTINGS";
        refresh();
    }

    private void changeSound(int delta) {
        status = panel.setSoundVolume(data.soundVolume() + delta) ? "" : "COULD NOT SAVE SETTINGS";
        refresh();
    }

    private void changeMotion() {
        status = data.setReducedMotion(!data.reducedMotion()) ? "" : "COULD NOT SAVE SETTINGS";
        refresh();
    }

    private List<Row> controlRows() {
        List<Row> result = new ArrayList<>();
        for (Control control : Control.values()) {
            result.add(new Row(control.label, data.bindingLabel(control), () -> {
                rebind = control;
                status = "PRESS A KEY OR ESC TO CANCEL";
            }));
        }
        result.add(row("RESTORE DEFAULTS", () -> {
            status = data.resetControls() ? "DEFAULT CONTROLS RESTORED" : "COULD NOT SAVE SETTINGS";
            refresh();
        }));
        result.add(row("BACK", () -> show(Page.SETTINGS)));
        return result;
    }

    private void captureBinding(int key) {
        if (key == KeyEvent.VK_ESCAPE) {
            rebind = null;
            status = "";
        } else if (!GameData.assignable(key)) {
            status = "LETTERS NUMBERS ARROWS OR SPACE";
        } else if (data.primaryAction(key) != null && data.primaryAction(key) != rebind) {
            status = "KEY ALREADY IN USE";
        } else if (data.bind(rebind, key)) {
            rebind = null;
            status = "CONTROL SAVED";
            refresh();
        } else {
            status = "COULD NOT SAVE SETTINGS";
        }
    }

    private void back() {
        switch (page) {
            case LOAD, NEW_GAME -> title();
            case REPLACE -> show(Page.NEW_GAME);
            case CONTROLS -> show(Page.SETTINGS);
            case SETTINGS -> show(settingsBack);
            case PAUSED -> panel.resumeGame();
            case RESTART -> panel.cancelRestart();
            case CLOSED, TITLE -> { }
        }
    }
}
