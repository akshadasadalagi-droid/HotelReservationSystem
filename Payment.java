import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.math.BigDecimal;
import java.util.Scanner;

public class Payment {

    public static void makePayment(Scanner sc) {

        System.out.println("\n========== PAYMENT MANAGEMENT ==========");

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

                    // Step 1: Retrieve and lock booking
                    String bookingQuery =
                            "SELECT total_amount, booking_status "
                            + "FROM bookings WHERE booking_id = ? FOR UPDATE";

                    BigDecimal totalAmount;
                    String bookingStatus;

                    try (PreparedStatement ps =
                            con.prepareStatement(bookingQuery)) {

                        ps.setInt(1, bookingId);

                        try (ResultSet rs = ps.executeQuery()) {

                            if (!rs.next()) {
                                System.out.println("Booking ID not found!");
                                con.rollback();
                                return;
                            }

                            totalAmount = rs.getBigDecimal("total_amount");
                            bookingStatus = rs.getString("booking_status");
                        }
                    }

                    if (!"Confirmed".equalsIgnoreCase(bookingStatus)) {
                        System.out.println("This booking is not active.");
                        con.rollback();
                        return;
                    }

                    // Step 2: Calculate amount already paid
                    String paidQuery =
                            "SELECT COALESCE(SUM(amount), 0) AS paid "
                            + "FROM payments WHERE booking_id = ?";

                    BigDecimal paidAmount;

                    try (PreparedStatement ps =
                            con.prepareStatement(paidQuery)) {

                        ps.setInt(1, bookingId);

                        try (ResultSet rs = ps.executeQuery()) {
                            rs.next();
                            paidAmount = rs.getBigDecimal("paid");
                        }
                    }

                    BigDecimal balance = totalAmount.subtract(paidAmount);

                    if (balance.compareTo(BigDecimal.ZERO) <= 0) {
                        System.out.println("This booking is already fully paid.");
                        con.rollback();
                        return;
                    }

                    System.out.println("\nBooking Amount: Rs. " + totalAmount);
                    System.out.println("Already Paid: Rs. " + paidAmount);
                    System.out.println("Remaining Balance: Rs. " + balance);

                    // Step 3: Accept payment
                    System.out.print("\nEnter Payment Amount: Rs. ");
                    BigDecimal amount =
                            new BigDecimal(sc.nextLine());

                    if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                        System.out.println("Payment must be greater than zero.");
                        con.rollback();
                        return;
                    }

                    if (amount.compareTo(balance) > 0) {
                        System.out.println(
                                "Payment cannot exceed the remaining balance.");
                        con.rollback();
                        return;
                    }

                    // Step 4: Determine payment status
                    BigDecimal newPaidAmount = paidAmount.add(amount);

                    String paymentStatus =
                            newPaidAmount.compareTo(totalAmount) == 0
                                    ? "Paid" : "Partial";

                    // Step 5: Save payment
                    String insertQuery =
                            "INSERT INTO payments "
                            + "(booking_id, amount, payment_date, payment_status) "
                            + "VALUES (?, ?, CURRENT_DATE, ?)";

                    try (PreparedStatement ps =
                            con.prepareStatement(insertQuery,
                                    PreparedStatement.RETURN_GENERATED_KEYS)) {

                        ps.setInt(1, bookingId);
                        ps.setBigDecimal(2, amount);
                        ps.setString(3, paymentStatus);

                        ps.executeUpdate();

                        try (ResultSet rs = ps.getGeneratedKeys()) {

                            int paymentId = 0;

                            if (rs.next()) {
                                paymentId = rs.getInt(1);
                            }

                            con.commit();

                            System.out.println("\nPayment Recorded Successfully!");
                            System.out.println("Payment ID: " + paymentId);
                            System.out.println("Booking ID: " + bookingId);
                            System.out.println("Payment Amount: Rs. " + amount);
                            System.out.println("Total Paid: Rs. " + newPaidAmount);
                            System.out.println("Remaining Balance: Rs. "
                                    + totalAmount.subtract(newPaidAmount));
                            System.out.println("Payment Status: " + paymentStatus);
                        }
                    }

                } catch (SQLException e) {
                    con.rollback();
                    System.out.println("Payment Failed: " + e.getMessage());

                } finally {
                    con.setAutoCommit(true);
                }
            }

        } catch (NumberFormatException e) {
            System.out.println("Please enter a valid Booking ID and amount.");

        } catch (SQLException e) {
            System.out.println("Database Error: " + e.getMessage());

        } catch (Exception e) {
            System.out.println("Invalid payment amount.");
        }
    }
}