/** A ride with exactly one rider. */
public class PrivateRide extends Ride implements IPrivateRide {

    private final IRider rider;   // the only rider of this ride

    /**
     * Creates a private ride.
     *
     * @throws IllegalArgumentException if the rider is null or the common ride
     *         data is invalid (see {@link Ride})
     */
    public PrivateRide(int rideId, String pickupLocation, String dropoffLocation,
                       ITimeSlot timeSlot, IRider rider, IDriver driver) {
        super(rideId, pickupLocation, dropoffLocation, timeSlot, driver);
        if (rider == null) {
            throw new IllegalArgumentException("A private ride needs a rider.");
        }
        this.rider = rider;
    }

    @Override
    public IRider getRider() {
        return rider;
    }

    @Override
    public boolean hasRider(int riderId) {
        return rider.getId() == riderId;
    }

    @Override
    public String toString() {
        return "[PRIVATE] " + describe() + " | Rider: " + rider.getName()
                + " (ID " + rider.getId() + ")";
    }
}
