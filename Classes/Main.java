
import java.io.File;
import java.util.Scanner;

public class Main {
private static Scanner input = new Scanner(System.in);
    public static void main(String[] args) {
        RideSharingSystem system = new RideSharingSystem(); 


        // Load in this order and print how many records each file gave (-1 = file not opened).
        int ridersLoaded = system.loadRidersFromCSV(new File("riders_100.csv").getAbsolutePath());
        if (ridersLoaded == -1)
            System.out.println("Error: could not open the riders file.");
        else
            System.out.println("Loaded " + ridersLoaded + " riders.");

        int driversLoaded = system.loadDriversFromCSV(new File("drivers_30.csv").getAbsolutePath());
        if (driversLoaded == -1)
            System.out.println("Error: could not open the drivers file.");
        else
            System.out.println("Loaded " + driversLoaded + " drivers.");

        int ridesLoaded = system.loadRidesFromCSV(new File("rides_40.csv").getAbsolutePath());
        if (ridesLoaded == -1)
            System.out.println("Error: could not open the rides file.");
        else
            System.out.println("Loaded " + ridesLoaded + " rides.");

        int choice;

        do {
            System.out.println("\n===== Ride Sharing System =====");
            System.out.println("1. List all riders");
            System.out.println("2. Search for a rider by ID, and show the number of key comparisons the search made");
            System.out.println("3. Search for riders by home city");
            System.out.println("4. List all rides alphabetically by pickup location");
            System.out.println("5. Show the schedule of a rider or a driver");
            System.out.println("6. Show index sizes and heights");// here
            System.out.println("7. Add a rider");
            System.out.println("8. List rides in a pickup time range");
            System.out.println("9. Find available drivers for a time slot");
            System.out.println("10. Add a ride");
            System.out.println("11. Cancel a ride");
            System.out.println("12. Remove a rider");
            System.out.println("0. Exit");

            choice = readInt("Enter your choice (0-12): ");
            
            switch (choice) {
                case 1:
                    printList(system.getAllRiders(), "No riders found.");
                    break;

                case 2:
                     int riderId = readInt("Rider ID: ");
                    IRider found = system.searchRiderById(riderId);
                    int comparisons = system.nbKeyCompRiderById(riderId);

                    if (found == null)
                        System.out.println("No rider found with ID " + riderId + ".");
                    else
                        System.out.println(found);
                    System.out.println("Key comparisons: " + comparisons);
                    break;
                

                case 3: 
                    String city = readText("Home city: ");
                    printList(system.searchRidersByHomeCity(city), "No riders found in that city.");
                    break;

                case 4:
                 printList(system.getAllRidesAlphabetically(), "No rides found.");
                    break;

                case 5: 
                    int personType = readPersonType();
                    IPerson person;

                    if (personType == 1) {
                        int id = readInt("Rider ID: ");
                        person = system.searchRiderById(id);
                    } else  {
                        int id = readInt("Driver ID: ");
                        person = system.searchDriverById(id);
                    } 

                    if (person == null) {
                        System.out.println("No person found with that ID.");
                    } else {
                        printList(person.getSchedule().inOrder(), "No rides scheduled.");
                    }
                    break;


                case 6: 
                    System.out.printf("%-25s %6s %8s %15s%n",
                            "Index", "Size", "Height", "Minimum height");

                    for (IndexName index : IndexName.values()) {
                        int size = system.indexSize(index);
                        int height = system.indexHeight(index);

                        int minimumHeight = 0;
                        int remaining = size;
                        while (remaining > 0) {
                            remaining = remaining / 2;
                            minimumHeight++;
                        }

                        System.out.printf("%-25s %6d %8d %15d%n",
                                index, size, height, minimumHeight);
                    }
                    break;
                

                case 7:
                    int newRiderId = readInt("Rider ID: ");
                    String riderName = readText("Full name: ");
                    String riderEmail = readText("Email: ");
                    String riderPhone = readText("Phone number (10 digits): ");
                    String riderCity = readText("Home city: ");

                    if (riderName.isEmpty() || riderCity.isEmpty()) {
                        System.out.println("Rider not added: the name and the home city cannot be empty.");
                        break;
                    }

                    try {
                        IRider newRider = new Rider(newRiderId, riderName, riderEmail, riderPhone, riderCity);
                        if (system.addRider(newRider))
                            System.out.println("Rider added successfully.");
                        else
                            System.out.println("Rider not added: a rider with ID " + newRiderId + " already exists.");
                    } catch (IllegalArgumentException e) {
                        System.out.println("Rider not added: " + e.getMessage());   // invalid phone number
                    }
                    break;
                
                    

                case 8:
                    IDateTime from = readDateTime("From (MM/DD/YYYY HH:MM): ");
                    IDateTime to = readDateTime("To (MM/DD/YYYY HH:MM): ");
                    if (from == null || to == null)
                        System.out.println("Invalid date/time.");
                    else
                        printList(system.searchRidesByPickupTimeRange(from, to), "No rides in that time range.");
                    break;

                case 9: 
                    VehicleType requestedType = readVehicleType();
                    ITimeSlot requestedSlot = readTimeSlot();

                    if (requestedSlot == null) {
                        break;
                    }

                    LinkedList<IDriver> availableDrivers =
                            system.findAvailableDrivers(requestedSlot, requestedType);

                    printList(availableDrivers, "No drivers available for that time slot.");
                    break;


                case 10:
                    System.out.println("What kind of ride?");
                    System.out.println("1. Private (one rider)");
                    System.out.println("2. Shared (two or more riders)");
                    int kind = readInt("Choice: ");
                    if (kind != 1 && kind != 2) {
                        System.out.println("Invalid ride type. Ride not added.");
                        break;
                    }

                    String pickupLocation = readText("Pickup location: ");
                    String dropoffLocation = readText("Drop-off location: ");
                    ITimeSlot timeSlot = readTimeSlot();          // null if dates are invalid
                    if (timeSlot == null) {
                        System.out.println("Ride not added.");
                        break;
                    }
                    int driverIdForRide = readInt("Driver ID: ");

                    int newId;
                    if (kind == 1) {
                        int riderIdForRide = readInt("Rider ID: ");
                        newId = system.schedulePrivateRide(pickupLocation, dropoffLocation, timeSlot, riderIdForRide, driverIdForRide);
                    } else {
                        int[] riderIds = readRiderIds("Rider IDs separated by commas (at least 2): ");
                        if (riderIds == null) {
                            System.out.println("Invalid rider IDs. Ride not added.");
                            break;
                        }
                        newId = system.scheduleSharedRide(pickupLocation, dropoffLocation, timeSlot, riderIds, driverIdForRide);
                    }
                    // Check if the ride was scheduled successfully and print the ride ID or an error message.
                    if (newId == -1)
                        System.out.println("Failed to schedule the ride. Check that the rider(s) and driver exist the locations are not empty, and there is no schedule conflict.");
                    else
                        System.out.println("Ride scheduled successfully. Ride ID: " + newId);

                    break;

                case 11:
                    int rideIdToCancel = readInt("Ride ID to cancel: ");
                    if (system.cancelRide(rideIdToCancel))
                        System.out.println("Ride #" + rideIdToCancel + " cancelled successfully.");
                    else
                        System.out.println("No ride with ID " + rideIdToCancel + ".");
                    break;

                case 12:
                    int riderIdToRemove = readInt("Rider ID to remove: ");
                    if (system.removeRider(riderIdToRemove))
                        System.out.println("Rider " + riderIdToRemove + " removed (their rides were updated too).");
                    else
                        System.out.println("No rider with ID " + riderIdToRemove + ".");
                    break;

                case 0:
                    System.out.println("Goodbye!");
                    break;

                default:
                    System.out.println("Invalid choice.");
            }

        } while (choice != 0);

        input.close();
    }


