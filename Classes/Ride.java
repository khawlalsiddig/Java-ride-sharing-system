public abstract class Ride implements IRide  {

    private final ITimeSlot timeSlot;
    private final int rideId;               // unique internal ride ID (immutable)
    private final String pickupLocation;
    private final String dropoffLocation;
    private final IDriver driver;


    protected Ride(int rideId,String pickupLocation, String dropoffLocation, ITimeSlot timeSlot, IDriver driver) {
        checkLocation(pickupLocation, "Pickup location");
        checkLocation(dropoffLocation, "Drop-off location");
        if (timeSlot == null) {
            throw new IllegalArgumentException("A ride must have a time slot.");
        }
        if (driver == null) {
            throw new IllegalArgumentException("A ride must have a driver.");
        }
        this.rideId = rideId ;
        this.pickupLocation = pickupLocation;
        this.timeSlot = timeSlot;
        this.dropoffLocation = dropoffLocation;
        this.driver = driver;
    }

    // Throws IllegalArgumentException if the location is null or blank.
    private static void checkLocation(String location, String str) {
        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException(str + " cannot be empty.");
        }
    }

//Getters
    
    public int getRideId() { return rideId; }

    
    public String getPickupLocation() { return pickupLocation; }

    public String getDropoffLocation() { return dropoffLocation; }

    public ITimeSlot getTimeSlot() { return timeSlot; }

    public IDriver getDriver() { return driver; }
    

    public abstract boolean hasRider(int riderId);

    public int compareTo(IRide other) {
        return Integer.compare(rideId, other.getRideId());
    }

    
    public String toString() {
        return "Ride #" + rideId
                + "\n" + pickupLocation + " (" + timeSlot.getStart().format() + ")"
                + " -> " + dropoffLocation + " (" + timeSlot.getEnd().format() + ")"
                + "\n" + "Driver: " + driver.getName() + " (ID " + driver.getId() + ")";
    }
}