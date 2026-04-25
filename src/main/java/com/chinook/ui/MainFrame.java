package com.chinook.ui;

import com.chinook.db.DatabaseManager;

import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {

    private JTabbedPane tabbedPane;

    public MainFrame() {
        setTitle("Chinook Music Store");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 600));

        initComponents();

        // Close DB on exit
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                DatabaseManager.getInstance().close()));
    }

    private void initComponents() {
        // Header panel
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(30, 30, 45));
        header.setPreferredSize(new Dimension(0, 55));

        JLabel title = new JLabel("  🎵  Chinook Music Store");
        title.setFont(new Font("SansSerif", Font.BOLD, 20));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JLabel subtitle = new JLabel("Digital Music Management System  ");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(new Color(180, 180, 200));
        header.add(subtitle, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // Tabbed pane
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.PLAIN, 13));

        tabbedPane.addTab("👥 Employees",     new EmployeesPanel());
        tabbedPane.addTab("🎵 Tracks",        new TracksPanel());
        tabbedPane.addTab("📊 Reports",       new ReportsPanel());
        tabbedPane.addTab("🔔 Notifications", new NotificationsPanel());
        tabbedPane.addTab("⭐ Recommendations", new RecommendationsPanel());

        // Reload reports tab when it's selected
        tabbedPane.addChangeListener(e -> {
            int idx = tabbedPane.getSelectedIndex();
            if (idx == 2) {
                ((ReportsPanel) tabbedPane.getComponentAt(idx)).loadReport();
            }
        });

        add(tabbedPane, BorderLayout.CENTER);
    }
}
