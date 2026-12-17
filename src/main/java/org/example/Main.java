package org.example;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

/**
 * Entry point for the Algo-Pac game.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Algo-Pac - Sorting Algorithms with Pac-Man");
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setResizable(false);

            GamePanel panel = new GamePanel();
            window.add(panel);
            window.pack();
            window.setLocationRelativeTo(null);
            window.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}