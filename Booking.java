
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;
import java.math.BigDecimal;

public class Booking {

    // ==========================================
    // METHOD 1: BOOK A HOTEL ROOM
    // ==========================================

    public static void bookRoom(Scanner sc) {

        System.out.println("\n========== ROOM BOOKING ==========");

        try {
            System.out.print("Enter Customer ID: ");
            int customerId = Integer.parseInt(sc.nextLine());

            System.out.print("Enter Room Number: ");
            int roomNumber = Integer.parseInt(sc.nextLine());

            System.out.print("Enter Check-in Date (YYYY-MM-DD): ");
            LocalDate checkIn = LocalDate.parse(sc.nextLine());

            System.out.print("Enter Check-out Date (YYYY-MM-DD): ");
            LocalDate checkOut = LocalDate.parse(sc.nextLine());

            if (!checkOut.isAfter(checkIn)) {
                System.out.println(
                        "Check-out date must be after check-in date.");
                return;
            }

            if (checkIn.isBefore(LocalDate.now())) {
                System.out.println(
                        "Check-in date cannot be in the past.");
                return;
            }

            long days = ChronoUnit.DAYS.between(checkIn, checkOut);

            try (Connection con = DBConnection.getConnection()) {

                if (con == null) {
                    System.out.println("Database connection failed.");
                    return;
                }

                try {
                    con.setAutoCommit(false);

                    // 1. Check and lock selected room
                    String roomQuery =
                            "SELECT room_id, price FROM rooms "
                            + "WHERE room_number = ? FOR UPDATE";

                    int roomId;
                    BigDecimal price;

                    try (PreparedStatement ps =
                            con.prepareStatement(roomQuery)) {

                        ps.setInt(1, roomNumber);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next()) {
                                System.out.println("Room not found!");
                                con.rollback();
                                return;
                            }

                            roomId = rs.getInt("room_id");
                            price = rs.getBigDecimal("price");
                        }
                    }

                    // 2. Validate customer
                    String customerQuery =
                            "SELECT customer_id FROM customers "
                            + "WHERE customer_id = ?";

                    try (PreparedStatement ps =
                            con.prepareStatement(customerQuery)) {

                        ps.setInt(1, customerId);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next()) {
                                System.out.println("Customer ID not found!");
                                con.rollback();
                                return;
                            }
                        }
                    }

                    // 3. Check room availability
                    String availabilityQuery =
                            "SELECT booking_id FROM bookings "
                            + "WHERE room_id = ? "
                            + "AND booking_status = 'Confirmed' "
                            + "AND check_in < ? AND check_out > ?";

                    try (PreparedStatement ps =
                            con.prepareStatement(availabilityQuery)) {

                        ps.setInt(1, roomId);
                        ps.setDate(2,
                                java.sql.Date.valueOf(checkOut));
                        ps.setDate(3,
                                java.sql.Date.valueOf(checkIn));

                        try (ResultSet rs = ps.executeQuery()) {

                            if (rs.next()) {
                                System.out.println(
                                        "Sorry! This room is already booked "
                                        + "for these dates.");
                                con.rollback();
                                return;
                            }
                        }
                    }

                    // 4. Calculate booking amount
                    BigDecimal totalAmount =
                            price.multiply(BigDecimal.valueOf(days));

                    // 5. Insert booking
                    String insertQuery =
                            "INSERT INTO bookings "
                            + "(customer_id, room_id, check_in, check_out, "
                            + "total_amount, booking_status) "
                            + "VALUES (?, ?, ?, ?, ?, 'Confirmed')";

