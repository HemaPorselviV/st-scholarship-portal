package miniProjectDEC26;
import java.awt.GridLayout;
import java.sql.*;
import javax.swing.*;

public class RegisterFrame extends JFrame {
    private final JTextField userField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final JTextField nameField = new JTextField();
    private final JComboBox<String> levelBox = new JComboBox<>(new String[]{"UG", "PG", "PHD"});
    private final JTextField marksField = new JTextField();
    private final JTextField incomeField = new JTextField();
    private final JCheckBox certBox = new JCheckBox("I have an ST certificate");

    public RegisterFrame() {
        super("Student Registration");
        setLayout(new GridLayout(8, 2, 8, 8));
        JButton save = new JButton("Register");

        add(new JLabel("Username"));        add(userField);
        add(new JLabel("Password"));        add(passField);
        add(new JLabel("Full name"));       add(nameField);
        add(new JLabel("Course level"));    add(levelBox);
        add(new JLabel("Marks %"));         add(marksField);
        add(new JLabel("Family income"));   add(incomeField);
        add(new JLabel("Certificate"));     add(certBox);
        add(new JLabel());                  add(save);

        save.addActionListener(e -> register());

        setSize(420, 340);
        setLocationRelativeTo(null);
    }

    private void register() {
        String username = userField.getText().trim();
        String password = new String(passField.getPassword());
        String name = nameField.getText().trim();
        double marks, income;

        try {
            marks = Double.parseDouble(marksField.getText().trim());
            income = Double.parseDouble(incomeField.getText().trim());
        } catch (NumberFormatException ex) {
            show("Marks and income must be numbers");
            return;
        }
        if (username.isEmpty() || password.isEmpty() || name.isEmpty()
                || !(marks >= 0 && marks <= 100) || !(income >= 0)) {
            show("Fill all fields with valid values");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false); // save both rows or neither
            try (PreparedStatement user = con.prepareStatement(
                     "INSERT INTO users (username, password, role) VALUES (?, ?, 'STUDENT')",
                     Statement.RETURN_GENERATED_KEYS);
                 PreparedStatement student = con.prepareStatement(
                     "INSERT INTO students (user_id, full_name, course_level, marks_percent, "
                     + "family_income, st_certificate) VALUES (?, ?, ?, ?, ?, ?)")) {

                user.setString(1, username);
                user.setString(2, password);
                user.executeUpdate();

                try (ResultSet keys = user.getGeneratedKeys()) {
                    keys.next();
                    student.setInt(1, keys.getInt(1));
                }
                student.setString(2, name);
                student.setString(3, (String) levelBox.getSelectedItem());
                student.setDouble(4, marks);
                student.setDouble(5, income);
                student.setBoolean(6, certBox.isSelected());
                student.executeUpdate();

                con.commit();
                show("Registered. You can log in now.");
                dispose();
            } catch (SQLException ex) {
                con.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            show("Could not register: " + ex.getMessage());
        }
    }

    private void show(String message) {
        JOptionPane.showMessageDialog(this, message);
    }
}