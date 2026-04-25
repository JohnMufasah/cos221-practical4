package com.chinook;

import com.chinook.ui.MainFrame;
import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        // Use system look and feel for a cleaner UI
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // Fall back to default
        }

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
