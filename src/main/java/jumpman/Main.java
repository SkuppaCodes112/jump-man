package jumpman;

import java.awt.Insets;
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
        GamePanel game = new GamePanel();
        JFrame window = new JFrame(Game.TITLE);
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
                game.pauseOnFocusLoss();
            }
        });
        window.pack();
        Insets border = window.getInsets();
        window.setMinimumSize(new java.awt.Dimension(
                Game.WIDTH + border.left + border.right,
                Game.HEIGHT + border.top + border.bottom));
        window.setLocationRelativeTo(null);
        window.setVisible(true);
        game.startLoop();
    }
}
