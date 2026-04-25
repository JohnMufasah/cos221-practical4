package com.chinook.ui;

import com.chinook.db.DatabaseManager;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ReportsPanel extends JPanel {

    private JTable table;
    private DefaultTableModel tableModel;
    private JLabel totalLabel;
    private JLabel statusLabel;

    private static final String[] COLUMNS = {"#", "Genre", "Total Revenue", "% of Total"};

    public ReportsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        initComponents();
        loadReport();
    }

    private void initComponents() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        JLabel titleLabel = new JLabel("Genre Revenue Report");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        headerPanel.add(titleLabel, BorderLayout.WEST);
        JButton refreshBtn = new JButton("Refresh Report");
        refreshBtn.addActionListener(e -> loadReport());
        headerPanel.add(refreshBtn, BorderLayout.EAST);
        add(headerPanel, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(30, 30, 45));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(100, 149, 237));
        table.setGridColor(new Color(220, 220, 220));
        table.getColumnModel().getColumn(0).setMaxWidth(45);

        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        table.getColumnModel().getColumn(2).setCellRenderer(rightRenderer);
        table.getColumnModel().getColumn(3).setCellRenderer(rightRenderer);

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                setHorizontalAlignment(col >= 2 ? SwingConstants.RIGHT : SwingConstants.LEFT);
                if (!sel) {
                    if (row == 0)      setBackground(new Color(255, 223, 100));
                    else if (row == 1) setBackground(new Color(220, 220, 220));
                    else if (row == 2) setBackground(new Color(220, 180, 130));
                    else setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 255));
                }
                return this;
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        footer.setBackground(new Color(240, 240, 250));
        footer.setBorder(BorderFactory.createEtchedBorder());
        totalLabel = new JLabel("Total Store Revenue: $0.00");
        totalLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        footer.add(totalLabel);
        statusLabel = new JLabel("");
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 12));
        statusLabel.setForeground(Color.GRAY);
        footer.add(statusLabel);
        add(footer, BorderLayout.SOUTH);
    }

    public void loadReport() {
        tableModel.setRowCount(0);
        statusLabel.setText("Loading...");

        String sql = "SELECT g.Name AS Genre, SUM(il.UnitPrice * il.Quantity) AS Revenue "
                + "FROM InvoiceLine il "
                + "JOIN Track t ON il.TrackId = t.TrackId "
                + "JOIN Genre g ON t.GenreId = g.GenreId "
                + "GROUP BY g.GenreId, g.Name "
                + "ORDER BY Revenue DESC";

        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            double grandTotal = 0;
            int rank = 1;
            List<Object[]> rows = new ArrayList<Object[]>();

            while (rs.next()) {
                double rev = rs.getDouble("Revenue");
                grandTotal += rev;
                rows.add(new Object[]{rank++, rs.getString("Genre"), rev});
            }

            for (Object[] row : rows) {
                double rev = (double) row[2];
                double pct = grandTotal > 0 ? (rev / grandTotal) * 100 : 0;
                tableModel.addRow(new Object[]{
                        row[0], row[1],
                        String.format("$%,.2f", rev),
                        String.format("%.1f%%", pct)
                });
            }

            totalLabel.setText(String.format("Total Store Revenue: $%,.2f  |  Genres: %d", grandTotal, rows.size()));
            statusLabel.setText("Generated at " + new SimpleDateFormat("HH:mm:ss").format(new Date()));

        } catch (SQLException e) {
            statusLabel.setText("Error loading report");
            JOptionPane.showMessageDialog(this, "Error loading report:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
