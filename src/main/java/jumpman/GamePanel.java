package jumpman;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

final class GamePanel extends JPanel {
    private static final long STEP_NS = 1_000_000_000L / 60;

    private final Game game = new Game();
    private final Set<Integer> pressed = new HashSet<>();
    private final BufferedImage frame = new BufferedImage(Game.WIDTH, Game.HEIGHT, BufferedImage.TYPE_INT_RGB);
    private final Timer timer = new Timer(8, event -> update());
    private long nextTick;
    private boolean jumpRequested;

    GamePanel() {
        setBackground(Color.BLACK);
        setPreferredSize(new Dimension(Game.WIDTH * 3, Game.HEIGHT * 3));
        bind(KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_UP, KeyEvent.VK_DOWN,
                KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_W, KeyEvent.VK_S,
                KeyEvent.VK_SPACE, KeyEvent.VK_ENTER, KeyEvent.VK_ESCAPE, KeyEvent.VK_P, KeyEvent.VK_R);
    }

    void startLoop() {
        nextTick = System.nanoTime();
        timer.start();
    }

    void pauseOnFocusLoss() {
        pressed.clear();
        jumpRequested = false;
        game.pause();
        repaint();
    }

    private void update() {
        long now = System.nanoTime();
        // Limit catch-up after the window or JVM has stalled.
        nextTick = Math.max(nextTick, now - 4 * STEP_NS);
        while (nextTick <= now) {
            int horizontal = direction(KeyEvent.VK_RIGHT, KeyEvent.VK_D) - direction(KeyEvent.VK_LEFT, KeyEvent.VK_A);
            int vertical = direction(KeyEvent.VK_DOWN, KeyEvent.VK_S) - direction(KeyEvent.VK_UP, KeyEvent.VK_W);
            game.step(new Game.Input(horizontal, vertical, jumpRequested));
            jumpRequested = false;
            nextTick += STEP_NS;
        }
        repaint();
    }

    private int direction(int arrow, int letter) {
        return pressed.contains(arrow) || pressed.contains(letter) ? 1 : 0;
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
                    case TITLE, CLEARED, GAME_OVER -> game.start();
                    case LEVEL_CLEAR -> game.continueToNextLevel();
                    case PAUSED -> game.resume();
                    case PLAYING -> { }
                }
            }
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_P -> {
                if (game.screen == Game.Screen.PAUSED) {
                    game.resume();
                } else {
                    game.pause();
                }
                jumpRequested = false;
            }
            case KeyEvent.VK_R -> game.start();
            case KeyEvent.VK_SPACE -> jumpRequested = game.screen == Game.Screen.PLAYING;
            default -> { }
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D art = frame.createGraphics();
        PixelArt.draw(art, game);
        art.dispose();

        int scale = Math.max(1, Math.min(getWidth() / Game.WIDTH, getHeight() / Game.HEIGHT));
        int width = scale * Game.WIDTH;
        int height = scale * Game.HEIGHT;
        Graphics2D pixels = (Graphics2D) graphics.create();
        pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        pixels.drawImage(frame, (getWidth() - width) / 2, (getHeight() - height) / 2, width, height, null);
        pixels.dispose();
    }
}
