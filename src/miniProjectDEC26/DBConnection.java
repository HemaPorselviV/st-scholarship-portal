package miniProjectDEC26;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
public class DBConnection {
	private static final String URL = "jdbc:mysql://localhost:3306/scholarship_db";
	private static final String USER = "root";
	private static final String PASSWORD = "your_password";
	public static Connection getConnection() throws SQLException {
		return DriverManager.getConnection(URL, USER, PASSWORD);
		}
	public static void main(String[] args) {
		try (Connection con = getConnection();
				Statement st = con.createStatement();
	            ResultSet rs = st.executeQuery("SELECT scheme_name, amount FROM schemes")) {

	            System.out.println("Connected!");
	            while (rs.next()) {
	                System.out.println(rs.getString("scheme_name") + " - " + rs.getDouble("amount"));
	            }
	        } catch (SQLException e) {
	            System.out.println("Connection failed: " + e.getMessage());
	        }
	    }
	}

