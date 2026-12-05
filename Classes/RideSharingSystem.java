
import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;

public class RideSharingSystem implements IRideSharingSystem {

private IBST<Integer, IRider> riders;
private IBST<String, IBST<Integer, IRider>> ridersByCity;
private IBST<String, IBST<Integer, IRider>> ridersByName;
private IBST<Integer, IDriver> drivers;
private IBST<String, IDriver> driversByPlate;
private IBST<VehicleType, IBST<Integer, IDriver>> driversByType;
private IBST<Integer, IRide> rides;
private IBST<String, IBST<Integer, IRide>> ridesByPickupLocation;
private IBST<IDateTime, IBST<Integer, IRide>> ridesByPickupTime;
private int nextRideId;

    public RideSharingSystem() {
        riders = new BST<>();
        ridersByCity = new BST<>();
        ridersByName = new BST<>();
        drivers = new BST<>();
        driversByPlate = new BST<>();
        driversByType = new BST<>();
        rides = new BST<>();
        ridesByPickupLocation = new BST<>();
        ridesByPickupTime = new BST<>();
        nextRideId = 1; // Start ride IDs from 1
    }
    
	// Each load method skips lines that cannot be parsed or added, and returns
    // the number of records added, or -1 if the file cannot be opened.

    public int loadRidersFromCSV(String ridersFilePath) {
        int loadedCount = 0;

        try (Scanner scanner = new Scanner(new File(ridersFilePath))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();

                if (line.isEmpty()) {
                    continue;
                }

                try {
                    String[] parts = line.split(",", -1);

                    if (parts.length != 5) {
                        continue;
                    }

                    int id = Integer.parseInt(parts[0].trim());
                    String name = parts[1].trim();
                    String email = parts[2].trim();
                    String phoneNumber = parts[3].trim();
                    String homeCity = parts[4].trim();

                    IRider rider =
                            new Rider(id, name, email, phoneNumber, homeCity);

                    if (addRider(rider)) {
                        loadedCount++;
                    }
                } catch (IllegalArgumentException e) {
                    // Skip this invalid record; the loop will continue with the next line.
                }
            }

            riders = buildBalancedIdIndex(riders, new IRider[riders.size()]);
            return loadedCount;
        } catch (FileNotFoundException e) {
            return -1;
        }
    }

	public int loadDriversFromCSV(String driversFilePath) {
        int loadedCount = 0;

        try (Scanner scanner = new Scanner(new File(driversFilePath))) {
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();

                if (line.isEmpty()) {
                    continue;
                }

                try {
                    String[] parts = line.split(",", -1);

                    if (parts.length != 5) {
                        continue;
                    }

                    int id = Integer.parseInt(parts[0].trim());
                    String name = parts[1].trim();
                    String phoneNumber = parts[2].trim();
                    String plate = parts[3].trim();
                    VehicleType type =
                            VehicleType.valueOf(parts[4].trim().toUpperCase());

                    IDriver driver =
                            new Driver(id, name, phoneNumber, plate, type);

                    if (addDriver(driver)) {
                        loadedCount++;
                    }
                } catch (IllegalArgumentException e) {
                    // Skip malformed or invalid records and continue with the next line.
                }
            }

            drivers = buildBalancedIdIndex(drivers, new IDriver[drivers.size()]);
            return loadedCount;
        } catch (FileNotFoundException e) {
            return -1;
            
        }
    }

        
