/**
 * Abstract base class of every ride. Holds the data common to private and
 * shared rides. A ride is immutable: once created, none of its fields can
 * change, because the pickup location and the start of the time slot are keys
 * of BST indexes. Rides are compared by ride ID.
 */
public abstract class Ride implements IRide {

    private final int rideId;               // assigned by the system, never modified
    private final String pickupLocation;    // trimmed, never empty
    private final String dropoffLocation;   // trimmed, never empty
    private final ITimeSlot timeSlot;       // [pickup date/time, drop-off date/time)
    private final IDriver driver;           // the assigned driver

    /**
     * Creates a ride with the data shared by all ride types.
     *
     * @throws IllegalArgumentException if a location is null or empty, or the
     *         time slot or the driver is null
     */
    protected Ride(int rideId, String pickupLocation, String dropoffLocation,
                   ITimeSlot timeSlot, IDriver driver) {
        this.pickupLocation = checkLocation(pickupLocation);
        this.dropoffLocation = checkLocation(dropoffLocation);
        if (timeSlot == null) {
            throw new IllegalArgumentException("A ride needs a time slot.");
        }
        if (driver == null) {
            throw new IllegalArgumentException("A ride needs a driver.");
        }
        this.rideId = rideId;
        this.timeSlot = timeSlot;
        this.driver = driver;
    }

    /** Validates a location and returns it trimmed. */
    private static String checkLocation(String location) {
        if (location == null || location.trim().isEmpty()) {
            throw new IllegalArgumentException("Location cannot be empty.");
        }
        return location.trim();
    }

    @Override
    public int getRideId() {
        return rideId;
    }

    @Override
    public String getPickupLocation() {
        return pickupLocation;
    }

    @Override
    public String getDropoffLocation() {
        return dropoffLocation;
    }

    @Override
    public ITimeSlot getTimeSlot() {
        return timeSlot;
    }

    @Override
    public IDriver getDriver() {
        return driver;
    }

    /** Compares rides by ride ID. */
    @Override
    public int compareTo(IRide other) {
        return Integer.compare(rideId, other.getRideId());
    }

    /** Text shared by all ride types; the subclasses add their riders. */
    protected String describe() {
        return "Ride #" + rideId + " | " + pickupLocation + " ("
                + timeSlot.getStart().format() + ") -> " + dropoffLocation + " ("
                + timeSlot.getEnd().format() + ") | Driver: " + driver.getName()
                + " (ID " + driver.getId() + ")";
    }
}
