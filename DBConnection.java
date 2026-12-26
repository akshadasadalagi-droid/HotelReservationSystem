
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    // PostgreSQL connection details
    private static final String URL =
            "jdbc:postgresql://localhost:5432/hotel_db";

    private static final String USER = "postgres";

    // Replace with your PostgreSQL password
    private static final String PASSWORD = "abc123";

    // Method to connect to PostgreSQL
    public static Connection getConnection() {

        Connection con = null;

        try {

            con = DriverManager.getConnection(
                    URL, USER, PASSWORD);

            System.out.println(
                    "PostgreSQL Database Connected Successfully!");

        } catch (SQLException e) {

            System.out.println("Database Connection Failed!");
            System.out.println(e.getMessage());
        }

        return con;
    }
}