// Each load method skips lines that cannot be parsed or added, and returns
// the number of records added, or -1 if the file cannot be opened.
// Schedules each line with schedulePrivateRide/scheduleSharedRide, in file order.
public int loadRidesFromCSV(String ridesFilePath) {
    int loadedCount = 0;

    try (Scanner scanner = new Scanner(new File(ridesFilePath))) {
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;

            try {                                                    //Bad line continues to next line, no exception thrown
                String[] parts = line.split(",", -1);
                if (parts.length != 7) continue;                     

                String type = parts[0].trim().toUpperCase();
                String pickupLocation = parts[1].trim();
                IDateTime pickupTime = parseDate(parts[2].trim());
                IDateTime dropoffTime = parseDate(parts[3].trim());
                String dropoffLocation = parts[4].trim();
                int driverId = Integer.parseInt(parts[5].trim());

                // Make a timSlot object
                ITimeSlot timeSlot = new TimeSlot(pickupTime, dropoffTime);

                int newId = -1;                                      
                if (type.equals("PRIVATE")) {
                    // parts[6] is a single rider id
                    int riderId = Integer.parseInt(parts[6].trim());
                    
                    newId = schedulePrivateRide(pickupLocation, dropoffLocation, timeSlot, riderId, driverId);

                } else if (type.equals("SHARED")) {
                    // parts[6] is several ids separated by ';'
                    String[] idsStr = parts[6].trim().split(";");
                    int[] riderIds = new int[idsStr.length];
                    for (int i = 0; i < idsStr.length; i++)
                        riderIds[i] = Integer.parseInt(idsStr[i].trim());
                   
                    newId = scheduleSharedRide(pickupLocation, dropoffLocation, timeSlot, riderIds, driverId);
                }

                if (newId != -1)                                     // count only successes
                    loadedCount++;

            } catch (IllegalArgumentException e) {                  
                // Bad date, bad number, or start not before end: skip this line and continue.
            }
        }
        return loadedCount;                                          

    } catch (FileNotFoundException e) {                              
        return -1;                                                   
    }
}

    public DateTime parseDate(String text) {
        if(text == null || !text.matches("[0-9]{2}/[0-9]{2}/[0-9]{4} [0-9]{2}:[0-9]{2}")) {
            throw new IllegalArgumentException("Invalid date/time format. Expected MM/DD/YYYY HH:MM");
        }

        int month = Integer.parseInt(text.substring(0, 2));
        int day = Integer.parseInt(text.substring(3, 5));
        int year = Integer.parseInt(text.substring(6, 10));
        int hour = Integer.parseInt(text.substring(11, 13));
        int minute = Integer.parseInt(text.substring(14, 16));

        return new DateTime(year, month, day, hour, minute);
    }

    // ========================= helpers for non-unique indexes =========================
    // These three small methods work for ANY index of type IBST<K, IBST<Integer, T>>.

    // Adds obj under key: reuse the key's inner BST if it exists, otherwise create it.
    private static <K extends Comparable<K>, T> void addToIndex(IBST<K, IBST<Integer, T>> index, K key, int id, T obj) {
        if (index.findKey(key)) {
            index.retrieve().insert(id, obj);           // key exists: add to its inner BST
        } else {
            IBST<Integer, T> inner = new BST<Integer, T>();
            inner.insert(id, obj);
            index.insert(key, inner);                   // new key: create inner BST
        }
    }

    // Removes the object with this id from under key; if the inner BST becomes empty, removes the key too.
    private static <K extends Comparable<K>, T> void removeFromIndex(IBST<K, IBST<Integer, T>> index, K key, int id) {
        if (!index.findKey(key))
            return;
        IBST<Integer, T> inner = index.retrieve();
        inner.removeKey(id);
        if (inner.empty())
            index.removeKey(key);
    }

    // Returns all objects under key sorted by ID, or an empty list (never null).
    private static <K extends Comparable<K>, T> LinkedList<T> findInIndex(IBST<K, IBST<Integer, T>> index, K key) {
        if (key != null && index.findKey(key))
            return index.retrieve().inOrder();
        return new LinkedList<T>();
    }

     // Deletes a ride everywhere: from the schedules of its driver and riders, and from the ride indexes.
    private void deleteRide(IRide ride) {
        removeFromSchedule(ride.getDriver(), ride);

        if (ride instanceof IPrivateRide) {
            removeFromSchedule(((IPrivateRide) ride).getRider(), ride);
        } else if (ride instanceof ISharedRide) {
            LinkedList<IRider> participants = ((ISharedRide) ride).getParticipants();
            if (!participants.empty()) {
                participants.findFirst();
                while (true) {
                    removeFromSchedule(participants.retrieve(), ride);
                    if (participants.last())
                        break;
                    participants.findNext();
                }
            }
        }

        rides.removeKey(ride.getRideId());
        removeFromIndex(ridesByPickupLocation, ride.getPickupLocation(), ride.getRideId());
        removeFromIndex(ridesByPickupTime, ride.getTimeSlot().getStart(), ride.getRideId());
    }

