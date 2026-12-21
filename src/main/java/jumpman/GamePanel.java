package jumpman;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.LinkedHashSet;
import java.util.SequencedSet;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import jumpman.GameData.Control;

final class GamePanel extends JPanel {
    private static final long STEP_NS = 1_000_000_000L / 60;

    private final Game game = new Game();
    private final GameData data;
    private final Consumer<Boolean> displayMode;
    private final Gamepad gamepad;
    private final ArcadeMusic music = new ArcadeMusic();
    private final GameMenu menu;
    private final SequencedSet<Integer> pressed = new LinkedHashSet<>();
    private final SequencedSet<Integer> gameplayKeys = new LinkedHashSet<>();
    private final Timer timer = new Timer(8, event -> update());
    private long nextTick;
    private boolean windowFocused = true;
    private boolean jumpRequested;
    private boolean fireRequested;
    private boolean playingWithPad;
    private double renderProgress = 1.0;
    private int activeSlot = -1;
    private String saveNotice = "";

    GamePanel(GameData data, Consumer<Boolean> displayMode) {
        this(data, displayMode, Gamepad.system());
    }

    GamePanel(GameData data, Consumer<Boolean> displayMode, Gamepad gamepad) {
        this.data = data;
        this.displayMode = displayMode;
        this.gamepad = gamepad;
        menu = new GameMenu(this, data);
        music.setVolume(data.volume());
        music.setSoundVolume(data.soundVolume());
        setBackground(Color.BLACK);
        setPreferredSize(new Dimension(Game.WIDTH * 3, Game.HEIGHT * 3));
        bind(KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
                KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE, KeyEvent.VK_F11);
        for (int letter = KeyEvent.VK_A; letter <= KeyEvent.VK_Z; letter++) {
            bind(letter);
        }
        for (int digit = KeyEvent.VK_0; digit <= KeyEvent.VK_9; digit++) {
            bind(digit);
        }
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event) && menu.open()) {
                    int scale = screenScale();
                    int x = Math.floorDiv(event.getX() - (getWidth() - scale * Game.WIDTH) / 2, scale);
                    int y = Math.floorDiv(event.getY() - (getHeight() - scale * Game.HEIGHT) / 2, scale);
                    menu.click(x, y);
                }
            }
        });
    }

    void startLoop() {
        nextTick = System.nanoTime();
        music.start();
        timer.start();
    }

    void pauseOnFocusLoss() {
        windowFocused = false;
        music.setFocused(false);
        pressed.clear();
        clearGameplayInput();
        if (game.screen == Game.Screen.PLAYING) {
            pauseGame();
        }
        repaint();
    }

    void restoreFocus() {
        windowFocused = true;
        music.setFocused(true);
    }

    private void update() {
        long now = System.nanoTime();
        // Limit catch-up after the window or JVM has stalled.
        nextTick = Math.max(nextTick, now - 4 * STEP_NS);
        while (nextTick <= now) {
            Gamepad.Frame pad = windowFocused ? handleGamepad(gamepad.poll()) : Gamepad.Frame.IDLE;
            if (windowFocused && (!menu.open() || game.screen == Game.Screen.TITLE)) {
                int horizontal = direction(Control.LEFT, Control.RIGHT);
                int vertical = direction(Control.UP, Control.DOWN);
                boolean fire = fireRequested || held(Control.FIRE) || pad.held(Gamepad.X);
                int previousTick = game.tick;
                game.step(new Game.Input(horizontal != 0 ? horizontal : pad.horizontal(),
                        vertical != 0 ? vertical : pad.vertical(),
                        jumpRequested || pad.pressed(Gamepad.A), held(Control.JUMP) || pad.held(Gamepad.A), fire));
                saveCompletion();
                if (game.tick != previousTick) {
                    for (var cue : game.feedback()) {
                        if (cue.tick() == game.tick) music.playEffect(cue.kind());
                    }
                }
                if (game.screen != Game.Screen.PLAYING) {
                    gameplayKeys.clear();
                }
            }
            jumpRequested = false;
            fireRequested = false;
            nextTick += STEP_NS;
        }
        Level signalLevel = switch (game.screen) {
            case LEVEL_TITLE, PLAYING, DYING, PAUSED, LEVEL_CLEAR -> game.level();
            default -> null;
        };
        music.setSignal(signalLevel, game.chipCount);
        renderProgress = Math.clamp(1.0 - (nextTick - now) / (double) STEP_NS, 0.0, 1.0);
        repaint();
    }

    private Gamepad.Frame handleGamepad(Gamepad.Frame pad) {
        if (pad.lost()) game.controllerHints = false;
        if (game.screen == Game.Screen.PLAYING && !menu.open()) {
            if (pad.lost() && playingWithPad) {
                pauseGame("CONTROLLER DISCONNECTED");
            } else if (pad.pressed(Gamepad.START)) {
                pauseGame();
            } else {
                playingWithPad |= pad.held() != 0;
                game.controllerHints |= pad.held() != 0;
                if (pad.pressed(Gamepad.Y)) {
                    game.pullBridgeSwitch();
                    saveCompletion();
                }
                return pad;
            }
        } else if (menu.open()) {
            menu.controllerInput(pad);
        } else if (pad.pressed(Gamepad.A)) {
            keyPressed(KeyEvent.VK_ENTER);
        } else if (pad.pressed(Gamepad.B)) {
            keyPressed(KeyEvent.VK_ESCAPE);
        }
        game.controllerHints |= pad.pressed() != 0;
        return Gamepad.Frame.IDLE;
    }

    boolean controllerConnected() {
        return gamepad.connected();
    }

    private int direction(Control negative, Control positive) {
        for (int key : gameplayKeys.reversed()) {
            Control action = data.action(key);
            if (action == negative) {
                return -1;
            }
            if (action == positive) {
                return 1;
            }
        }
        return 0;
    }

    private boolean held(Control control) {
        return gameplayKeys.stream().anyMatch(key -> data.action(key) == control);
    }

    private void bind(int... keys) {
        for (int key : keys) {
            for (boolean released : new boolean[]{false, true}) {
                KeyStroke stroke = KeyStroke.getKeyStroke(key, 0, released);
                getInputMap(WHEN_IN_FOCUSED_WINDOW).put(stroke, stroke);
                getActionMap().put(stroke, new AbstractAction() {
                    @Override
                    public void actionPerformed(ActionEvent event) {
                        if (released) {
                            gameplayKeys.remove(key);
                            if (pressed.remove(key) && key == KeyEvent.VK_F11) {
                                menu.displayChanged(toggleFullscreen());
                            }
                        } else if (pressed.add(key) && key != KeyEvent.VK_F11) {
                            game.controllerHints = false;
                            keyPressed(key);
                        }
                    }
                });
            }
        }
    }

    private void keyPressed(int key) {
        if (menu.open()) {
            menu.keyPressed(key);
            return;
        }
        if (key == KeyEvent.VK_R && game.practice) {
            startPractice(game.levelNumber());
            return;
        }
        if (key == KeyEvent.VK_R && activeSlot >= 0) {
            if (game.screen == Game.Screen.PLAYING) {
                pauseGame();
            }
            menu.restart();
            return;
        }
        if (game.screen == Game.Screen.PLAYING) {
            if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_P) {
                pauseGame();
            } else if (key == KeyEvent.VK_ENTER) {
                game.pullBridgeSwitch();
                saveCompletion();
            } else {
                Control action = data.action(key);
                if (action != null) {
                    gameplayKeys.add(key);
                    playingWithPad = false;
                }
                jumpRequested |= action == Control.JUMP;
                fireRequested |= action == Control.FIRE;
            }
            return;
        }
        switch (key) {
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                switch (game.screen) {
                    case INTRO -> game.advanceIntro();
                    case LEVEL_TITLE -> game.dismissLevelTitle();
                    case DRAGON_TEASER -> game.advanceDragonTeaser();
                    case ENDING -> game.advanceEnding();
                    case CLEARED, GAME_OVER -> leaveCompletedRun();
                    case LEVEL_CLEAR -> continuePlaying();
                    case TITLE, PAUSED, PLAYING, DYING, BRIDGE_COLLAPSE -> { }
                }
            }
            case KeyEvent.VK_ESCAPE -> {
                switch (game.screen) {
                    case INTRO -> game.start();
                    case DRAGON_TEASER -> game.finishLevel();
                    case ENDING -> game.finishEnding();
                    case LEVEL_TITLE -> game.dismissLevelTitle();
                    case CLEARED, GAME_OVER -> leaveCompletedRun();
                    case TITLE, PAUSED, PLAYING, DYING, LEVEL_CLEAR, BRIDGE_COLLAPSE -> { }
                }
            }
            default -> { }
        }
    }

    private void pauseGame() {
        pauseGame(saveNotice);
    }

    private void pauseGame(String notice) {
        clearGameplayInput();
        game.pause();
        menu.pause(notice);
    }

    private void clearGameplayInput() {
        gameplayKeys.clear();
        gamepad.neutralize();
        playingWithPad = false;
        game.controllerHints = false;
        jumpRequested = false;
        fireRequested = false;
    }

    void resumeGame() {
        clearGameplayInput();
        menu.close();
        game.resume();
    }

    boolean startNewSlot(int slot) {
        if (!data.saveSlot(slot, new Game().checkpoint())) {
            return false;
        }
        clearGameplayInput();
        activeSlot = slot;
        saveNotice = "";
        game.beginIntro();
        menu.close();
        return true;
    }

    boolean restartCurrentSlot() {
        if (activeSlot < 0 || !data.saveSlot(activeSlot, new Game().checkpoint())) {
            return false;
        }
        saveNotice = "";
        game.start();
        menu.close();
        return true;
    }

    void cancelRestart() {
        if (game.screen == Game.Screen.PAUSED) {
            menu.pause(saveNotice);
        } else {
            menu.close();
        }
    }

    void loadSlot(int slot, Game.Checkpoint checkpoint) {
        clearGameplayInput();
        activeSlot = slot;
        saveNotice = "";
        game.load(checkpoint);
        menu.close();
    }

    boolean saveProgress() {
        boolean saved = activeSlot >= 0 && data.saveSlot(activeSlot, game.checkpoint());
        saveNotice = saved ? "" : "COULD NOT SAVE GAME";
        return saved;
    }

    private void saveCompletion() {
        if (!game.takeCompletion()) return;
        boolean saved = game.practice ? data.recordPractice(game.levelNumber(), game.practiceTicks, game.score)
                : data.unlockThrough(game.levelNumber() + 1);
        if (!saved) saveNotice = "COULD NOT SAVE FREQUENCY PROGRESS";
    }

    boolean startPractice(int level) {
        if (level < 1 || level > data.unlockedLevel()) return false;
        clearGameplayInput();
        activeSlot = -1;
        saveNotice = "";
        game.startPractice(level);
        menu.close();
        return true;
    }

    boolean practicing() {
        return game.practice;
    }

    void retryPractice() {
        startPractice(game.levelNumber());
    }

    void returnToFrequencyMap() {
        int level = game.levelNumber();
        String notice = saveNotice;
        returnToTitle();
        menu.frequencyMap(level, notice);
    }

    private void leaveCompletedRun() {
        if (game.practice) returnToFrequencyMap();
        else returnToTitle();
    }

    private void continuePlaying() {
        if (game.practice) {
            returnToFrequencyMap();
        } else {
            game.continueToNextLevel();
            saveProgress();
        }
    }

    void returnToTitle() {
        clearGameplayInput();
        activeSlot = -1;
        saveNotice = "";
        game.returnToTitle();
        menu.title();
    }

    void quit() {
        var window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.dispatchEvent(new java.awt.event.WindowEvent(window, java.awt.event.WindowEvent.WINDOW_CLOSING));
        }
    }

    boolean toggleFullscreen() {
        if (!data.setFullscreen(!data.fullscreen())) {
            return false;
        }
        pressed.clear();
        clearGameplayInput();
        displayMode.accept(data.fullscreen());
        return true;
    }

    boolean setMusicVolume(int amount) {
        if (!data.setVolume(amount)) {
            return false;
        }
        music.setVolume(data.volume());
        return true;
    }

    boolean setSoundVolume(int amount) {
        if (!data.setSoundVolume(amount)) {
            return false;
        }
        music.setSoundVolume(data.soundVolume());
        return true;
    }

    void tuneMenu() {
        music.playEffect(GameFeedback.Kind.TUNE);
    }

    private int screenScale() {
        return Math.max(1, Math.min(getWidth() / Game.WIDTH, getHeight() / Game.HEIGHT));
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int scale = screenScale();
        int width = scale * Game.WIDTH;
        int height = scale * Game.HEIGHT;
        Graphics2D pixels = (Graphics2D) graphics.create();
        pixels.translate((getWidth() - width) / 2, (getHeight() - height) / 2);
        pixels.scale(scale, scale);
        pixels.clipRect(0, 0, Game.WIDTH, Game.HEIGHT);
        pixels.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double progress = switch (game.screen) {
            case PLAYING, INTRO, DRAGON_TEASER, ENDING -> windowFocused ? renderProgress : 1.0;
            default -> 1.0;
        };
        PixelArt.draw(pixels, game, progress, data);
        if (menu.open()) {
            menu.draw(pixels);
        }
        pixels.dispose();
    }
}
