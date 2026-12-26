
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        Hotel hotel = new Hotel();

        int choice;

        System.out.println("==================================");
        System.out.println("     HOTEL RESERVATION SYSTEM");
        System.out.println("==================================");

        do {

            System.out.println("\n========== MAIN MENU ==========");
            System.out.println("1. Display Hotel Rooms");
            System.out.println("2. Customer Registration");
            System.out.println("3. Book a Room");
            System.out.println("4. Make Payment");
            System.out.println("5. View Booking History");
            System.out.println("6. Cancel Booking");
            System.out.println("7. Search Available Rooms");
            System.out.println("8. Exit");

            System.out.print("\nEnter your choice: ");

            try {
                choice = Integer.parseInt(sc.nextLine());

            } catch (NumberFormatException e) {
                choice = 0;
            }

            switch (choice) {

                case 1:
                    hotel.displayRooms();
                    break;

                case 2:
                    Customer.registerCustomer(sc);
                    break;

                case 3:
                    Booking.bookRoom(sc);
                    break;

                case 4:
                    Payment.makePayment(sc);
                    break;

                case 5:
                    Booking.displayBookings();
                    break;

                case 6:
                    Booking.cancelBooking(sc);
                    break;

                case 7:
                    hotel.searchAvailableRooms(sc);
                    break;

                case 8:
                    System.out.println(
                            "Thank you for using Hotel Reservation System!");
                    break;

                default:
                    System.out.println(
                            "Invalid choice! Please enter 1 to 8.");
            }

        } while (choice != 8);

        sc.close();
    }
}