// Removes the ride from a person's schedule (only if that time slot really holds this ride).
    private void removeFromSchedule(IPerson person, IRide ride) {
        IBST<ITimeSlot, IRide> schedule = person.getSchedule();
        if (schedule.findKey(ride.getTimeSlot()) && schedule.retrieve().getRideId() == ride.getRideId())
            schedule.removeKey(ride.getTimeSlot());
    }

// Takes a list of small BSTs and puts all their items into one list, in order.
    private static <T> LinkedList<T> combineTrees(LinkedList<IBST<Integer, T>> trees) {
        LinkedList<T> result = new LinkedList<T>();
        if (trees.empty())
            return result;
        trees.findFirst();
        while (true) {
            LinkedList<T> items = trees.retrieve().inOrder();   // items of this small BST, sorted by ID
            if (!items.empty()) {
                items.findFirst();
                while (true) {
                    result.insert(items.retrieve());   // insert adds after current = at the end
                    if (items.last())
                        break;
                    items.findNext();
                }
            }
            if (trees.last())
                break;
            trees.findNext();
        }
        return result;
    }


    //======================== rider =========================
    // Adds a rider to the three indexes. Returns false if the ID already exists.
    @Override
    public boolean addRider(IRider rider) {
        if (rider == null || rider.getName() == null || rider.getHomeCity() == null)
            return false;

        // Step 1: the ID is the only unique key, so insert there first.
        // If it fails, we stop before touching the other indexes.
        if (!riders.insert(rider.getId(), rider))
            return false;

        // Step 2: add the same rider object to the other two indexes.
        addToIndex(ridersByName, rider.getName(), rider.getId(), rider);
        addToIndex(ridersByCity, rider.getHomeCity(), rider.getId(), rider);
        return true;
    }

    // Returns the rider with this ID, or null if not found.
    @Override
    public IRider searchRiderById(int riderId) {
        if (riders.findKey(riderId))
            return riders.retrieve();
        return null;
    }

    // Riders whose full name matches exactly, sorted by ID.
    @Override
    public LinkedList<IRider> searchRidersByName(String fullName) {
        return findInIndex(ridersByName, fullName);
    }

    // Riders from this home city, sorted by ID.
    @Override
    public LinkedList<IRider> searchRidersByHomeCity(String homeCity) {
        return findInIndex(ridersByCity, homeCity);
    }

    // All riders sorted by ID (one in-order traversal, no sorting).
    @Override
    public LinkedList<IRider> getAllRiders() {
        return riders.inOrder();
    }

    // Removes a rider and cleans up their rides:
    //  - private rides of the rider are deleted,
    //  - the rider leaves their shared rides,
    //  - a shared ride left with no riders is deleted.
    // Returns false if there is no rider with this ID.
    @Override
    public boolean removeRider(int riderId) {
        IRider rider = searchRiderById(riderId);
        if (rider == null)
            return false;

        // Copy of the schedule: we delete rides while looping, so we must not loop over the tree itself.
        LinkedList<IRide> rides = rider.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                IRide ride = rides.retrieve();

                if (ride instanceof ISharedRide) {
                    ISharedRide shared = (ISharedRide) ride;
                    shared.removeParticipantById(riderId);      // the rider leaves
                    if (shared.isEmpty())
                        deleteRide(shared);                     // nobody left: delete the ride
                } else {
                    deleteRide(ride);                           // private ride: delete it
                }

                if (rides.last())
                    break;
                rides.findNext();
            }
        }

        // Last step: remove the rider from the three indexes.
        riders.removeKey(riderId);
        removeFromIndex(ridersByName, rider.getName(), riderId);
        removeFromIndex(ridersByCity, rider.getHomeCity(), riderId);
        return true;
    }


    //================================driver=================================
    public boolean addDriver(IDriver driver) {
        if (driver == null) {
            return false;
        }

        int id = driver.getId();
        String plate = driver.getVehiclePlate();
        VehicleType type = driver.getVehicleType();

        // Check both unique keys before changing any index.
        if (drivers.findKey(id) || driversByPlate.findKey(plate)) {
            return false;
        }

        // Index 1: driver ID -> driver
        if (!drivers.insert(id, driver)) {
            return false;
        }

        // Index 2: vehicle plate -> driver
        if (!driversByPlate.insert(plate, driver)) {
            drivers.removeKey(id); // Undo the ID insertion if this fails.
            return false;
        }

        // Index 3: vehicle type -> inner BST of driver ID -> driver
        if (driversByType.findKey(type)) {
            IBST<Integer, IDriver> driversOfType = driversByType.retrieve();

            if (!driversOfType.insert(id, driver)) {
                driversByPlate.removeKey(plate);
                drivers.removeKey(id);
                return false;
            }
        } else {
            IBST<Integer, IDriver> driversOfType = new BST<>();
            driversOfType.insert(id, driver);

            if (!driversByType.insert(type, driversOfType)) {
                driversByPlate.removeKey(plate);
                drivers.removeKey(id);
                return false;
            }
        }

        return true;
    }    

    
    public IDriver searchDriverById(int driverId) {
        if (!drivers.findKey(driverId)) {
            return null;
        }
        return drivers.retrieve();
    }


    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType vehicleType) {
        LinkedList<IDriver> result = new LinkedList<>();

        if (vehicleType == null || !driversByType.findKey(vehicleType)) {
            return result;
        }
        IBST<Integer, IDriver> driversOfType = driversByType.retrieve();
        return driversOfType.inOrder();
    }


    public LinkedList<IDriver> getAllDrivers() {
        return drivers.inOrder();
    }

    // Removes the driver and deletes all their rides from every index and schedule.
    public boolean removeDriver(int driverId) {
        if (!drivers.findKey(driverId)) {
            return false;
        }

        IDriver driver = drivers.retrieve();
        LinkedList<IRide> assignedRides = driver.getSchedule().inOrder();

        if (!assignedRides.empty()) {
            assignedRides.findFirst();

            while (true) {
                IRide ride = assignedRides.retrieve();
                cancelRide(ride.getRideId());

                if (assignedRides.last()) {
                    break;
                }
                assignedRides.findNext();
            }
        }

        // Remove the driver from the ID and plate indexes.
        drivers.removeKey(driverId);
        driversByPlate.removeKey(driver.getVehiclePlate());

        // Remove the driver from the inner BST for their vehicle type.
        VehicleType type = driver.getVehicleType();
        if (driversByType.findKey(type)) {
            IBST<Integer, IDriver> driversOfType = driversByType.retrieve();
            driversOfType.removeKey(driverId);

            // Remove the outer vehicle-type key if it has no drivers left.
            if (driversOfType.empty()) {
                driversByType.removeKey(type);
            }
        }

        return true;
    }

    // Drivers of the vehicle type with no ride overlapping the time slot, sorted by ID.
    public LinkedList<IDriver> findAvailableDrivers(
        ITimeSlot timeSlot, VehicleType vehicleType) {

        LinkedList<IDriver> available = new LinkedList<>();

        if (timeSlot == null || vehicleType == null
                || !driversByType.findKey(vehicleType)) {
            return available;
        }

        IBST<Integer, IDriver> driversOfType = driversByType.retrieve();
        LinkedList<IDriver> candidates = driversOfType.inOrder();

        if (candidates.empty()) {
            return available;
        }

        candidates.findFirst();

        while (true) {
            IDriver driver = candidates.retrieve();

            // findKey returns true if this driver has an overlapping ride.
            if (!driver.getSchedule().findKey(timeSlot)) {
                available.insert(driver);
            }

            if (candidates.last()) {
                break;
            }
            candidates.findNext();
        }

        return available;
    }


