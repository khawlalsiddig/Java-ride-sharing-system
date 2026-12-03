
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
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

            return loadedCount;
        } catch (FileNotFoundException e) {
            return -1;
        }
    }
        

public boolean loadRidesFromCSV(String ridesFilePath) {
    try (Scanner scanner = new Scanner(new File(ridesFilePath))) {
        while (scanner.hasNextLine()) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split(",", -1);
            if (parts.length < 7) return false;

            String type = parts[0].trim().toUpperCase();
            String pickupLocation = parts[1].trim();
            IDateTime pickupTime = parseDate(parts[2].trim());
            IDateTime dropoffTime = parseDate(parts[3].trim());
            String dropoffLocation = parts[4].trim();
            int driverId = Integer.parseInt(parts[5].trim());

            if (type.equals("PRIVATE")) {
                // parts[6] is a single rider id
                int riderId = Integer.parseInt(parts[6].trim());
                schedulePrivateRide(pickupLocation, pickupTime, dropoffTime,
                        dropoffLocation, riderId, driverId);
            } else if (type.equals("SHARED")) {
                // parts[6] is several ids separated by ';'
                String[] idsStr = parts[6].trim().split(";");
                int[] riderIds = new int[idsStr.length];
                for (int i = 0; i < idsStr.length; i++)
                    riderIds[i] = Integer.parseInt(idsStr[i].trim());
                scheduleSharedRide(pickupLocation, pickupTime, dropoffTime,
                        dropoffLocation, riderIds, driverId);
            } else {
                return false; // invalid ride type
            }

        }
        return true;
    } catch (FileNotFoundException | RuntimeException e) {
        return false;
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


    //======================== driver =========================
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
    if ( pickupLocation == null || dropoffLocation == null || timeSlot == null) 
        return -1;
    IRider rider = searchRiderById(riderId);
    IDriver driver = searchDriverById(driverId);
    if (rider == null || driver == null)
        return -1;
    if (hasPrivateConflict(riderId, driverId, timeSlot.getStart(), timeSlot.getEnd()))
        return -1;
    


    }

	// Same rules for every rider; riderIds must hold at least two IDs and no
	// duplicates. If any check fails nothing changes. Returns the new ride ID, or -1.
	public int scheduleSharedRide(String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, int[] riderIds, int driverId){




    }

	// Deletes the ride from every index and from the schedules of its driver and riders.
	// Returns false if there is no ride with this ID.
	public boolean cancelRide(int rideId){



    }

	// Rides from the pickup location, sorted by ride ID.
	public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation);

	// Rides of any rider with this full name (found through the riders' schedules),
	// each ride once, sorted by ride ID.
	public LinkedList<IRide> searchRidesByRiderName(String riderName);

	// Participants of the shared ride with this ID, sorted by rider ID.
	public LinkedList<IRider> getSharedRideParticipants(int rideId);

	// All rides, alphabetically by pickup location (ties by ride ID).
	public LinkedList<IRide> getAllRidesAlphabetically();

	// Rides with from <= pickup date/time <= to, sorted by pickup date/time, then ride ID.
	public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to);

	// Drivers of the vehicle type with no ride overlapping the time slot, sorted by ID.
	public LinkedList<IDriver> findAvailableDrivers(ITimeSlot timeSlot, VehicleType vehicleType);
 
    //Usefull private methods for Conflict detection 
    private boolean overlaps(IDateTime pickOld, IDateTime dropOld, IDateTime pickNew, IDateTime dropNew) {
        return pickOld.compareTo(dropNew) < 0 && pickNew.compareTo(dropOld)< 0;
    }

    private boolean hasPrivateConflict(int riderId, int driverId,IDateTime pickup, IDateTime dropoff) {
    LinkedList<IRide> all = rides.getAllAlphabetically();
    if (all.empty()) 
        return false;
    
    all.findFirst();
    while (true) {
        IRide existing = all.retrieve();

        if (overlaps(pickup, dropoff,existing.getPickupTime(),existing.getDropoffTime())) {
            if (existing.getDriver().getId() == driverId || existing.hasRider(riderId))
                return true;
        }
        if (all.last()) 
            break;
        all.findNext();
    }
    return false;
}

private boolean hasSharedConflict(int[] riderIds, int driverId,IDateTime pickup, IDateTime dropoff){
LinkedList<IRide> all = rides.getAllAlphabetically();

    if (all.empty()) 
        return false;

    all.findFirst();
    while (true) { //Going through the Rides to check for conflicts
        IRide existing = all.retrieve();

            if (overlaps(pickup, dropoff,existing.getPickupTime(),existing.getDropoffTime())) {
                if (existing.getDriver().getId() == driverId )
                    return true;

                for (int i =0; i<riderIds.length;i++){//Going through the riderIds
                    if (existing.hasRider(riderIds[i]))
                        return true;
                }
            }
            if (all.last()) 
            break;
        all.findNext();
     }
    return false;
}





    


    //===================================================================================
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
