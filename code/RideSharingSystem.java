import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

/**
 * The Ride-Sharing System (Phase 2).
 *
 * All data is stored in the nine BST indexes of the assignment (Section 2.3),
 * plus the schedule BST of every person and the participant BST of every
 * shared ride. A BST can hold each key only once, so a field that several
 * objects may share (a name, a city, a vehicle type, a pickup location, a
 * pickup date/time) is indexed by a BST whose data are inner BSTs keyed by ID.
 *
 * The indexes only hold references to the same objects, never copies. This
 * class never prints anything; every result is returned.
 *
 * Notation: n riders, m drivers, r rides, h the height of a tree and k the
 * number of results.
 */
public class RideSharingSystem implements IRideSharingSystem {

    // ---------------------------------------------------------------- indexes

    private final IBST<Integer, IRider> ridersById = new BST<Integer, IRider>();
    private final IBST<String, IBST<Integer, IRider>> ridersByName =
            new BST<String, IBST<Integer, IRider>>();
    private final IBST<String, IBST<Integer, IRider>> ridersByCity =
            new BST<String, IBST<Integer, IRider>>();

    private final IBST<Integer, IDriver> driversById = new BST<Integer, IDriver>();
    private final IBST<String, IDriver> driversByPlate = new BST<String, IDriver>();
    private final IBST<VehicleType, IBST<Integer, IDriver>> driversByType =
            new BST<VehicleType, IBST<Integer, IDriver>>();

    private final IBST<Integer, IRide> ridesById = new BST<Integer, IRide>();
    private final IBST<String, IBST<Integer, IRide>> ridesByPickupLocation =
            new BST<String, IBST<Integer, IRide>>();
    private final IBST<IDateTime, IBST<Integer, IRide>> ridesByPickupTime =
            new BST<IDateTime, IBST<Integer, IRide>>();

    /** The ID given to the next ride that is scheduled successfully. */
    private int nextRideId = 1;

    // ------------------------------------------------------------ CSV loading

