import java.util.Scanner;

public class Main {

    private static final Scanner input = new Scanner(System.in);

    private static final RideSharingSystem system =
            new RideSharingSystem();

    public static void main(String[] args) {

        // Bonus: run with the argument "balanced" to load the rider-ID and
        // driver-ID indexes as balanced trees (see RideSharingSystem).
        boolean balanced = args.length > 0 && args[0].equals("balanced");

        // Load CSV files
        if (balanced) {
            System.out.println("Riders loaded: " +
                    system.loadRidersFromCSVBalanced("riders_100.csv"));

            System.out.println("Drivers loaded: " +
                    system.loadDriversFromCSVBalanced("drivers_30.csv"));
        } else {
            System.out.println("Riders loaded: " +
                    system.loadRidersFromCSV("riders_100.csv"));

            System.out.println("Drivers loaded: " +
                    system.loadDriversFromCSV("drivers_30.csv"));
        }

        System.out.println("Rides loaded: " +
                system.loadRidesFromCSV("rides_40.csv"));

        while (true) {
            printMenu();

            try {
                int choice = readInt("Enter your choice: ");

                switch (choice) {

                    case 1:
                        printList(system.getAllRiders());
                        break;

                    case 2:
                        searchRider();
                        break;

                    case 3:
                        printList(system.searchRidersByHomeCity(
                                read("Enter home city: ")));
                        break;

                    case 4:
                        printList(system.getAllRidesAlphabetically());
                        break;

                    case 5:
                        showSchedule();
                        break;

                    case 6:
                        showStatistics();
                        break;

                    case 7:
                        addRider();
                        break;

                    case 8:
                        searchTimeRange();
                        break;

                    case 9:
                        findAvailableDrivers();
                        break;

                    case 10:
                        addRide();
                        break;

                    case 11:
                        cancelRide();
                        break;

                    case 12:
                        removeRider();
                        break;

                    case 0:
                        System.out.println("Goodbye!");
                        input.close();
                        return;

                    default:
                        System.out.println("Invalid choice.");
                }

            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
    }

    // Display the required menu
    private static void printMenu() {

        System.out.println("\n===== Ride-Sharing System =====");
        System.out.println("1. List all riders");
        System.out.println("2. Search for a rider by ID");
        System.out.println("3. Search for riders by home city");
        System.out.println("4. List all rides alphabetically");
        System.out.println("5. Show a person's schedule");
        System.out.println("6. Show index statistics");
        System.out.println("7. Add a rider");
        System.out.println("8. Search rides by pickup time range");
        System.out.println("9. Find available drivers");
        System.out.println("10. Add a ride");
        System.out.println("11. Cancel a ride");
        System.out.println("12. Remove a rider");
        System.out.println("0. Exit");
    }

    // Read user input
    private static String read(String message) {
        System.out.print(message);
        return input.nextLine().trim();
    }

    private static int readInt(String message) {
        return Integer.parseInt(read(message));
    }

    // Print each result on a separate line
    private static <T> void printList(LinkedList<T> list) {

        if (list.empty()) {
            System.out.println("No results found.");
            return;
        }

        list.findFirst();

        while (true) {
            System.out.println(list.retrieve());

            if (list.last())
                break;

            list.findNext();
        }
    }

    // Option 2
    private static void searchRider() {

        int id = readInt("Enter rider ID: ");

        IRider rider = system.searchRiderById(id);

        if (rider == null)
            System.out.println("Rider not found.");
        else
            System.out.println(rider);

        System.out.println("Key comparisons: " +
                system.nbKeyCompRiderById(id));
    }

    // Option 5
    private static void showSchedule() {

        int type = readInt("1. Rider  2. Driver: ");

        if (type != 1 && type != 2) {
            System.out.println("Invalid person type.");
            return;
        }

        int id = readInt("Enter ID: ");
        IPerson person;

        if (type == 1)
            person = system.searchRiderById(id);
        else
            person = system.searchDriverById(id);

        if (person == null) {
            System.out.println("Person not found.");
            return;
        }

        printList(person.getSchedule().inOrder());
    }

    // Option 6
    private static void showStatistics() {

        for (IndexName index : IndexName.values()) {

            int size = system.indexSize(index);
            int height = system.indexHeight(index);

            int minHeight = (int) Math.ceil(
                    Math.log(size + 1.0) / Math.log(2));

            System.out.println(index
                    + " | Size: " + size
                    + " | Height: " + height
                    + " | Minimum height: " + minHeight);
        }
    }

    // Option 7
    private static void addRider() {

        int id = readInt("Enter rider ID: ");
        String name = read("Enter full name: ");
        String email = read("Enter email: ");
        String phone = read("Enter phone number: ");
        String city = read("Enter home city: ");

        IRider rider = new Rider(id, name, email, phone, city);

        if (system.addRider(rider))
            System.out.println("Rider added successfully.");
        else
            System.out.println("Failed to add rider.");
    }

    // Read a date/time
    private static IDateTime readDateTime(String message) {

        return DateTime.parse(
                read(message + " (MM/DD/YYYY HH:MM): "));
    }

    // Read a time slot
    private static ITimeSlot readTimeSlot() {

        IDateTime start = readDateTime("Enter start time");
        IDateTime end = readDateTime("Enter end time");

        return new TimeSlot(start, end);
    }

    // Option 8
    private static void searchTimeRange() {

        IDateTime from = readDateTime("Enter from");
        IDateTime to = readDateTime("Enter to");

        if (from.compareTo(to) > 0) {
            System.out.println("Invalid time range.");
            return;
        }

        printList(system.searchRidesByPickupTimeRange(from, to));
    }

    // Option 9
    private static void findAvailableDrivers() {

        System.out.println("Vehicle types:");

        for (VehicleType type : VehicleType.values())
            System.out.println(type);

        VehicleType type = VehicleType.valueOf(
                read("Enter vehicle type: ").toUpperCase());

        ITimeSlot slot = readTimeSlot();

        printList(system.findAvailableDrivers(slot, type));
    }

    // Option 10
    private static void addRide() {

        int type = readInt("1. Private ride  2. Shared ride: ");

        if (type != 1 && type != 2) {
            System.out.println("Invalid ride type.");
            return;
        }

        String pickup = read("Enter pickup location: ");
        String dropoff = read("Enter drop-off location: ");

        ITimeSlot slot = readTimeSlot();

        int driverId = readInt("Enter driver ID: ");

        int rideId;

        if (type == 1) {

            int riderId = readInt("Enter rider ID: ");

            rideId = system.schedulePrivateRide(
                    pickup, dropoff, slot, riderId, driverId);

        } else {

            int count = readInt("Enter number of riders: ");

            if (count < 2) {
                System.out.println("At least two riders are required.");
                return;
            }

            int[] riderIds = new int[count];

            for (int i = 0; i < count; i++) {
                riderIds[i] = readInt(
                        "Enter rider ID " + (i + 1) + ": ");
            }

            rideId = system.scheduleSharedRide(
                    pickup, dropoff, slot, riderIds, driverId);
        }

        if (rideId == -1)
            System.out.println("Failed to schedule ride.");
        else
            System.out.println("Ride added successfully. ID: " + rideId);
    }

    // Option 11
    private static void cancelRide() {

        int id = readInt("Enter ride ID: ");

        if (system.cancelRide(id))
            System.out.println("Ride cancelled successfully.");
        else
            System.out.println("Failed to cancel ride.");
    }

    // Option 12
    private static void removeRider() {

        int id = readInt("Enter rider ID: ");

        if (system.removeRider(id))
            System.out.println("Rider removed successfully.");
        else
            System.out.println("Failed to remove rider.");
    }
}