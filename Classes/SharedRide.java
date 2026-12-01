public class SharedRide extends Ride implements ISharedRide{

private final IBST<Integer, IRider> participants;

   public SharedRide(int rideId, String pickupLocation, String dropoffLocation,
                         ITimeSlot timeSlot, IDriver driver) {
    super(rideId, pickupLocation, dropoffLocation, timeSlot, driver);
    this.participants = new BST<>();

    }


    public LinkedList<IRider> getParticipants(){
      return participants.inOrder();
   }

    public boolean addParticipant(IRider rider) {
      if (rider == null) 
        return false;
      return participants.insert(rider.getId(), rider);
    }

    public boolean removeParticipantById(int riderId){
      return participants.removeKey(riderId);
    }


   public boolean hasRider(int riderId){
      return participants.findKey(riderId);
}

    public boolean isEmpty() {
        return participants.empty();
    }

    //With concatenation
public String toString() {
    String result = super.toString() + "\n" + "Type: Shared" + "\n" + "Riders: ";
    LinkedList<IRider> list = getParticipants();
    if (list.empty()) {
        return result + "none";
    }
    list.findFirst();
    while (true) {
        IRider r = list.retrieve();
        result = result + r.getName() + " (ID " + r.getId() + ")";
        if (list.last()) 
             break;
        result = result + ", ";        // comma between riders, none after the last
        list.findNext();
    }
    return result;
}

}