    /**
     * Loads riders (riderId,name,email,phoneNumber,homeCity) in file order.
     * Lines that cannot be parsed or added are skipped.
     * @return the number of riders added, or -1 if the file cannot be opened
     */
    @Override
    public int loadRidersFromCSV(String ridersFilePath) {
        BufferedReader reader = openFile(ridersFilePath);
        if (reader == null) {
            return -1;
        }
        int added = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                IRider rider = parseRider(line);
                if (rider != null && addRider(rider)) {
                    added++;
                }
            }
            reader.close();
        } catch (IOException e) {
            return added;
        }
        return added;
    }

    /**
     * Loads drivers (driverId,name,phoneNumber,vehiclePlate,vehicleType) in file
     * order. Lines that cannot be parsed or added are skipped.
     * @return the number of drivers added, or -1 if the file cannot be opened
     */
    @Override
    public int loadDriversFromCSV(String driversFilePath) {
        BufferedReader reader = openFile(driversFilePath);
        if (reader == null) {
            return -1;
        }
        int added = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                IDriver driver = parseDriver(line);
                if (driver != null && addDriver(driver)) {
                    added++;
                }
            }
            reader.close();
        } catch (IOException e) {
            return added;
        }
        return added;
    }

    // ------------------------------------------------ bonus: balanced loading

    /**
     * Bonus. Loads riders so that the rider-ID index is balanced. Inserting IDs
     * in file order builds a tall tree when the file is sorted (a list in
     * disguise). Here all valid riders are read first and sorted by ID, then
     * inserted median first: the middle rider is the root, then the middle of
     * each half, and so on. The height becomes ceil(log2(n + 1)), the smallest
     * possible. Reading and sorting cost O(n log n); the insertions O(n log n).
     * If an ID occurs twice, the first line in the file is kept.
     * @return the number of riders added, or -1 if the file cannot be opened
     */
    public int loadRidersFromCSVBalanced(String ridersFilePath) {
        BufferedReader reader = openFile(ridersFilePath);
        if (reader == null) {
            return -1;
        }
        IRider[] riders = new IRider[16];
        int count = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                IRider rider = parseRider(line);
                if (rider != null) {
                    if (count == riders.length) {
                        IRider[] bigger = new IRider[2 * count];
                        System.arraycopy(riders, 0, bigger, 0, count);
                        riders = bigger;
                    }
                    riders[count++] = rider;
                }
            }
            reader.close();
        } catch (IOException e) {
            // keep the riders read so far
        }
        IRider[] valid = new IRider[count];
        System.arraycopy(riders, 0, valid, 0, count);
        mergeSort(valid);
        return addRidersBalanced(valid, 0, removeDuplicates(valid) - 1);
    }

    /**
     * Bonus. Same as {@link #loadRidersFromCSVBalanced} for the driver-ID index.
     * (Two drivers with the same plate but different IDs cannot both be added;
     * which one is kept then depends on the median-first insertion order.)
     * @return the number of drivers added, or -1 if the file cannot be opened
     */
    public int loadDriversFromCSVBalanced(String driversFilePath) {
        BufferedReader reader = openFile(driversFilePath);
        if (reader == null) {
            return -1;
        }
        IDriver[] drivers = new IDriver[16];
        int count = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                IDriver driver = parseDriver(line);
                if (driver != null) {
                    if (count == drivers.length) {
                        IDriver[] bigger = new IDriver[2 * count];
                        System.arraycopy(drivers, 0, bigger, 0, count);
                        drivers = bigger;
                    }
                    drivers[count++] = driver;
                }
            }
            reader.close();
        } catch (IOException e) {
            // keep the drivers read so far
        }
        IDriver[] valid = new IDriver[count];
        System.arraycopy(drivers, 0, valid, 0, count);
        mergeSort(valid);
        return addDriversBalanced(valid, 0, removeDuplicates(valid) - 1);
    }

    /**
     * Keeps only the first of several equal elements (same ID) in a sorted array.
     * The merge sort is stable, so the first one is the one that came first in
     * the file, exactly as when the file is loaded in file order.
     * @return the number of elements that remain, at the start of the array
     */
    private static <E extends Comparable<E>> int removeDuplicates(E[] sorted) {
        if (sorted.length == 0) {
            return 0;
        }
        int kept = 1;
        for (int i = 1; i < sorted.length; i++) {
            if (sorted[i].compareTo(sorted[kept - 1]) != 0) {
                sorted[kept++] = sorted[i];
            }
        }
        return kept;
    }

    /** Adds sorted[low..high] median first. @return the number of riders added. */
    private int addRidersBalanced(IRider[] sorted, int low, int high) {
        if (low > high) {
            return 0;
        }
        int middle = (low + high) / 2;
        int added = addRider(sorted[middle]) ? 1 : 0;
        return added + addRidersBalanced(sorted, low, middle - 1)
                + addRidersBalanced(sorted, middle + 1, high);
    }

    /** Adds sorted[low..high] median first. @return the number of drivers added. */
    private int addDriversBalanced(IDriver[] sorted, int low, int high) {
        if (low > high) {
            return 0;
        }
        int middle = (low + high) / 2;
        int added = addDriver(sorted[middle]) ? 1 : 0;
        return added + addDriversBalanced(sorted, low, middle - 1)
                + addDriversBalanced(sorted, middle + 1, high);
    }

    /**
     * Stable merge sort (equal elements keep their order), O(n log n). Riders and
     * drivers are compared by ID through compareTo.
     */
    private static <E extends Comparable<E>> void mergeSort(E[] a) {
        E[] buffer = a.clone();
        mergeSort(a, buffer, 0, a.length - 1);
    }

    private static <E extends Comparable<E>> void mergeSort(E[] a, E[] buffer, int low, int high) {
        if (low >= high) {
            return;
        }
        int middle = (low + high) / 2;
        mergeSort(a, buffer, low, middle);
        mergeSort(a, buffer, middle + 1, high);
        int i = low, j = middle + 1, k = low;
        while (i <= middle && j <= high) {
            if (a[i].compareTo(a[j]) <= 0) {      // <= keeps the sort stable
                buffer[k++] = a[i++];
            } else {
                buffer[k++] = a[j++];
            }
        }
        while (i <= middle) {
            buffer[k++] = a[i++];
        }
        while (j <= high) {
            buffer[k++] = a[j++];
        }
        for (k = low; k <= high; k++) {
            a[k] = buffer[k];
        }
    }

    /** @return the rider described by the CSV line, or null if the line is not valid. */
    private IRider parseRider(String line) {
        String[] f = splitLine(line);
        if (f == null || f.length != 5) {
            return null;
        }
        try {
            return new Rider(Integer.parseInt(f[0]), f[1], f[2], f[3], f[4]);
        } catch (IllegalArgumentException e) {
            return null;                    // bad number or invalid rider data
        }
    }

    /** @return the driver described by the CSV line, or null if the line is not valid. */
    private IDriver parseDriver(String line) {
        String[] f = splitLine(line);
        if (f == null || f.length != 5) {
            return null;
        }
        try {
            VehicleType type = VehicleType.valueOf(f[4].toUpperCase().replace(' ', '_'));
            return new Driver(Integer.parseInt(f[0]), f[1], f[2], f[3], type);
        } catch (IllegalArgumentException e) {
            return null;                    // bad number, plate, phone or vehicle type
        }
    }

    /**
     * Loads rides (rideType,pickupLocation,pickupDateTime,dropoffDateTime,
     * dropoffLocation,driverId,riderIds), scheduling every line in file order.
     * Rider IDs of a shared ride are separated by semicolons.
     * @return the number of rides scheduled, or -1 if the file cannot be opened
     */
    @Override
    public int loadRidesFromCSV(String ridesFilePath) {
        BufferedReader reader = openFile(ridesFilePath);
        if (reader == null) {
            return -1;
        }
        int added = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] f = splitLine(line);
                if (f == null || f.length != 7) {
                    continue;
                }
                try {
                    ITimeSlot slot = new TimeSlot(DateTime.parse(f[2]), DateTime.parse(f[3]));
                    int driverId = Integer.parseInt(f[5]);
                    String[] idTexts = f[6].split(";");
                    int[] riderIds = new int[idTexts.length];
                    for (int i = 0; i < idTexts.length; i++) {
                        riderIds[i] = Integer.parseInt(idTexts[i].trim());
                    }
                    int id = -1;
                    if (f[0].equalsIgnoreCase("PRIVATE") && riderIds.length == 1) {
                        id = schedulePrivateRide(f[1], f[4], slot, riderIds[0], driverId);
                    } else if (f[0].equalsIgnoreCase("SHARED")) {
                        id = scheduleSharedRide(f[1], f[4], slot, riderIds, driverId);
                    }
                    if (id != -1) {
                        added++;
                    }
                } catch (IllegalArgumentException e) {
                    // bad number, date or time slot: skip the line
                }
            }
            reader.close();
        } catch (IOException e) {
            return added;
        }
        return added;
    }

    /** @return a reader for the file, or null if the path is null or cannot be opened. */
    private BufferedReader openFile(String path) {
        if (path == null) {
            return null;
        }
        try {
            return new BufferedReader(new FileReader(path));
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Splits a CSV line by commas and trims each field.
     * @return the fields, or null for an empty line
     */
    private String[] splitLine(String line) {
        line = line.trim();
        if (line.isEmpty()) {
            return null;
        }
        String[] fields = line.split(",", -1);
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].trim();
        }
        return fields;
    }

    // ----------------------------------------------------------------- riders

    /**
     * Adds a rider to the three rider indexes. Uniqueness is checked first, so a
     * rejected rider is not left in any index. O(h).
     * @return false if the rider is null or a rider with the same ID exists
     */
    @Override
    public boolean addRider(IRider rider) {
        if (rider == null || ridersById.findKey(rider.getId())) {
            return false;
        }
        ridersById.insert(rider.getId(), rider);
        addToIndex(ridersByName, rider.getName(), rider.getId(), rider);
        addToIndex(ridersByCity, rider.getHomeCity(), rider.getId(), rider);
        return true;
    }

    /** @return the rider with this ID, or null. O(h). */
    @Override
    public IRider searchRiderById(int riderId) {
        return ridersById.findKey(riderId) ? ridersById.retrieve() : null;
    }

    /** @return the riders with exactly this full name, sorted by ID. O(h + k). */
    @Override
    public LinkedList<IRider> searchRidersByName(String fullName) {
        return lookup(ridersByName, trimmed(fullName));
    }

    /** @return the riders from this home city, sorted by ID. O(h + k). */
    @Override
    public LinkedList<IRider> searchRidersByHomeCity(String homeCity) {
        return lookup(ridersByCity, trimmed(homeCity));
    }

    /** @return all riders sorted by ID (one in-order traversal). O(n). */
    @Override
    public LinkedList<IRider> getAllRiders() {
        return ridersById.inOrder();
    }

    /**
     * Removes a rider. The rider's private rides are deleted; the rider is taken
     * off the shared rides, and a shared ride left without riders is deleted.
     * The rider is then removed from the three rider indexes.
     * @return false if there is no such rider
     */
    @Override
    public boolean removeRider(int riderId) {
        IRider rider = searchRiderById(riderId);
        if (rider == null) {
            return false;
        }
        // inOrder() returns a copy, so the schedule may change while we walk it.
        LinkedList<IRide> rides = rider.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                IRide ride = rides.retrieve();
                if (ride instanceof ISharedRide) {
                    ISharedRide shared = (ISharedRide) ride;
                    shared.removeParticipantById(riderId);
                    rider.getSchedule().removeKey(ride.getTimeSlot());
                    if (shared.isEmpty()) {
                        deleteRide(ride);              // nobody is left on this ride
                    }
                } else {
                    deleteRide(ride);                  // private ride of this rider
                }
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
        }
        ridersById.removeKey(riderId);
        removeFromIndex(ridersByName, rider.getName(), riderId);
        removeFromIndex(ridersByCity, rider.getHomeCity(), riderId);
        return true;
    }

    // ---------------------------------------------------------------- drivers

    /**
     * Adds a driver to the three driver indexes. Uniqueness of the ID and of the
     * plate is checked first. O(h).
     * @return false if the driver is null or the ID or the plate already exists
     */
    @Override
    public boolean addDriver(IDriver driver) {
        if (driver == null || driversById.findKey(driver.getId())
                || driversByPlate.findKey(driver.getVehiclePlate())) {
            return false;
        }
        driversById.insert(driver.getId(), driver);
        driversByPlate.insert(driver.getVehiclePlate(), driver);
        addToIndex(driversByType, driver.getVehicleType(), driver.getId(), driver);
        return true;
    }

    /** @return the driver with this ID, or null. O(h). */
    @Override
    public IDriver searchDriverById(int driverId) {
        return driversById.findKey(driverId) ? driversById.retrieve() : null;
    }

    /** @return the drivers of this vehicle type, sorted by ID. O(h + k). */
    @Override
    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType vehicleType) {
        return lookup(driversByType, vehicleType);
    }

    /** @return all drivers sorted by ID (one in-order traversal). O(m). */
    @Override
    public LinkedList<IDriver> getAllDrivers() {
        return driversById.inOrder();
    }

    /**
     * Removes a driver together with every ride assigned to them, then removes
     * the driver from the three driver indexes.
     * @return false if there is no such driver
     */
    @Override
    public boolean removeDriver(int driverId) {
        IDriver driver = searchDriverById(driverId);
        if (driver == null) {
            return false;
        }
        LinkedList<IRide> rides = driver.getSchedule().inOrder();   // a copy
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                deleteRide(rides.retrieve());
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
        }
        driversById.removeKey(driverId);
        driversByPlate.removeKey(driver.getVehiclePlate());
        removeFromIndex(driversByType, driver.getVehicleType(), driverId);
        return true;
    }

    // ------------------------------------------------------------- scheduling

    /**
     * Schedules a private ride if the rider and the driver exist and the time
     * slot overlaps no ride of either of them (one schedule search each).
     * Nothing changes if any check fails. O(h) for a fixed number of searches
     * and insertions.
     * @return the new ride ID, or -1
     */
    @Override
    public int schedulePrivateRide(String pickupLocation, String dropoffLocation,
            ITimeSlot timeSlot, int riderId, int driverId) {
        if (timeSlot == null) {
            return -1;
        }
        IRider rider = searchRiderById(riderId);
        IDriver driver = searchDriverById(driverId);
        if (rider == null || driver == null) {
            return -1;
        }
        if (rider.getSchedule().findKey(timeSlot) || driver.getSchedule().findKey(timeSlot)) {
            return -1;                                   // time conflict
        }
        IRide ride;
        try {
            ride = new PrivateRide(nextRideId, pickupLocation, dropoffLocation,
                    timeSlot, rider, driver);
        } catch (IllegalArgumentException e) {
            return -1;                                   // empty location, etc.
        }
        rider.getSchedule().insert(timeSlot, ride);
        registerRide(ride);
        return ride.getRideId();
    }

    /**
     * Schedules a shared ride. It needs a driver and at least two different,
     * existing riders, and the time slot must overlap no ride of the driver or
     * of any rider. Nothing changes if any check fails. O(p * h) for p riders.
     * @return the new ride ID, or -1
     */
    @Override
    public int scheduleSharedRide(String pickupLocation, String dropoffLocation,
            ITimeSlot timeSlot, int[] riderIds, int driverId) {
        if (timeSlot == null || riderIds == null || riderIds.length < 2) {
            return -1;
        }
        IDriver driver = searchDriverById(driverId);
        if (driver == null || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }
        // Check every rider before changing anything. A temporary BST keyed by
        // rider ID finds duplicates and keeps the riders for the next step.
        IBST<Integer, IRider> checked = new BST<Integer, IRider>();
        for (int i = 0; i < riderIds.length; i++) {
            IRider rider = searchRiderById(riderIds[i]);
            if (rider == null || rider.getSchedule().findKey(timeSlot)) {
                return -1;                               // missing rider or time conflict
            }
            if (!checked.insert(riderIds[i], rider)) {
                return -1;                               // same rider listed twice
            }
        }
        SharedRide ride;
        try {
            ride = new SharedRide(nextRideId, pickupLocation, dropoffLocation,
                    timeSlot, driver);
        } catch (IllegalArgumentException e) {
            return -1;
        }
        LinkedList<IRider> riders = checked.inOrder();
        riders.findFirst();                              // at least two riders here
        while (true) {
            IRider rider = riders.retrieve();
            ride.addParticipant(rider);
            rider.getSchedule().insert(timeSlot, ride);
            if (riders.last()) {
                break;
            }
            riders.findNext();
        }
        registerRide(ride);
        return ride.getRideId();
    }

    /**
     * Stores a new ride in the driver's schedule and in the three ride indexes,
     * then consumes its ID. The riders' schedules are updated by the caller.
     */
    private void registerRide(IRide ride) {
        ride.getDriver().getSchedule().insert(ride.getTimeSlot(), ride);
        ridesById.insert(ride.getRideId(), ride);
        addToIndex(ridesByPickupLocation, ride.getPickupLocation(), ride.getRideId(), ride);
        addToIndex(ridesByPickupTime, ride.getTimeSlot().getStart(), ride.getRideId(), ride);
        nextRideId++;
    }

    /**
     * Deletes a ride from the three ride indexes and from the schedules of its
     * driver and of its riders. O(p * h) for a ride with p riders.
     * @return false if there is no ride with this ID
     */
    @Override
    public boolean cancelRide(int rideId) {
        if (!ridesById.findKey(rideId)) {
            return false;
        }
        deleteRide(ridesById.retrieve());
        return true;
    }

    /** Removes the ride from every index and from every schedule that holds it. */
    private void deleteRide(IRide ride) {
        ITimeSlot slot = ride.getTimeSlot();
        ridesById.removeKey(ride.getRideId());
        removeFromIndex(ridesByPickupLocation, ride.getPickupLocation(), ride.getRideId());
        removeFromIndex(ridesByPickupTime, slot.getStart(), ride.getRideId());
        ride.getDriver().getSchedule().removeKey(slot);
        // A private ride has one rider, a shared ride has its remaining participants.
        LinkedList<IRider> riders = ridersOf(ride);
        if (!riders.empty()) {
            riders.findFirst();
            while (true) {
                riders.retrieve().getSchedule().removeKey(slot);
                if (riders.last()) {
                    break;
                }
                riders.findNext();
            }
        }
    }

    /** @return a new list with the riders taking part in the ride. */
    private LinkedList<IRider> ridersOf(IRide ride) {
        if (ride instanceof ISharedRide) {
            return ((ISharedRide) ride).getParticipants();
        }
        LinkedList<IRider> result = new LinkedList<IRider>();
        if (ride instanceof IPrivateRide) {
            result.addLast(((IPrivateRide) ride).getRider());
        }
        return result;
    }

    // ---------------------------------------------------------- ride searches

    /** @return the rides from this pickup location, sorted by ride ID. O(h + k). */
    @Override
    public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation) {
        return lookup(ridesByPickupLocation, trimmed(pickupLocation));
    }

    /**
     * Rides of every rider with this full name, found through the riders'
     * schedules. A ride shared by two riders with the same name is returned
     * once. A temporary BST keyed by ride ID removes duplicates and sorts.
     * O(h + k * q * h) for k riders with that name and q rides each.
     */
    @Override
    public LinkedList<IRide> searchRidesByRiderName(String riderName) {
        IBST<Integer, IRide> found = new BST<Integer, IRide>();
        LinkedList<IRider> riders = searchRidersByName(riderName);
        if (!riders.empty()) {
            riders.findFirst();
            while (true) {
                LinkedList<IRide> rides = riders.retrieve().getSchedule().inOrder();
                if (!rides.empty()) {
                    rides.findFirst();
                    while (true) {
                        IRide ride = rides.retrieve();
                        found.insert(ride.getRideId(), ride);   // false if already there
                        if (rides.last()) {
                            break;
                        }
                        rides.findNext();
                    }
                }
                if (riders.last()) {
                    break;
                }
                riders.findNext();
            }
        }
        return found.inOrder();
    }

    /**
     * @return the participants of the shared ride with this ID, sorted by rider
     *         ID; an empty list if there is no such shared ride. O(h + k).
     */
    @Override
    public LinkedList<IRider> getSharedRideParticipants(int rideId) {
        if (ridesById.findKey(rideId) && ridesById.retrieve() instanceof ISharedRide) {
            return ((ISharedRide) ridesById.retrieve()).getParticipants();
        }
        return new LinkedList<IRider>();
    }

    /**
     * All rides alphabetically by pickup location, ties by ride ID. The outer
     * BST is already ordered by location and each inner BST by ride ID, so one
     * in-order traversal of each is enough (no sorting). O(r).
     */
    @Override
    public LinkedList<IRide> getAllRidesAlphabetically() {
        return flatten(ridesByPickupLocation.inOrder());
    }

    /**
     * Rides whose pickup date/time is between from and to (both included),
     * sorted by pickup date/time, then ride ID. O(h + k).
     */
    @Override
    public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to) {
        if (from == null || to == null) {
            return new LinkedList<IRide>();
        }
        return flatten(ridesByPickupTime.rangeSearch(from, to));
    }

    /**
     * Drivers of the vehicle type that have no ride overlapping the time slot,
     * sorted by ID. One schedule search per driver of that type: O(h + k * h).
     */
    @Override
    public LinkedList<IDriver> findAvailableDrivers(ITimeSlot timeSlot, VehicleType vehicleType) {
        LinkedList<IDriver> result = new LinkedList<IDriver>();
        if (timeSlot == null) {
            return result;
        }
        LinkedList<IDriver> drivers = searchDriversByVehicleType(vehicleType);
        if (drivers.empty()) {
            return result;
        }
        drivers.findFirst();
        while (true) {
            IDriver d = drivers.retrieve();
            if (!d.getSchedule().findKey(timeSlot)) {
                result.addLast(d);
            }
            if (drivers.last()) {
                break;
            }
            drivers.findNext();
        }
        return result;
    }

    // -------------------------------------------------------- tree statistics

    /** @return the number of nodes visited when searching the rider-ID index for this ID. O(h). */
    @Override
    public int nbKeyCompRiderById(int riderId) {
        return ridersById.nbKeyComp(riderId);
    }

    /** @return the number of keys of the index (of the outer BST for an inner-BST index). */
    @Override
    public int indexSize(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID:             return ridersById.size();
            case RIDERS_BY_NAME:           return ridersByName.size();
            case RIDERS_BY_HOME_CITY:      return ridersByCity.size();
            case DRIVERS_BY_ID:            return driversById.size();
            case DRIVERS_BY_PLATE:         return driversByPlate.size();
            case DRIVERS_BY_VEHICLE_TYPE:  return driversByType.size();
            case RIDES_BY_ID:              return ridesById.size();
            case RIDES_BY_PICKUP_LOCATION: return ridesByPickupLocation.size();
            case RIDES_BY_PICKUP_TIME:     return ridesByPickupTime.size();
            default:                       return 0;
        }
    }

    /** @return the height of the index (of the outer BST for an inner-BST index). */
    @Override
    public int indexHeight(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID:             return ridersById.height();
            case RIDERS_BY_NAME:           return ridersByName.height();
            case RIDERS_BY_HOME_CITY:      return ridersByCity.height();
            case DRIVERS_BY_ID:            return driversById.height();
            case DRIVERS_BY_PLATE:         return driversByPlate.height();
            case DRIVERS_BY_VEHICLE_TYPE:  return driversByType.height();
            case RIDES_BY_ID:              return ridesById.height();
            case RIDES_BY_PICKUP_LOCATION: return ridesByPickupLocation.height();
            case RIDES_BY_PICKUP_TIME:     return ridesByPickupTime.height();
            default:                       return 0;
        }
    }

    // ---------------------------------- helpers for BSTs inside BSTs (Sec. 2.3)

    /**
     * Adds an object to a non-unique-key index: if the outer key exists, the
     * object goes into its inner BST (keyed by ID); otherwise a new inner BST
     * is created and inserted under that key. O(h).
     */
    private <K extends Comparable<K>, T> void addToIndex(
            IBST<K, IBST<Integer, T>> index, K key, int id, T object) {
        if (index.findKey(key)) {
            index.retrieve().insert(id, object);
        } else {
            IBST<Integer, T> inner = new BST<Integer, T>();
            inner.insert(id, object);
            index.insert(key, inner);
        }
    }

    /**
     * Removes an object from a non-unique-key index. If this leaves the inner
     * BST empty, its key is removed from the outer BST as well. O(h).
     */
    private <K extends Comparable<K>, T> void removeFromIndex(
            IBST<K, IBST<Integer, T>> index, K key, int id) {
        if (index.findKey(key)) {
            IBST<Integer, T> inner = index.retrieve();
            inner.removeKey(id);
            if (inner.empty()) {
                index.removeKey(key);
            }
        }
    }

    /** @return the text without surrounding spaces (null stays null), so searches ignore them. */
    private static String trimmed(String text) {
        return text == null ? null : text.trim();
    }

    /** @return the objects stored under the key, sorted by ID; an empty list if none. */
    private <K extends Comparable<K>, T> LinkedList<T> lookup(
            IBST<K, IBST<Integer, T>> index, K key) {
        if (key != null && index.findKey(key)) {
            return index.retrieve().inOrder();
        }
        return new LinkedList<T>();
    }

    /** Joins the inner BSTs of a list into one list, keeping the order (one pass over all objects). */
    private <T> LinkedList<T> flatten(LinkedList<IBST<Integer, T>> trees) {
        LinkedList<T> result = new LinkedList<T>();
        if (trees.empty()) {
            return result;
        }
        trees.findFirst();
        while (true) {
            LinkedList<T> part = trees.retrieve().inOrder();
            if (!part.empty()) {
                part.findFirst();
                while (true) {
                    result.addLast(part.retrieve());
                    if (part.last()) {
                        break;
                    }
                    part.findNext();
                }
            }
            if (trees.last()) {
                break;
            }
            trees.findNext();
        }
        return result;
    }
}