    // =====================================================================
    //  SHARED HELPERS (input and printing)
    // =====================================================================
     /** Prints every element's toString(), or the given message if the list is empty. */
  private static <T> void printList(LinkedList<T> list, String emptyMessage) {
        if (list == null || list.empty()) {
            System.out.println(emptyMessage);
            return;
        }
        list.findFirst();
        while (true) {
            String text = list.retrieve().toString();
            System.out.println(text);
            if (text.contains("\n")) {
                System.out.println();               // blank line between multi-line items (rides)
            }
            if (list.last()) {
                break;
            }
            list.findNext();
        }
    }

     /** Prompts once and returns the trimmed text the user typed. */
    private static String readText(String prompt) {
        System.out.print(prompt);
        return input.nextLine().trim();
    }

     /** Prompts until the user enters a whole number. */
    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = input.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    private static VehicleType readVehicleType() {
        while (true) {
            System.out.println("1. Sedan");
            System.out.println("2. Luxury sedan");
            System.out.println("3. SUV");
            System.out.println("4. Van");

            int choice = readInt("Vehicle type: ");

            switch (choice) {
                case 1:
                    return VehicleType.SEDAN;
                case 2:
                    return VehicleType.LUXURY_SEDAN;
                case 3:
                    return VehicleType.SUV;
                case 4:
                    return VehicleType.VAN;
                default:
                    System.out.println("Invalid choice. Enter a number from 1 to 4.");
            }
        }
    }

    private static int readPersonType() {
        while (true) {
            System.out.println("1. Rider");
            System.out.println("2. Driver");

            int choice = readInt("Show schedule for 1. Rider or 2. Driver: ");

            switch (choice) {
                case 1:
                    return 1;
                case 2:
                    return 2;
                default:
                    System.out.println("Invalid choice. Enter a number from 1 to 2.");
            }
        }
    }

    /** Reads "MM/DD/YYYY HH:MM" and returns a DateTime, or null if the text is invalid. */
    private static IDateTime readDateTime(String prompt) {
        String text = readText(prompt);
        try {
            String[] parts = text.split(" +");
            String[] date = parts[0].split("/");
            String[] time = parts[1].split(":");
            return new DateTime(Integer.parseInt(date[2]), Integer.parseInt(date[0]),
                                Integer.parseInt(date[1]), Integer.parseInt(time[0]),
                                Integer.parseInt(time[1]));
        } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
            System.out.println("Invalid date/time. Use MM/DD/YYYY HH:MM.");
            return null;
        }
    }

    private static int[] readRiderIds(String prompt) {
        String text = readText(prompt);
        if (text.isEmpty()) {
            return null;
        }
        String[] pieces = text.split("[,\\s]+");
        int[] ids = new int[pieces.length];
        try {
            for (int i = 0; i < pieces.length; i++) {
                ids[i] = Integer.parseInt(pieces[i]);
            }
        } catch (NumberFormatException e) {
            return null;
        }
        return ids;
    }

 // Reads pickup and drop-off date/times and builds a TimeSlot, or returns null if invalid.
    private static ITimeSlot readTimeSlot() {
        IDateTime start = readDateTime("Pickup date/time (MM/DD/YYYY HH:MM): ");
        IDateTime end = readDateTime("Drop-off date/time (MM/DD/YYYY HH:MM): ");
        if (start == null || end == null)
            return null;
        try {
            return new TimeSlot(start, end);       // throws if start is not before end
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return null;
        }
    }

}
