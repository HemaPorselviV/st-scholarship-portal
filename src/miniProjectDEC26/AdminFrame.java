package miniProjectDEC26;

import java.awt.BorderLayout;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class AdminFrame extends JFrame {
    private final DefaultTableModel model = new DefaultTableModel(new String[]{
            "ID", "Student", "Scheme", "Marks %", "Income", "Score", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public AdminFrame() {
        super("Admin Dashboard");

        JButton approve = new JButton("Approve");
        JButton reject = new JButton("Reject");
        approve.addActionListener(e -> update("APPROVED"));
        reject.addActionListener(e -> update("REJECTED"));

        JPanel buttons = new JPanel();
        buttons.add(approve);
        buttons.add(reject);

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        setSize(800, 400);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        load();
    }

    private void load() {
        String sql =
            "SELECT a.application_id, st.full_name, s.scheme_name, st.marks_percent, "
            + "st.family_income, a.score, a.status FROM applications a "
            + "JOIN students st ON st.student_id = a.student_id "
            + "JOIN schemes s ON s.scheme_id = a.scheme_id "
            + "ORDER BY a.score DESC, a.applied_on";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            model.setRowCount(0);
            while (rs.next()) {
                Object[] row = new Object[7];
                for (int i = 0; i < 7; i++) {
                    row[i] = rs.getObject(i + 1);
                }
                model.addRow(row);
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private void update(String status) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an application first");
            return;
        }
        String sql = "UPDATE applications SET status = ? WHERE application_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, (Integer) model.getValueAt(row, 0));
            ps.executeUpdate();
            load();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }
}