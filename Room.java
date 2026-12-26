public class Room {

    private int roomId;
    private int roomNumber;
    private String roomType;
    private double price;
    private String availability;

    public Room(int roomId, int roomNumber, String roomType,
                double price, String availability) {

        this.roomId = roomId;
        this.roomNumber = roomNumber;
        this.roomType = roomType;
        this.price = price;
        this.availability = availability;
    }

    public void displayRoom() {

        System.out.printf("%-10d %-15s %-12.2f %-15s%n",
                roomNumber, roomType, price, availability);
    }
}