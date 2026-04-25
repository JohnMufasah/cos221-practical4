package com.chinook.ui;

import com.chinook.db.DatabaseManager;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.sql.*;

public class TracksPanel extends JPanel {

    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField searchField;

    private static final String[] COLUMNS = {
            "ID", "Track Name", "Album", "Artist", "Genre", "Media Type", "Duration", "Price"
    };

    public TracksPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        initComponents();
        loadTracks();
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new BorderLayout(10, 5));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.setBorder(BorderFactory.createTitledBorder("Search Tracks"));
        searchPanel.add(new JLabel("Search:"));
        searchField = new JTextField(25);
        searchPanel.add(searchField);
        JButton searchBtn = new JButton("Search");
        searchBtn.addActionListener(e -> loadTracks());
        searchPanel.add(searchBtn);
        JButton clearBtn = new JButton("Clear");
        clearBtn.addActionListener(e -> { searchField.setText(""); loadTracks(); });
        searchPanel.add(clearBtn);

        JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        JButton addBtn = new JButton("+ Add New Track");
        addBtn.setFont(new Font("SansSerif", Font.BOLD, 13));
        addBtn.setBackground(new Color(60, 140, 60));
        addBtn.setForeground(Color.WHITE);
        addBtn.setOpaque(true);
        addBtn.addActionListener(e -> openAddTrackDialog());
        actionPanel.add(addBtn);

        topPanel.add(searchPanel, BorderLayout.CENTER);
        topPanel.add(actionPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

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

        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        table.getColumnModel().getColumn(0).setWidth(0);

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
        refreshBtn.addActionListener(e -> loadTracks());
        statusPanel.add(refreshBtn);
        add(statusPanel, BorderLayout.SOUTH);
    }

    void loadTracks() {
        tableModel.setRowCount(0);
        String search = "%" + searchField.getText().trim() + "%";

        String sql = "SELECT t.TrackId, t.Name, al.Title AS Album, ar.Name AS Artist, "
                + "g.Name AS Genre, mt.Name AS MediaType, "
                + "CONCAT(FLOOR(t.Milliseconds/60000), 'm ', FLOOR((t.Milliseconds % 60000)/1000), 's') AS Duration, "
                + "t.UnitPrice "
                + "FROM Track t "
                + "LEFT JOIN Album al ON t.AlbumId = al.AlbumId "
                + "LEFT JOIN Artist ar ON al.ArtistId = ar.ArtistId "
                + "LEFT JOIN Genre g ON t.GenreId = g.GenreId "
                + "LEFT JOIN MediaType mt ON t.MediaTypeId = mt.MediaTypeId "
                + "WHERE t.Name LIKE ? OR ar.Name LIKE ? OR al.Title LIKE ? "
                + "ORDER BY t.Name LIMIT 500";

        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, search); ps.setString(2, search); ps.setString(3, search);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    tableModel.addRow(new Object[]{
                            rs.getInt("TrackId"), rs.getString("Name"),
                            rs.getString("Album"), rs.getString("Artist"),
                            rs.getString("Genre"), rs.getString("MediaType"),
                            rs.getString("Duration"),
                            String.format("$%.2f", rs.getDouble("UnitPrice"))
                    });
                }
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error loading tracks:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openAddTrackDialog() {
        JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Add New Track", true);
        dialog.setSize(480, 420);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 10, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0;
        form.add(new JLabel("Track Name: *"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JTextField nameField = new JTextField(20);
        form.add(nameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0;
        form.add(new JLabel("Composer:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JTextField composerField = new JTextField(20);
        form.add(composerField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0;
        form.add(new JLabel("Album: *"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JComboBox albumBox = new JComboBox();
        populateCombo(albumBox, "SELECT AlbumId, Title FROM Album ORDER BY Title");
        form.add(albumBox, gbc);

        gbc.gridx = 0; gbc.gridy = 3; gbc.weightx = 0;
        form.add(new JLabel("Genre: *"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JComboBox genreBox = new JComboBox();
        populateCombo(genreBox, "SELECT GenreId, Name FROM Genre ORDER BY Name");
        form.add(genreBox, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.weightx = 0;
        form.add(new JLabel("Media Type: *"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JComboBox mediaBox = new JComboBox();
        populateCombo(mediaBox, "SELECT MediaTypeId, Name FROM MediaType ORDER BY Name");
        form.add(mediaBox, gbc);

        gbc.gridx = 0; gbc.gridy = 5; gbc.weightx = 0;
        form.add(new JLabel("Duration (ms): *"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JTextField msField = new JTextField("240000");
        form.add(msField, gbc);

        gbc.gridx = 0; gbc.gridy = 6; gbc.weightx = 0;
        form.add(new JLabel("Unit Price: *"), gbc);
        gbc.gridx = 1; gbc.weightx = 1;
        JTextField priceField = new JTextField("0.99");
        form.add(priceField, gbc);

        dialog.add(form, BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton saveBtn = new JButton("Save Track");
        saveBtn.setBackground(new Color(60, 140, 60));
        saveBtn.setForeground(Color.WHITE);
        saveBtn.setOpaque(true);
        JButton cancelBtn = new JButton("Cancel");

        saveBtn.addActionListener(e -> {
            if (saveTrack(nameField, composerField, albumBox, genreBox, mediaBox, msField, priceField)) {
                dialog.dispose();
                loadTracks();
            }
        });
        cancelBtn.addActionListener(e -> dialog.dispose());
        btnPanel.add(cancelBtn);
        btnPanel.add(saveBtn);
        dialog.add(btnPanel, BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private void populateCombo(JComboBox box, String sql) {
        try (Connection conn = DatabaseManager.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                box.addItem(new String[]{rs.getString(1), rs.getString(2)});
            }
        } catch (SQLException e) { e.printStackTrace(); }

        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                String display = (value instanceof String[]) ? ((String[]) value)[1] : String.valueOf(value);
                return super.getListCellRendererComponent(list, display, index, isSelected, cellHasFocus);
            }
        });
    }

    private boolean saveTrack(JTextField nameField, JTextField composerField,
            JComboBox albumBox, JComboBox genreBox, JComboBox mediaBox,
            JTextField msField, JTextField priceField) {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Track name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        try {
            int albumId     = Integer.parseInt(((String[]) albumBox.getSelectedItem())[0]);
            int genreId     = Integer.parseInt(((String[]) genreBox.getSelectedItem())[0]);
            int mediaTypeId = Integer.parseInt(((String[]) mediaBox.getSelectedItem())[0]);
            int ms          = Integer.parseInt(msField.getText().trim());
            double price    = Double.parseDouble(priceField.getText().trim());
            String composer = composerField.getText().trim();

            int newId;
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT MAX(TrackId) + 1 FROM Track");
                 ResultSet rs = ps.executeQuery()) {
                rs.next(); newId = rs.getInt(1);
            }

            String insertSql = "INSERT INTO Track (TrackId, Name, AlbumId, MediaTypeId, GenreId, "
                    + "Composer, Milliseconds, Bytes, UnitPrice) VALUES (?, ?, ?, ?, ?, ?, ?, NULL, ?)";
            try (Connection conn = DatabaseManager.getInstance().getConnection();
                 PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, newId); ps.setString(2, name); ps.setInt(3, albumId);
                ps.setInt(4, mediaTypeId); ps.setInt(5, genreId);
                ps.setString(6, composer.isEmpty() ? null : composer);
                ps.setInt(7, ms); ps.setDouble(8, price);
                ps.executeUpdate();
            }
            JOptionPane.showMessageDialog(this, "Track \"" + name + "\" added!", "Success", JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Please enter valid numbers for duration and price.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, "Error saving track:\n" + e.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
        return false;
    }
}
