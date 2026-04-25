package com.chinook.ui;

import com.chinook.db.DatabaseManager;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EmployeesPanel extends JPanel {

    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField searchField;
    private List<Object[]> allRows = new ArrayList<Object[]>();

    private static final String[] COLUMNS = {
            "First Name", "Last Name", "Title", "City", "Country", "Phone", "Supervisor"
    };

    public EmployeesPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        initComponents();
        loadEmployees();
    }

    private void initComponents() {
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        filterPanel.setBorder(BorderFactory.createTitledBorder("Filter Employees"));
        filterPanel.add(new JLabel("Search by name or city:"));
        searchField = new JTextField(25);
        filterPanel.add(searchField);

        JButton filterBtn = new JButton("Filter");
        filterBtn.addActionListener(e -> applyFilter());
        filterPanel.add(filterBtn);

        JButton clearBtn = new JButton("Clear");
        clearBtn.addActionListener(e -> { searchField.setText(""); applyFilter(); });
        filterPanel.add(clearBtn);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilter(); }
            public void removeUpdate(DocumentEvent e) { applyFilter(); }
            public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        add(filterPanel, BorderLayout.NORTH);

        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(28);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(30, 30, 45));
        table.getTableHeader().setForeground(Color.WHITE);
        table.setSelectionBackground(new Color(100, 149, 237));
        table.setGridColor(new Color(220, 220, 220));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                if (!sel) setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 255));
                return this;
            }
        });

        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadEmployees());
        statusPanel.add(refreshBtn);
        add(statusPanel, BorderLayout.SOUTH);
    }

    private void loadEmployees() {
        allRows.clear();
        tableModel.setRowCount(0);

        String sql = "SELECT e.FirstName, e.LastName, e.Title, e.City, e.Country, e.Phone, "
                + "CONCAT(m.FirstName, ' ', m.LastName) AS Supervisor "
                + "FROM Employee e "
                + "LEFT JOIN Employee m ON e.ReportsTo = m.EmployeeId "
                + "ORDER BY e.LastName, e.FirstName";

        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String supervisor = rs.getString("Supervisor");
                Object[] row = {
                        rs.getString("FirstName"), rs.getString("LastName"),
                        rs.getString("Title"), rs.getString("City"),
                        rs.getString("Country"), rs.getString("Phone"),
                        supervisor != null ? supervisor : "— (Top Level)"
                };
                allRows.add(row);
            }
            applyFilter();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading employees:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void applyFilter() {
        String query = searchField.getText().trim().toLowerCase();
        tableModel.setRowCount(0);
        for (Object[] row : allRows) {
            String firstName = row[0] != null ? row[0].toString().toLowerCase() : "";
            String lastName  = row[1] != null ? row[1].toString().toLowerCase() : "";
            String city      = row[3] != null ? row[3].toString().toLowerCase() : "";
            if (query.isEmpty() || firstName.contains(query) || lastName.contains(query)
                    || (firstName + " " + lastName).contains(query) || city.contains(query)) {
                tableModel.addRow(row);
            }
        }
    }
}