//======================== ride =========================

     // The rider and driver must exist and the time slot must not conflict with
	// either schedule (checked with getSchedule().findKey). Returns the new ride ID, or -1.
	public int schedulePrivateRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, int riderId, int driverId){
    //Check if the time slot is null. If it is, return -1.
    if  (timeSlot == null) 
        return -1;

    //Check if the rider and driver exist in the system. If either does not exist, return -1.
    IRider rider = searchRiderById(riderId);
    IDriver driver = searchDriverById(driverId);
    if (rider == null || driver == null)
        return -1;

    //Check if the time slot conflicts with either the rider's or driver's schedule. If there is a conflict, return -1.
    if (rider.getSchedule().findKey(timeSlot) || driver.getSchedule().findKey(timeSlot))
        return -1;
    //Create a new ride object
    PrivateRide ride;
        try {
            ride = new PrivateRide(nextRideId, pickupLocation, dropoffLocation, timeSlot, rider, driver);
        } catch (IllegalArgumentException e) {
            return -1;
        }
    
    //Add the ride to the rides index trees and to the schedules of the rider and driver.
    rider.getSchedule().insert(timeSlot, ride);
    driver.getSchedule().insert(timeSlot, ride);

    int id = ride.getRideId();
    rides.insert(id, ride);
    addToIndex(ridesByPickupLocation, pickupLocation, id, ride);
    addToIndex(ridesByPickupTime, timeSlot.getStart(), id, ride);

    // Increment nextRideId for the next ride to be scheduled
    nextRideId++;
    return id;

    }

	// Same rules for every rider; riderIds must hold at least two IDs and no
	// duplicates. If any check fails nothing changes. Returns the new ride ID, or -1.
	public int scheduleSharedRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, int[] riderIds, int driverId){
     if ( timeSlot == null || riderIds == null || riderIds.length < 2)
        return -1;
    //Check if the driver exist in the system and not already scheduled for the same time slot. If either does not exist, return -1.
    IDriver driver = searchDriverById(driverId);
    if ( driver == null || driver.getSchedule().findKey(timeSlot))
        return -1;

    //Check if all the riders exist in the system and not already scheduled for the same time slot. If any rider does not exist or has a conflicting schedule, return -1.
    IRider[] ridersList = new IRider[riderIds.length];
        for (int i = 0; i < riderIds.length; i++) {
            for (int j = 0; j < i; j++) {
                if (riderIds[j] == riderIds[i])        // same rider listed twice
                    return -1;
            }
            IRider rider = searchRiderById(riderIds[i]);
            if (rider == null || rider.getSchedule().findKey(timeSlot)) 
                return -1;
            ridersList[i] = rider;                     // add to array for later use
        }

    //Create a new shared ride object
    SharedRide ride;
        try {
            ride = new SharedRide(nextRideId, pickupLocation, dropoffLocation, timeSlot, driver);
        } catch (IllegalArgumentException e) {
            return -1;
        }
    
    //Add the ride to the rides index trees and to the schedules of the driver and all riders.
    driver.getSchedule().insert(timeSlot, ride);   
    for (IRider iRider : ridersList) {
        ride.addParticipant(iRider);
        iRider.getSchedule().insert(timeSlot, ride);}

    int id = ride.getRideId();
    rides.insert(id, ride);
    addToIndex(ridesByPickupLocation, pickupLocation, id, ride);
    addToIndex(ridesByPickupTime, timeSlot.getStart(), id, ride);

    // Increment nextRideId for the next ride to be scheduled
    nextRideId++;
    return id;


    }

	// Deletes the ride from every index and from the schedules of its driver and riders.
	// Returns false if there is no ride with this ID.
	public boolean cancelRide(int rideId){
    if (!rides.findKey(rideId))          // no ride with this ID
            return false;
    deleteRide(rides.retrieve()); 
    return true;

    }

	// Rides from the pickup location, sorted by ride ID.
	public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation){
        return findInIndex(ridesByPickupLocation, pickupLocation);
    }

	// Rides of any rider with this full name (found through the riders' schedules),
	// each ride once, sorted by ride ID.
	public LinkedList<IRide> searchRidesByRiderName(String riderName){

        IBST<Integer, IRide> tmp = new BST<Integer, IRide>(); //BST to hold unique rides found for riders with the given name

        LinkedList<IRider> sameName = findInIndex(ridersByName, riderName); //LinkdedList of all riders with the given name

         if (!sameName.empty()) { //If there are riders with the given name, loop through them and add their rides to the tmp BST
            sameName.findFirst();
            while (true) {
                LinkedList<IRide> schedule = sameName.retrieve().getSchedule().inOrder();
                if (!schedule.empty()) {
                    schedule.findFirst();
                    while (true) {
                        IRide ride = schedule.retrieve();
                        tmp.insert(ride.getRideId(), ride);   // here duplicate shared ride ignored by insert()
                        if (schedule.last())
                            break;
                        schedule.findNext();
                    }
                }
                if (sameName.last())
                    break;
                sameName.findNext();
            }
    }
        return tmp.inOrder();
    }

	// Participants of the shared ride with this ID, sorted by rider ID.
	public LinkedList<IRider> getSharedRideParticipants(int rideId){
        //Check if the ride exist and shared ride. If not, return an empty list.

        if (!rides.findKey(rideId))  // if ride is not found, return empty list
            return new LinkedList<IRider>();

        IRide ride = rides.retrieve(); //if found, findKey returns true and put the current on the ride, retrieve the ride object
        if (!(ride instanceof ISharedRide))  // if not shared ride, return empty list
            return new LinkedList<IRider>();
        
        // If it is a shared ride, cast the ride to ISharedRide and return the participants.
        ISharedRide sharedRide = (ISharedRide) ride; 
        return sharedRide.getParticipants();
    }


	// All rides, alphabetically by pickup location (ties by ride ID).
	public LinkedList<IRide> getAllRidesAlphabetically(){
         return combineTrees(ridesByPickupLocation.inOrder());
    }

	// Rides with from <= pickup date/time <= to, sorted by pickup date/time, then ride ID.
	public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to){
        if (from == null || to == null)
            return new LinkedList<IRide>();

        LinkedList<IBST<Integer, IRide>> treesInRange = ridesByPickupTime.rangeSearch(from, to);
        return combineTrees(treesInRange);
    }

 

    // Number of nodes visited when the rider-ID index is searched for this ID.
