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

public class NotificationsPanel extends JPanel {

    private JTable customerTable;
    private DefaultTableModel customerModel;
    private JTextField cSearchField;
    private List<Object[]> allCustomers = new ArrayList<Object[]>();

    private JTable inactiveTable;
    private DefaultTableModel inactiveModel;
    private JTextField inactiveSearch;
    private List<Object[]> allInactive = new ArrayList<Object[]>();

    private static final String[] CUST_COLS = {"ID", "First Name", "Last Name", "Email", "Phone", "Country"};
    private static final String[] INACTIVE_COLS = {"ID", "First Name", "Last Name", "Email", "Country", "Last Purchase"};

    public NotificationsPanel() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Customer Management", buildCrudPanel());
        tabs.addTab("Inactive Customers", buildInactivePanel());
        add(tabs, BorderLayout.CENTER);
        loadCustomers();
        loadInactive();
    }

    private JPanel buildCrudPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        searchBar.setBorder(BorderFactory.createTitledBorder("Search Customers"));
        cSearchField = new JTextField(25);
        cSearchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterCustomers(); }
            public void removeUpdate(DocumentEvent e) { filterCustomers(); }
            public void changedUpdate(DocumentEvent e) { filterCustomers(); }
        });
        searchBar.add(new JLabel("Search:"));
        searchBar.add(cSearchField);
        JButton clearBtn = new JButton("Clear");
        clearBtn.addActionListener(e -> { cSearchField.setText(""); filterCustomers(); });
        searchBar.add(clearBtn);
        panel.add(searchBar, BorderLayout.NORTH);

        customerModel = new DefaultTableModel(CUST_COLS, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        customerTable = new JTable(customerModel);
        styleTable(customerTable);
        customerTable.getColumnModel().getColumn(0).setMaxWidth(45);
        panel.add(new JScrollPane(customerTable), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));

        JButton addBtn = new JButton("Add Customer");
        addBtn.setBackground(new Color(60, 140, 60));
        addBtn.setForeground(Color.WHITE);
        addBtn.setOpaque(true);
        addBtn.addActionListener(e -> openCustomerDialog(null));

        JButton editBtn = new JButton("Edit Selected");
        editBtn.setBackground(new Color(60, 100, 200));
        editBtn.setForeground(Color.WHITE);
        editBtn.setOpaque(true);
        editBtn.addActionListener(e -> {
            int row = customerTable.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(panel, "Select a customer first.");
                return;
            }
            // Build Object[] from the table model row directly
            Object[] rowData = new Object[customerModel.getColumnCount()];
            for (int col = 0; col < customerModel.getColumnCount(); col++) {
                rowData[col] = customerModel.getValueAt(row, col);
            }
            openCustomerDialog(rowData);
        });

        JButton delBtn = new JButton("Delete Selected");
        delBtn.setBackground(new Color(200, 60, 60));
        delBtn.setForeground(Color.WHITE);
        delBtn.setOpaque(true);
        delBtn.addActionListener(e -> deleteSelectedCustomer());

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadCustomers());

        btnPanel.add(addBtn);
        btnPanel.add(editBtn);
        btnPanel.add(delBtn);
        btnPanel.add(refreshBtn);
        panel.add(btnPanel, BorderLayout.SOUTH);
        return panel;
    }

    private void loadCustomers() {
        allCustomers.clear();
        String sql = "SELECT CustomerId, FirstName, LastName, Email, Phone, Country FROM Customer ORDER BY LastName, FirstName";
        try (Connection c = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                allCustomers.add(new Object[]{
                        rs.getInt(1), rs.getString(2), rs.getString(3),
                        rs.getString(4), rs.getString(5), rs.getString(6)
                });
            }
        } catch (SQLException e) { showError("loading customers", e); }
        filterCustomers();
    }

    private void filterCustomers() {
        String q = cSearchField.getText().trim().toLowerCase();
        customerModel.setRowCount(0);
        for (Object[] row : allCustomers) {
            String combined = row[1] + " " + row[2] + " " + row[3] + " " + row[5];
            if (q.isEmpty() || combined.toLowerCase().contains(q)) customerModel.addRow(row);
        }
    }

    // existing is Object[]{id, firstName, lastName, email, phone, country} or null for new
    private void openCustomerDialog(final Object[] existing) {
        boolean isEdit = existing != null;
        JDialog dlg = new JDialog((Frame) SwingUtilities.getWindowAncestor(this),
                isEdit ? "Edit Customer" : "Add New Customer", true);
        dlg.setSize(420, 340);
        dlg.setLocationRelativeTo(this);
        dlg.setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(15, 15, 5, 15));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"First Name: *", "Last Name: *", "Email: *", "Phone:", "Country:"};
        final JTextField[] fields = new JTextField[5];
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0;
            form.add(new JLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1;
            fields[i] = new JTextField(20);
            // existing indices: 0=id, 1=firstName, 2=lastName, 3=email, 4=phone, 5=country
            if (isEdit && existing[i + 1] != null) {
                fields[i].setText(String.valueOf(existing[i + 1]));
            }
            form.add(fields[i], gbc);
        }
        dlg.add(form, BorderLayout.CENTER);

        JPanel btnP = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton save = new JButton(isEdit ? "Update" : "Save");
        save.setBackground(new Color(60, 140, 60));
        save.setForeground(Color.WHITE);
        save.setOpaque(true);
        JButton cancel = new JButton("Cancel");
        cancel.addActionListener(e -> dlg.dispose());

        save.addActionListener(e -> {
            String fn = fields[0].getText().trim();
            String ln = fields[1].getText().trim();
            String em = fields[2].getText().trim();
            if (fn.isEmpty() || ln.isEmpty() || em.isEmpty()) {
                JOptionPane.showMessageDialog(dlg, "First name, last name and email are required.");
                return;
            }
            try (Connection conn = DatabaseManager.getInstance().getConnection()) {
                if (isEdit) {
                    int id = (Integer) existing[0];
                    PreparedStatement ps = conn.prepareStatement(
                            "UPDATE Customer SET FirstName=?,LastName=?,Email=?,Phone=?,Country=? WHERE CustomerId=?");
                    ps.setString(1, fn); ps.setString(2, ln); ps.setString(3, em);
                    ps.setString(4, fields[3].getText().trim());
                    ps.setString(5, fields[4].getText().trim());
                    ps.setInt(6, id);
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(dlg, "Customer updated successfully.");
                } else {
                    PreparedStatement maxPs = conn.prepareStatement("SELECT MAX(CustomerId)+1 FROM Customer");
                    ResultSet rs = maxPs.executeQuery();
                    rs.next();
                    int newId = rs.getInt(1);
                    PreparedStatement ps = conn.prepareStatement(
                            "INSERT INTO Customer(CustomerId,FirstName,LastName,Email,Phone,Country) VALUES(?,?,?,?,?,?)");
                    ps.setInt(1, newId);
                    ps.setString(2, fn); ps.setString(3, ln); ps.setString(4, em);
                    ps.setString(5, fields[3].getText().trim());
                    ps.setString(6, fields[4].getText().trim());
                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(dlg, "Customer added successfully.");
                }
                dlg.dispose();
                loadCustomers();
            } catch (SQLException ex) { showError("saving customer", ex); }
        });

        btnP.add(cancel);
        btnP.add(save);
        dlg.add(btnP, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void deleteSelectedCustomer() {
        int row = customerTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a customer first."); return; }
        int id = (Integer) customerModel.getValueAt(row, 0);
        String name = customerModel.getValueAt(row, 1) + " " + customerModel.getValueAt(row, 2);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete customer \"" + name + "\"?\nThis cannot be undone.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM Customer WHERE CustomerId=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            loadCustomers();
        } catch (SQLException e) { showError("deleting customer", e); }
    }

    private JPanel buildInactivePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setBorder(BorderFactory.createTitledBorder("Customers with no invoices or last purchase > 2 years ago"));
        inactiveSearch = new JTextField(25);
        inactiveSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterInactive(); }
            public void removeUpdate(DocumentEvent e) { filterInactive(); }
            public void changedUpdate(DocumentEvent e) { filterInactive(); }
        });
        top.add(new JLabel("Search:"));
        top.add(inactiveSearch);
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.addActionListener(e -> loadInactive());
        top.add(refreshBtn);
        panel.add(top, BorderLayout.NORTH);

        inactiveModel = new DefaultTableModel(INACTIVE_COLS, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        inactiveTable = new JTable(inactiveModel);
        styleTable(inactiveTable);
        inactiveTable.getColumnModel().getColumn(0).setMaxWidth(45);

        inactiveTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(t, v, sel, foc, row, col);
                if (!sel) {
                    String last = String.valueOf(t.getValueAt(row, 5));
                    setBackground("Never".equals(last) ? new Color(255, 220, 220) :
                            (row % 2 == 0 ? Color.WHITE : new Color(245, 245, 255)));
                }
                return this;
            }
        });

        panel.add(new JScrollPane(inactiveTable), BorderLayout.CENTER);
        return panel;
    }

    private void loadInactive() {
        allInactive.clear();
        String sql = "SELECT c.CustomerId, c.FirstName, c.LastName, c.Email, c.Country, " +
                "MAX(i.InvoiceDate) AS LastPurchase " +
                "FROM Customer c LEFT JOIN Invoice i ON c.CustomerId = i.CustomerId " +
                "GROUP BY c.CustomerId, c.FirstName, c.LastName, c.Email, c.Country " +
                "HAVING LastPurchase IS NULL OR LastPurchase < DATE_SUB(NOW(), INTERVAL 2 YEAR) " +
                "ORDER BY LastPurchase ASC";
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String last = rs.getString("LastPurchase");
                allInactive.add(new Object[]{
                        rs.getInt("CustomerId"), rs.getString("FirstName"),
                        rs.getString("LastName"), rs.getString("Email"),
                        rs.getString("Country"),
                        last != null ? last.substring(0, 10) : "Never"
                });
            }
        } catch (SQLException e) { showError("loading inactive customers", e); }
        filterInactive();
    }

    private void filterInactive() {
        String q = inactiveSearch.getText().trim().toLowerCase();
        inactiveModel.setRowCount(0);
        for (Object[] row : allInactive) {
            String combined = row[1] + " " + row[2] + " " + row[3] + " " + row[4];
            if (q.isEmpty() || combined.toLowerCase().contains(q)) inactiveModel.addRow(row);
        }
    }

    private void styleTable(JTable t) {
        t.setRowHeight(28);
        t.setFont(new Font("SansSerif", Font.PLAIN, 13));
        t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        t.getTableHeader().setBackground(new Color(30, 30, 45));
        t.getTableHeader().setForeground(Color.WHITE);
        t.setSelectionBackground(new Color(100, 149, 237));
        t.setGridColor(new Color(220, 220, 220));
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable tbl, Object v,
                    boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, v, sel, foc, row, col);
                if (!sel) setBackground(row % 2 == 0 ? Color.WHITE : new Color(245, 245, 255));
                return this;
            }
        });
    }

    private void showError(String action, SQLException e) {
        JOptionPane.showMessageDialog(this, "Error " + action + ":\n" + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
    }
}
