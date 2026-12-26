
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;

public class Hotel {

    public void displayRooms() {

        String query = "SELECT * FROM rooms ORDER BY room_number";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) {
                System.out.println("Database connection failed.");
                return;
            }

            try (PreparedStatement ps = con.prepareStatement(query);
                 ResultSet rs = ps.executeQuery()) {

                System.out.println("\n========== HOTEL ROOMS ==========");

                System.out.printf("%-10s %-15s %-12s %-15s%n",
                        "Room No.", "Room Type", "Price", "Availability");

                while (rs.next()) {
                    System.out.printf("%-10d %-15s %-12.2f %-15s%n",
                            rs.getInt("room_number"),
                            rs.getString("room_type"),
                            rs.getDouble("price"),
                            rs.getString("availability"));
                }
            }

        } catch (SQLException e) {
            System.out.println("Error displaying rooms: " + e.getMessage());
        }
    }

    public void searchAvailableRooms(Scanner sc) {

        System.out.println("\n========== SEARCH AVAILABLE ROOMS ==========");

        try {
            System.out.print("Enter Check-in Date (YYYY-MM-DD): ");
            LocalDate checkIn = LocalDate.parse(sc.nextLine());

            System.out.print("Enter Check-out Date (YYYY-MM-DD): ");
            LocalDate checkOut = LocalDate.parse(sc.nextLine());

            if (!checkOut.isAfter(checkIn)) {
                System.out.println("Check-out must be after check-in.");
                return;
            }

            if (checkIn.isBefore(LocalDate.now())) {
                System.out.println("Check-in date cannot be in the past.");
                return;
            }

            String query =
                "SELECT r.room_number, r.room_type, r.price " +
                "FROM rooms r " +
                "WHERE r.availability = 'Available' " +
                "AND NOT EXISTS (" +
                " SELECT 1 FROM bookings b " +
                " WHERE b.room_id = r.room_id " +
                " AND b.booking_status = 'Confirmed' " +
                " AND b.check_in < ? " +
                " AND b.check_out > ? " +
                ") ORDER BY r.room_number";

            try (Connection con = DBConnection.getConnection()) {

                if (con == null) {
                    System.out.println("Database connection failed.");
                    return;
                }

                try (PreparedStatement ps = con.prepareStatement(query)) {

                    ps.setDate(1, java.sql.Date.valueOf(checkOut));
                    ps.setDate(2, java.sql.Date.valueOf(checkIn));

                    try (ResultSet rs = ps.executeQuery()) {

                        System.out.println("\nAvailable Rooms:");

                        System.out.printf("%-12s %-15s %-15s%n",
                                "Room No.", "Room Type", "Price/Day");

                        boolean found = false;

                        while (rs.next()) {
                            found = true;

                            System.out.printf("%-12d %-15s %-15.2f%n",
                                    rs.getInt("room_number"),
                                    rs.getString("room_type"),
                                    rs.getDouble("price"));
                        }

                        if (!found) {
                            System.out.println(
                                    "No rooms available for the selected dates.");
                        }
                    }
                }
            }

            long days = ChronoUnit.DAYS.between(checkIn, checkOut);
            System.out.println("Total Stay: " + days + " day(s)");

        } catch (java.time.format.DateTimeParseException e) {
            System.out.println("Invalid date format. Use YYYY-MM-DD.");

        } catch (SQLException e) {
            System.out.println("Room search failed: " + e.getMessage());
        }
    }
}
