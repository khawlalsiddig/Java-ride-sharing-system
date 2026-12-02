public abstract class Person implements IPerson {
    private final int id;
    private String name;
    private String phoneNumber;
    private BST<ITimeSlot, IRide> schedule; // BST to store the rides associated with this person
    //Person constructor
    protected Person(int id, String name, String phoneNumber) {
        this.id = id;
        this.name = name;
        setPhoneNumber(phoneNumber); 
        this.schedule = new BST<>();
    }
    
    //return the unique ID of this person.
    public int getId(){
        return id;
    }
    //return the full name of this person.
    public String getName(){
        return name;
    }
    
    //return the phone number of this person.
    public String getPhoneNumber(){
        return phoneNumber;
    }
    /**
    * Sets the phone number of this person.
    * The phone number must be exactly 10 digits (numeric characters only,
    * e.g., "0551234567"). Implementations must validate the format and
    * throw IllegalArgumentException if it does not match.
    */
    public void setPhoneNumber(String phoneNumber) {
        if(phoneNumber == null || !phoneNumber.matches("\\d{10}")) {
            throw new IllegalArgumentException("The phone number must be 10 digits!");
        }
        this.phoneNumber = phoneNumber;
    }

    // Returns this person’s rides (as a rider or as the driver) in a BST keyed by timeslot.
    public IBST<ITimeSlot, IRide> getSchedule(){
        return schedule;
     }

    // Returns a formatted string describing this person.
    @Override
    public String toString() {
        return "Person ID =" + id + ", Name='" + name + "', PhoneNumber='" + phoneNumber + "'";
    }
}