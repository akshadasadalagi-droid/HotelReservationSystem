import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Scanner;

public class Customer {

    public static void registerCustomer(Scanner sc) {

        System.out.println("\n========== CUSTOMER REGISTRATION ==========");

        System.out.print("Enter Customer Name: ");
        String name = sc.nextLine();

        System.out.print("Enter Phone Number: ");
        String phone = sc.nextLine();

        System.out.print("Enter Email Address: ");
        String email = sc.nextLine();

        String query = "INSERT INTO customers "
                + "(customer_name, phone, email) VALUES (?, ?, ?)";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) {
                System.out.println("Database connection failed.");
                return;
            }

            try (PreparedStatement ps = con.prepareStatement(
                    query, PreparedStatement.RETURN_GENERATED_KEYS)) {

                ps.setString(1, name);
                ps.setString(2, phone);
                ps.setString(3, email);

                int rows = ps.executeUpdate();

                if (rows > 0) {

                    try (ResultSet rs = ps.getGeneratedKeys()) {

                        if (rs.next()) {
                            System.out.println(
                                    "\nCustomer Registered Successfully!");
                            System.out.println(
                                    "Customer ID: " + rs.getInt(1));
                        }
                    }
                }
            }

        } catch (SQLException e) {
            System.out.println("Customer Registration Failed!");
            System.out.println(e.getMessage());
        }
    }
}