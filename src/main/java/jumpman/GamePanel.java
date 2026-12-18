package jumpman;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.LinkedHashSet;
import java.util.SequencedSet;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

final class GamePanel extends JPanel {
    private static final long STEP_NS = 1_000_000_000L / 60;

    private final Game game = new Game();
    private final SequencedSet<Integer> pressed = new LinkedHashSet<>();
    private final Timer timer = new Timer(8, event -> update());
    private long nextTick;
    private boolean windowFocused = true;
    private boolean jumpRequested;
    private boolean fireRequested;
    private double renderProgress = 1.0;

    GamePanel() {
        setBackground(Color.BLACK);
        setPreferredSize(new Dimension(Game.WIDTH * 3, Game.HEIGHT * 3));
        bind(KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
                KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S,
                KeyEvent.VK_SPACE, KeyEvent.VK_X, KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE, KeyEvent.VK_P, KeyEvent.VK_R);
    }

    void startLoop() {
        nextTick = System.nanoTime();
        timer.start();
    }

    void pauseOnFocusLoss() {
        windowFocused = false;
        pressed.clear();
        jumpRequested = false;
        fireRequested = false;
        game.pause();
        repaint();
    }

    void restoreFocus() {
        windowFocused = true;
    }

    private void update() {
        long now = System.nanoTime();
        // Limit catch-up after the window or JVM has stalled.
        nextTick = Math.max(nextTick, now - 4 * STEP_NS);
        while (nextTick <= now) {
            if (windowFocused) {
                int horizontal = direction(KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_RIGHT, KeyEvent.VK_D);
                int vertical = direction(KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_DOWN, KeyEvent.VK_S);
                boolean fire = fireRequested || pressed.contains(KeyEvent.VK_X);
                game.step(new Game.Input(horizontal, vertical, jumpRequested, fire));
            }
            jumpRequested = false;
            fireRequested = false;
            nextTick += STEP_NS;
        }
        renderProgress = Math.clamp(1.0 - (nextTick - now) / (double) STEP_NS, 0.0, 1.0);
        repaint();
    }

    private int direction(int negativeArrow, int negativeLetter, int positiveArrow, int positiveLetter) {
        for (int key : pressed.reversed()) {
            if (key == negativeArrow || key == negativeLetter) {
                return -1;
            }
            if (key == positiveArrow || key == positiveLetter) {
                return 1;
            }
        }
        return 0;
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
                            pressed.remove(key);
                        } else if (pressed.add(key)) {
                            keyPressed(key);
                        }
                    }
                });
            }
        }
    }

    private void keyPressed(int key) {
        switch (key) {
            case KeyEvent.VK_ENTER -> {
                switch (game.screen) {
                    case TITLE -> game.beginIntro();
                    case INTRO -> game.advanceIntro();
                    case LEVEL_TITLE -> game.dismissLevelTitle();
                    case DRAGON_TEASER -> game.advanceDragonTeaser();
                    case CLEARED, GAME_OVER -> game.start();
                    case LEVEL_CLEAR -> game.continueToNextLevel();
                    case PAUSED -> game.resume();
                    case PLAYING, DYING -> { }
                }
            }
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_P -> {
                if (game.screen == Game.Screen.INTRO && key == KeyEvent.VK_ESCAPE) {
                    game.start();
                } else if (game.screen == Game.Screen.DRAGON_TEASER && key == KeyEvent.VK_ESCAPE) {
                    game.finishLevel();
                } else if (game.screen == Game.Screen.LEVEL_TITLE && key == KeyEvent.VK_ESCAPE) {
                    game.dismissLevelTitle();
                } else if (game.screen == Game.Screen.PAUSED) {
                    game.resume();
                } else {
                    game.pause();
                }
                jumpRequested = false;
                fireRequested = false;
            }
            case KeyEvent.VK_R -> {
                jumpRequested = false;
                fireRequested = false;
                game.start();
            }
            case KeyEvent.VK_SPACE -> {
                if (game.screen == Game.Screen.INTRO) {
                    game.advanceIntro();
                } else if (game.screen == Game.Screen.DRAGON_TEASER) {
                    game.advanceDragonTeaser();
                } else if (game.screen == Game.Screen.LEVEL_TITLE) {
                    game.dismissLevelTitle();
                } else {
                    jumpRequested = game.screen == Game.Screen.PLAYING;
                }
            }
            case KeyEvent.VK_X -> fireRequested = game.screen == Game.Screen.PLAYING;
            default -> { }
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        int scale = Math.max(1, Math.min(getWidth() / Game.WIDTH, getHeight() / Game.HEIGHT));
        int width = scale * Game.WIDTH;
        int height = scale * Game.HEIGHT;
        Graphics2D pixels = (Graphics2D) graphics.create();
        pixels.translate((getWidth() - width) / 2, (getHeight() - height) / 2);
        pixels.scale(scale, scale);
        pixels.clipRect(0, 0, Game.WIDTH, Game.HEIGHT);
        pixels.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        double progress = game.screen == Game.Screen.PLAYING ? renderProgress : 1.0;
        PixelArt.draw(pixels, game, progress);
        pixels.dispose();
    }
}
