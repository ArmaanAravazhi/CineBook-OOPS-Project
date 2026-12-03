package cinebook;

import cinebook.gui.MainFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                try {
                    UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
                } catch (Exception e) {
                    System.err.println("Could not set look and feel: " + e.getMessage());
                }
                MainFrame frame = new MainFrame();
                frame.start();
            }
        });
    }
}
