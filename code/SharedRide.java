/**
 * A carpool ride. Its participants are stored in a BST keyed by rider ID, so
 * adding, removing and finding a participant are all O(h).
 */
public class SharedRide extends Ride implements ISharedRide {

    private final IBST<Integer, IRider> participants = new BST<Integer, IRider>();

    /**
     * Creates a shared ride without participants.
     *
     * @throws IllegalArgumentException if the common ride data is invalid
     *         (see {@link Ride})
     */
    public SharedRide(int rideId, String pickupLocation, String dropoffLocation,
                      ITimeSlot timeSlot, IDriver driver) {
        super(rideId, pickupLocation, dropoffLocation, timeSlot, driver);
    }

    /** @return a new list with the participants sorted by rider ID. */
    @Override
    public LinkedList<IRider> getParticipants() {
        return participants.inOrder();
    }

    /** @return false if the rider is null or already on this ride. */
    @Override
    public boolean addParticipant(IRider rider) {
        if (rider == null) {
            return false;
        }
        return participants.insert(rider.getId(), rider);   // false if the ID exists
    }

    /** @return true if a participant with that ID was found and removed. */
    @Override
    public boolean removeParticipantById(int riderId) {
        return participants.removeKey(riderId);
    }

    @Override
    public boolean isEmpty() {
        return participants.empty();
    }

    @Override
    public boolean hasRider(int riderId) {
        return participants.findKey(riderId);
    }

    @Override
    public String toString() {
        String names = "";
        LinkedList<IRider> riders = participants.inOrder();
        if (!riders.empty()) {
            riders.findFirst();
            while (true) {
                IRider r = riders.retrieve();
                names += r.getName() + " (ID " + r.getId() + ")";
                if (riders.last()) {
                    break;
                }
                names += ", ";
                riders.findNext();
            }
        }
        return "[SHARED] " + describe() + " | Riders: " + names;
    }
}