public int nbKeyCompRiderById(int riderId) {
        return riders.nbKeyComp(riderId);
    }

    // Size of the index (for a BST inside a BST: the number of keys of the outer BST).
    public int indexSize(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID:             return riders.size();
            case RIDERS_BY_NAME:           return ridersByName.size();
            case RIDERS_BY_HOME_CITY:      return ridersByCity.size();
            case DRIVERS_BY_ID:            return drivers.size();
            case DRIVERS_BY_PLATE:         return driversByPlate.size();
            case DRIVERS_BY_VEHICLE_TYPE:  return driversByType.size();
            case RIDES_BY_ID:              return rides.size();
            case RIDES_BY_PICKUP_LOCATION: return ridesByPickupLocation.size();
            case RIDES_BY_PICKUP_TIME:     return ridesByPickupTime.size();
            default: throw new IllegalArgumentException("Unknown index: " + index);
        }
    }

    // Height of the index (for a BST inside a BST: the height of the outer BST).
    public int indexHeight(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID:             return riders.height();
            case RIDERS_BY_NAME:           return ridersByName.height();
            case RIDERS_BY_HOME_CITY:      return ridersByCity.height();
            case DRIVERS_BY_ID:            return drivers.height();
            case DRIVERS_BY_PLATE:         return driversByPlate.height();
            case DRIVERS_BY_VEHICLE_TYPE:  return driversByType.height();
            case RIDES_BY_ID:              return rides.height();
            case RIDES_BY_PICKUP_LOCATION: return ridesByPickupLocation.height();
            case RIDES_BY_PICKUP_TIME:     return ridesByPickupTime.height();
            default: throw new IllegalArgumentException("Unknown index: " + index);
        }
    }

    private <P extends IPerson> IBST<Integer, P> buildBalancedIdIndex(IBST<Integer, P> original, P[] sorted) {

        IBST<Integer, P> balanced = new BST<>();

        if (original.empty()) {
            return balanced;
        }

        LinkedList<P> people = original.inOrder();
        people.findFirst();

        for (int i = 0; i < sorted.length; i++) {
            sorted[i] = people.retrieve();

            if (!people.last()) {
                people.findNext();
            }
        }

        insertMiddleFirst(balanced, sorted, 0, sorted.length - 1);
        return balanced;
    }

    private <P extends IPerson> void insertMiddleFirst(
            IBST<Integer, P> tree, P[] sorted, int low, int high) {

        if (low > high) {
            return;
        }

        int middle = low + (high - low) / 2;
        P person = sorted[middle];
        tree.insert(person.getId(), person);

        insertMiddleFirst(tree, sorted, low, middle - 1);
        insertMiddleFirst(tree, sorted, middle + 1, high);
    }
}