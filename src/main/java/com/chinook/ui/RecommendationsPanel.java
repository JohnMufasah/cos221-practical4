package com.chinook.ui;

import com.chinook.db.DatabaseManager;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;

public class RecommendationsPanel extends JPanel {

    private JComboBox customerDropdown;
    private JLabel totalSpentLabel, totalPurchasesLabel, lastPurchaseLabel, favouriteGenreLabel;
    private DefaultTableModel recommendModel;
    private JTable recommendTable;

    private static final String[] REC_COLS = {"Track Name", "Artist", "Album", "Genre", "Price"};

    public RecommendationsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        initComponents();
        loadCustomers();
    }

    private void initComponents() {
        // Customer selector
        JPanel selectorPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        selectorPanel.setBorder(BorderFactory.createTitledBorder("Customer Selection"));
        selectorPanel.add(new JLabel("Select Customer:"));

        customerDropdown = new JComboBox();
        customerDropdown.setPreferredSize(new Dimension(280, 28));
        customerDropdown.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                String display = (value instanceof Object[])
                        ? ((Object[]) value)[1] + " " + ((Object[]) value)[2] + " (" + ((Object[]) value)[3] + ")"
                        : String.valueOf(value);
                return super.getListCellRendererComponent(list, display, index, isSelected, cellHasFocus);
            }
        });
        customerDropdown.addActionListener(e -> updateInsights());
        selectorPanel.add(customerDropdown);

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> { loadCustomers(); updateInsights(); });
        selectorPanel.add(refreshBtn);
        add(selectorPanel, BorderLayout.NORTH);

        // Split pane
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setResizeWeight(0.35);
        split.setDividerSize(6);
        split.setTopComponent(buildSummaryPanel());

        // Recommendations table
        JPanel recPanel = new JPanel(new BorderLayout(5, 5));
        recPanel.setBorder(BorderFactory.createTitledBorder(
                "Recommended Tracks (based on favourite genre - not yet purchased)"));
        recommendModel = new DefaultTableModel(REC_COLS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        recommendTable = new JTable(recommendModel);
        recommendTable.setRowHeight(28);
        recommendTable.setFont(new Font("SansSerif", Font.PLAIN, 13));
        recommendTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        recommendTable.getTableHeader().setBackground(new Color(30, 30, 45));
        recommendTable.getTableHeader().setForeground(Color.WHITE);
        recommendTable.setSelectionBackground(new Color(100, 149, 237));
        recommendTable.setGridColor(new Color(220, 220, 220));
        recommendTable.getColumnModel().getColumn(4).setMaxWidth(80);
        recommendTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                if (!sel) setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 255));
                return this;
            }
        });
        recPanel.add(new JScrollPane(recommendTable), BorderLayout.CENTER);
        split.setBottomComponent(recPanel);
        add(split, BorderLayout.CENTER);
    }

    private JPanel buildSummaryPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Customer Spending Summary"));
        panel.setBackground(new Color(250, 250, 255));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 20, 8, 20);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0; panel.add(makeStatLabel("Total Spent",     new Color(39, 174, 96)),  gbc);
        gbc.gridx = 1;                panel.add(makeStatLabel("Total Purchases", new Color(41, 128, 185)), gbc);
        gbc.gridx = 2;                panel.add(makeStatLabel("Last Purchase",   new Color(142, 68, 173)), gbc);
        gbc.gridx = 3;                panel.add(makeStatLabel("Favourite Genre", new Color(231, 76, 60)),  gbc);

        totalSpentLabel     = makeValueLabel("—");
        totalPurchasesLabel = makeValueLabel("—");
        lastPurchaseLabel   = makeValueLabel("—");
        favouriteGenreLabel = makeValueLabel("—");

        gbc.gridy = 1;
        gbc.gridx = 0; panel.add(totalSpentLabel,     gbc);
        gbc.gridx = 1; panel.add(totalPurchasesLabel, gbc);
        gbc.gridx = 2; panel.add(lastPurchaseLabel,   gbc);
        gbc.gridx = 3; panel.add(favouriteGenreLabel, gbc);
        return panel;
    }

    private JLabel makeStatLabel(String text, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 12));
        l.setForeground(color);
        return l;
    }

    private JLabel makeValueLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("SansSerif", Font.BOLD, 20));
        l.setForeground(new Color(30, 30, 45));
        return l;
    }

    private void loadCustomers() {
        customerDropdown.removeAllItems();
        String sql = "SELECT CustomerId, FirstName, LastName, Email FROM Customer ORDER BY LastName, FirstName";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                customerDropdown.addItem(new Object[]{
                        rs.getInt(1), rs.getString(2), rs.getString(3), rs.getString(4)
                });
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading customers:\n" + e.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateInsights() {
        Object[] selected = (Object[]) customerDropdown.getSelectedItem();
        if (selected == null) return;
        int customerId = (Integer) selected[0];
        loadSpendingSummary(customerId);
        String favGenre = loadFavouriteGenre(customerId);
        loadRecommendations(customerId, favGenre);
    }

    private void loadSpendingSummary(int customerId) {
        String sql = "SELECT SUM(i.Total) AS TotalSpent, COUNT(i.InvoiceId) AS TotalPurchases, "
                + "MAX(i.InvoiceDate) AS LastPurchase FROM Invoice i WHERE i.CustomerId = ?";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int purchases = rs.getInt("TotalPurchases");
                    double spent = rs.getDouble("TotalSpent");
                    String lastDate = rs.getString("LastPurchase");
                    totalSpentLabel.setText(purchases > 0 ? String.format("$%.2f", spent) : "$0.00");
                    totalPurchasesLabel.setText(String.valueOf(purchases));
                    lastPurchaseLabel.setText(lastDate != null ? lastDate.substring(0, 10) : "Never");
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private String loadFavouriteGenre(int customerId) {
        // Advanced SQL: multi-join aggregation to find most purchased genre
        String sql = "SELECT g.Name AS Genre, COUNT(il.TrackId) AS TrackCount "
                + "FROM Invoice i "
                + "JOIN InvoiceLine il ON i.InvoiceId = il.InvoiceId "
                + "JOIN Track t        ON il.TrackId  = t.TrackId "
                + "JOIN Genre g        ON t.GenreId   = g.GenreId "
                + "WHERE i.CustomerId  = ? "
                + "GROUP BY g.GenreId, g.Name "
                + "ORDER BY TrackCount DESC LIMIT 1";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String genre = rs.getString("Genre");
                    favouriteGenreLabel.setText(genre);
                    return genre;
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        favouriteGenreLabel.setText("—");
        return null;
    }

    private void loadRecommendations(int customerId, String favGenre) {
        recommendModel.setRowCount(0);
        if (favGenre == null) return;

        // Advanced SQL: NOT IN subquery to exclude already-purchased tracks
        String sql = "SELECT t.Name AS TrackName, ar.Name AS Artist, al.Title AS Album, "
                + "g.Name AS Genre, t.UnitPrice "
                + "FROM Track t "
                + "JOIN Genre  g  ON t.GenreId   = g.GenreId "
                + "JOIN Album  al ON t.AlbumId   = al.AlbumId "
                + "JOIN Artist ar ON al.ArtistId = ar.ArtistId "
                + "WHERE g.Name = ? "
                + "  AND t.TrackId NOT IN ("
                + "      SELECT il.TrackId FROM Invoice i "
                + "      JOIN InvoiceLine il ON i.InvoiceId = il.InvoiceId "
                + "      WHERE i.CustomerId = ?"
                + "  ) "
                + "ORDER BY RAND() LIMIT 50";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, favGenre);
            ps.setInt(2, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    recommendModel.addRow(new Object[]{
                            rs.getString("TrackName"), rs.getString("Artist"),
                            rs.getString("Album"), rs.getString("Genre"),
                            String.format("$%.2f", rs.getDouble("UnitPrice"))
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading recommendations:\n" + e.getMessage(),
                    "DB Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
