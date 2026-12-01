public class Driver extends Person implements IDriver {
    private final String vehiclePlate;
    private final VehicleType vehicleType;

    public Driver(int id, String name, String phoneNumber, String vehiclePlate, VehicleType vehicleType) {
        super(id, name, phoneNumber);
        if (vehiclePlate == null || !vehiclePlate.matches("[A-Z]{3}[0-9]{4}")) {
            throw new IllegalArgumentException(
                    "The vehicle plate must be 3 uppercase letters followed by 4 digits.");
        }
        if (vehicleType == null) {
            throw new IllegalArgumentException("Vehicle type cannot be null.");
        }
        this.vehiclePlate = vehiclePlate;
        this.vehicleType = vehicleType;
    }

    public String getVehiclePlate() {
        return vehiclePlate;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }
    

    public int compareTo(IDriver other) {
        return Integer.compare(this.getId(), other.getId());
    }

    public String toString() {
        return super.toString() + ", vehiclePlate='" + vehiclePlate + '\'' +
                ", vehicleType=" + vehicleType;
    }
    
}