                    try (PreparedStatement ps =
                            con.prepareStatement(
                                    insertQuery,
                                    Statement.RETURN_GENERATED_KEYS)) {

                        ps.setInt(1, customerId);
                        ps.setInt(2, roomId);
                        ps.setDate(3,
                                java.sql.Date.valueOf(checkIn));
                        ps.setDate(4,
                                java.sql.Date.valueOf(checkOut));
                        ps.setBigDecimal(5, totalAmount);

                        ps.executeUpdate();

                        try (ResultSet rs = ps.getGeneratedKeys()) {

                            if (rs.next()) {

                                int bookingId = rs.getInt(1);

                                con.commit();

                                System.out.println(
                                        "\nRoom Booked Successfully!");

                                System.out.println(
                                        "Booking ID: " + bookingId);
                                System.out.println(
                                        "Customer ID: " + customerId);
                                System.out.println(
                                        "Room Number: " + roomNumber);
                                System.out.println(
                                        "Check-in: " + checkIn);
                                System.out.println(
                                        "Check-out: " + checkOut);
                                System.out.println(
                                        "Total Days: " + days);
                                System.out.println(
                                        "Price per Day: Rs. " + price);
                                System.out.println(
                                        "Total Amount: Rs. " + totalAmount);
                                System.out.println(
                                        "Booking Status: Confirmed");
                            }
                        }
                    }

                } catch (SQLException e) {

                    con.rollback();
                    System.out.println(
                            "Booking Failed: " + e.getMessage());

                } finally {
                    con.setAutoCommit(true);
                }
            }

        } catch (NumberFormatException e) {

            System.out.println(
                    "Please enter valid numeric IDs and room numbers.");

        } catch (java.time.format.DateTimeParseException e) {

            System.out.println(
                    "Invalid date! Use YYYY-MM-DD format.");

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " + e.getMessage());
        }
    }


    // ==========================================
    // METHOD 2: DISPLAY BOOKING HISTORY
    // ==========================================

    public static void displayBookings() {

        String query =
                "SELECT b.booking_id, c.customer_name, c.phone, "
                + "r.room_number, r.room_type, "
                + "b.check_in, b.check_out, "
                + "b.total_amount, "
                + "COALESCE(SUM(p.amount), 0) AS total_paid, "
                + "b.booking_status "
                + "FROM bookings b "
                + "JOIN customers c ON b.customer_id = c.customer_id "
                + "JOIN rooms r ON b.room_id = r.room_id "
                + "LEFT JOIN payments p ON b.booking_id = p.booking_id "
                + "GROUP BY b.booking_id, c.customer_name, c.phone, "
                + "r.room_number, r.room_type, "
                + "b.check_in, b.check_out, "
                + "b.total_amount, b.booking_status "
                + "ORDER BY b.booking_id";

        try (Connection con = DBConnection.getConnection()) {

            if (con == null) {
                System.out.println("Database connection failed.");
                return;
            }

            try (PreparedStatement ps = con.prepareStatement(query);
                 ResultSet rs = ps.executeQuery()) {

                System.out.println(
                        "\n========== BOOKING HISTORY ==========");

                boolean found = false;

                while (rs.next()) {

                    found = true;

                    BigDecimal total =
                            rs.getBigDecimal("total_amount");

                    BigDecimal paid =
                            rs.getBigDecimal("total_paid");

                    BigDecimal balance =
                            total.subtract(paid);

                    String paymentStatus;

                    if (balance.compareTo(BigDecimal.ZERO) <= 0) {
                        paymentStatus = "Paid";
                    } else if (paid.compareTo(BigDecimal.ZERO) > 0) {
                        paymentStatus = "Partial";
                    } else {
                        paymentStatus = "Pending";
                    }

                    System.out.println(
                            "\n--------------------------------------");

                    System.out.println(
                            "Booking ID        : "
                            + rs.getInt("booking_id"));

                    System.out.println(
                            "Customer Name     : "
                            + rs.getString("customer_name"));

                    System.out.println(
                            "Phone             : "
                            + rs.getString("phone"));

                    System.out.println(
                            "Room Number       : "
                            + rs.getInt("room_number"));

                    System.out.println(
                            "Room Type         : "
                            + rs.getString("room_type"));

                    System.out.println(
                            "Check-in          : "
                            + rs.getDate("check_in"));

                    System.out.println(
                            "Check-out         : "
                            + rs.getDate("check_out"));

                    System.out.println(
                            "Total Amount      : Rs. " + total);

                    System.out.println(
                            "Amount Paid       : Rs. " + paid);

                    System.out.println(
                            "Remaining Balance : Rs. " + balance);

                    System.out.println(
                            "Booking Status    : "
                            + rs.getString("booking_status"));

                    System.out.println(
                            "Payment Status    : " + paymentStatus);
                }

                if (!found) {
                    System.out.println("No bookings found!");
                }

                System.out.println(
                        "\n--------------------------------------");
            }

        } catch (SQLException e) {

            System.out.println(
                    "Error displaying bookings: " + e.getMessage());
        }
    }


    // ==========================================
    // METHOD 3: CANCEL ROOM BOOKING
    // ==========================================

    public static void cancelBooking(Scanner sc) {

        System.out.println("\n========== CANCEL ROOM BOOKING ==========");

        try {
            System.out.print("Enter Booking ID: ");
            int bookingId = Integer.parseInt(sc.nextLine());

            try (Connection con = DBConnection.getConnection()) {

                if (con == null) {
                    System.out.println("Database connection failed.");
                    return;
                }

                try {
                    con.setAutoCommit(false);

                    // 1. Find and lock booking
                    String selectQuery =
                            "SELECT booking_status FROM bookings "
                            + "WHERE booking_id = ? FOR UPDATE";

                    String status;

                    try (PreparedStatement ps =
                            con.prepareStatement(selectQuery)) {

                        ps.setInt(1, bookingId);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next()) {
                                System.out.println("Booking ID not found!");
                                con.rollback();
                                return;
                            }

                            status = rs.getString("booking_status");
                        }
                    }

                    // 2. Check booking status
                    if ("Cancelled".equalsIgnoreCase(status)) {
                        System.out.println(
                                "This booking is already cancelled.");
                        con.rollback();
                        return;
                    }

                    if (!"Confirmed".equalsIgnoreCase(status)) {
                        System.out.println(
                                "This booking cannot be cancelled.");
                        con.rollback();
                        return;
                    }

                    // 3. Update booking status
                    String updateQuery =
                            "UPDATE bookings "
                            + "SET booking_status = 'Cancelled' "
                            + "WHERE booking_id = ?";

                    try (PreparedStatement ps =
                            con.prepareStatement(updateQuery)) {

                        ps.setInt(1, bookingId);

                        int rows = ps.executeUpdate();

                        if (rows > 0) {

                            con.commit();

                            System.out.println(
                                    "\nBooking Cancelled Successfully!");

                            System.out.println(
                                    "Booking ID: " + bookingId);

                            System.out.println(
                                    "Booking Status: Cancelled");

                            System.out.println(
                                    "The room dates are now available "
                                    + "for new bookings.");

                            System.out.println(
                                    "Existing payment records have been retained. "
                                    + "No automatic refund has been processed.");
                        }
                    }

                } catch (SQLException e) {

                    con.rollback();

                    System.out.println(
                            "Booking Cancellation Failed: "
                            + e.getMessage());

                } finally {
                    con.setAutoCommit(true);
                }
            }

        } catch (NumberFormatException e) {

            System.out.println(
                    "Please enter a valid Booking ID.");

        } catch (SQLException e) {

            System.out.println(
                    "Database Error: " + e.getMessage());
        }
    }
}
