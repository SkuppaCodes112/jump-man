package jumpman;

import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public final class Main {
    private Main() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::openWindow);
    }

    private static void openWindow() {
        GameData data = GameData.open();
        JFrame window = new JFrame(Game.TITLE);
        Display display = new Display(window);
        GamePanel game = new GamePanel(data, display::fullscreen);
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(game);
        window.setIconImage(PixelArt.icon());
        window.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent event) {
                game.restoreFocus();
            }

            @Override
            public void windowLostFocus(WindowEvent event) {
                if (!display.changing) {
                    game.pauseOnFocusLoss();
                }
            }
        });
        window.pack();
        Insets border = window.getInsets();
        window.setMinimumSize(new java.awt.Dimension(
                Game.WIDTH + border.left + border.right,
                Game.HEIGHT + border.top + border.bottom));
        window.setLocationRelativeTo(null);
        if (data.fullscreen()) {
            display.fullscreen(true);
        } else {
            window.setVisible(true);
        }
        game.startLoop();
    }

    private static final class Display {
        private final JFrame window;
        private Rectangle windowBounds;
        private int windowState;
        private boolean changing;

        private Display(JFrame window) {
            this.window = window;
        }

        private void fullscreen(boolean enabled) {
            if (window.isUndecorated() == enabled) {
                return;
            }
            Rectangle monitor = window.getGraphicsConfiguration().getBounds();
            if (enabled) {
                windowBounds = window.getBounds();
                windowState = window.getExtendedState();
            }
            changing = true;
            window.dispose();
            window.setUndecorated(enabled);
            window.setResizable(!enabled);
            window.setExtendedState(JFrame.NORMAL);
            window.setBounds(enabled ? monitor : windowBounds);
            window.setVisible(true);
            if (!enabled) {
                window.setExtendedState(windowState);
            }
            SwingUtilities.invokeLater(() -> changing = false);
        }
    }
}
