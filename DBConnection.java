package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central place that hands out a JDBC Connection to the XAMPP MySQL database.
 * XAMPP default: user "root" with an EMPTY password.
 *
 * Syllabus: JDBC Part-1 (DriverManager, Connection).
 */
public class DBConnection {

    private static final String URL =
            "jdbc:mysql://localhost:3306/citizen_complaint_portal"
          + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "";   // XAMPP default = empty

    /** Opens and returns a new database connection. */
    public static Connection getConnection() throws SQLException {
        try {
            // Not strictly required for modern drivers, but safe.
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException(
                "MySQL JDBC driver not found. Add mysql-connector-j.jar to the project libraries.", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Quick self-test: run this class to check the DB connection. */
    public static void main(String[] args) {
        try (Connection c = getConnection()) {
            System.out.println("Connected to citizen_portal successfully! (catalog: " + c.getCatalog() + ")");
        } catch (SQLException e) {
            System.out.println("Connection FAILED: " + e.getMessage());
        }
    }
}
