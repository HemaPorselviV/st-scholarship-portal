package miniProjectDEC26;

import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class StudentFrame extends JFrame {
    private final int userId;
    private final DefaultTableModel schemes = model("ID", "Scheme", "Amount");
    private final DefaultTableModel applied = model("Scheme", "Status", "Applied on");
    private final JTable schemeTable = new JTable(schemes);

    public StudentFrame(int userId) {
        super("Student Dashboard");
        this.userId = userId;

        JPanel tables = new JPanel(new GridLayout(2, 1, 8, 8));
        tables.add(titled(schemeTable, "Eligible schemes"));
        tables.add(titled(new JTable(applied), "My applications"));

        JButton apply = new JButton("Apply for selected scheme");
        apply.addActionListener(e -> apply());

        add(tables, BorderLayout.CENTER);
        add(apply, BorderLayout.SOUTH);

        setSize(600, 450);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        load();
    }

    private static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JScrollPane titled(JTable table, String title) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createTitledBorder(title));
        return pane;
    }

    private void load() {
        // Eligibility rules are checked by joining the student with each scheme
        String eligible =
            "SELECT s.scheme_id, s.scheme_name, s.amount FROM schemes s "
            + "JOIN students st ON st.course_level = s.course_level "
            + "WHERE st.user_id = ? AND st.st_certificate = TRUE "
            + "AND st.marks_percent >= s.min_marks AND st.family_income <= s.max_income"
            + " ORDER BY s.amount DESC";
        String mine =
            "SELECT s.scheme_name, a.status, a.applied_on FROM applications a "
            + "JOIN schemes s ON s.scheme_id = a.scheme_id "
            + "JOIN students st ON st.student_id = a.student_id "
            + "WHERE st.user_id = ?";

        try (Connection con = DBConnection.getConnection()) {
            fill(con, eligible, schemes);
            fill(con, mine, applied);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }

    private void fill(Connection con, String sql, DefaultTableModel table) throws SQLException {
        table.setRowCount(0);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    table.addRow(new Object[]{rs.getObject(1), rs.getObject(2), rs.getObject(3)});
                }
            }
        }
    }

    private void apply() {
        int row = schemeTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a scheme first");
            return;
        }
        String sql = "INSERT INTO applications (student_id, scheme_id, applied_on, score) "
                + "SELECT st.student_id, s.scheme_id, CURDATE(), "
                + "ROUND(0.7 * st.marks_percent + 30 * (1 - st.family_income / s.max_income), 2) "
                + "FROM students st JOIN schemes s ON s.scheme_id = ? "
                + "WHERE st.user_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, (Integer) schemes.getValueAt(row, 0));
            ps.setInt(2, userId);
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "Application submitted");
            load();
        } catch (SQLIntegrityConstraintViolationException ex) {
            JOptionPane.showMessageDialog(this, "You have already applied for this scheme");
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
        }
    }
}
