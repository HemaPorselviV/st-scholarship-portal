package miniProjectDEC26;
import java.awt.GridLayout;
import java.sql.*;
import javax.swing.*;

public class LoginFrame extends JFrame {
	private final JTextField userField = new JTextField();
	private final JPasswordField passField = new JPasswordField();
	
	public LoginFrame() {
		super("Scholarship System - Login");
		setLayout(new GridLayout(3, 2, 8, 8));
	    JButton login = new JButton("Login");
	    JButton register = new JButton("Register");
	    
	    add(new JLabel("Username"));
	    add(userField);
	    add(new JLabel("Password"));
	    add(passField);
	    add(login);
	    add(register);
	    
	    login.addActionListener(e -> login());
	    register.addActionListener(e -> new RegisterFrame().setVisible(true));

	    setSize(350, 150);
	    setLocationRelativeTo(null);
	    setDefaultCloseOperation(EXIT_ON_CLOSE);
	    }
	
	private void login() {
		String sql = "SELECT user_id, role FROM users WHERE username = ? AND password = ?";
		try (Connection con = DBConnection.getConnection();
				PreparedStatement ps = con.prepareStatement(sql)) {
	            ps.setString(1, userField.getText().trim());
	            ps.setString(2, new String(passField.getPassword()));
	            try (ResultSet rs = ps.executeQuery()) {
	            	if (rs.next()) {
	                    // Next steps: open the student or admin screen here
	            		if (rs.getString("role").equals("STUDENT")) {
	            		    new StudentFrame(rs.getInt("user_id")).setVisible(true);
	            		    dispose();
	            		} else {
	            			new AdminFrame().setVisible(true);
	            			dispose();}}else {
	                    JOptionPane.showMessageDialog(this, "Wrong username or password");
	                }
	            }
	        } catch (SQLException ex) {
	            JOptionPane.showMessageDialog(this, "Database error: " + ex.getMessage());
	        }
	    }

	    public static void main(String[] args) {
	        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
	    }
	}

