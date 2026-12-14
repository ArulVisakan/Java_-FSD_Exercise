package com.ridehailing.model.user;
import com.ridehailing.exception.CaptainBusyException;
import com.ridehailing.exception.CaptainNotEligibleException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.vehicle.Vehicle;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class Captain extends User {
    private static int counter = 2001;
    private final Vehicle vehicle;
    private CaptainStatus status = CaptainStatus.KYC_PENDING;
    private int maxPreferredTripKm;
    private Money duesOwed = Money.ZERO;
    private LocalDateTime lastFreeAt;
    private int offersReceived;
    private int offersAccepted;
    private final Set<String> excludedRideIds = new HashSet<>();

    public Captain(String name, String phone, Location location, Vehicle vehicle) {
        this(name, phone, location, vehicle, 60);
    }
    public Captain(String name, String phone, Location location, Vehicle vehicle, int maxPreferredTripKm) {
        this(name, phone, location, vehicle, maxPreferredTripKm, 0, 0, Money.ZERO);
    }
    public Captain(String name, String phone, Location location, Vehicle vehicle,
                   int maxPreferredTripKm, int pastRatingCount, int pastRatingTotal, Money openingDues) {
        super("CAP-" + counter++, name, phone, location);
        if (vehicle == null) throw new IllegalArgumentException("Captain vehicle is required");
        this.vehicle = vehicle;
        this.maxPreferredTripKm = maxPreferredTripKm;
        this.duesOwed = openingDues == null ? Money.ZERO : openingDues;
        for (int i = 0; i < pastRatingCount; i++) {
            receiveRating(pastRatingTotal / pastRatingCount);
        }
    }
    public Vehicle getVehicle() { return vehicle; }
    public CaptainStatus getStatus() { return status; }
    public int getMaxPreferredTripKm() { return maxPreferredTripKm; }
    public void setMaxPreferredTripKm(int km) {
        if (km < 1) throw new IllegalArgumentException("Preferred trip length must be positive");
        maxPreferredTripKm = km;
    }
    public Money getDuesOwed() { return duesOwed; }
    public LocalDateTime getLastFreeAt() { return lastFreeAt; }
    public int getOffersReceived() { return offersReceived; }
    public int getOffersAccepted() { return offersAccepted; }
    public double getAcceptanceRate() { return offersReceived == 0 ? 0.0 : offersAccepted * 100.0 / offersReceived; }
    public boolean isFlagged() { return getRatingCount() >= 5 && getAverageRating() < 4.0; }
    public boolean isBlockedForCash() { return duesOwed.isGreaterThan(Money.of(500)); }
    public void addDues(Money amount) { duesOwed = duesOwed.plus(amount); }
    public void settleDues() { duesOwed = Money.ZERO; }

    public void verifyKyc() {
        if (status != CaptainStatus.KYC_PENDING) throw new IllegalStateException("Captain is not in KYC_PENDING");
        status = CaptainStatus.OFFLINE;
    }
    public void goOnline(Location location, LocalDateTime time) throws CaptainNotEligibleException {
        if (status != CaptainStatus.OFFLINE) throw new CaptainNotEligibleException("Captain must be OFFLINE");
        moveTo(location); status = CaptainStatus.AVAILABLE;
        if (lastFreeAt == null || time.isAfter(lastFreeAt)) lastFreeAt = time;
    }
    public void goOffline() throws CaptainBusyException {
        if (status == CaptainStatus.ON_RIDE) throw new CaptainBusyException("Captain is on a ride");
        status = CaptainStatus.OFFLINE;
    }
    public void acceptRide(String rideId, LocalDateTime time) throws CaptainBusyException {
        if (status != CaptainStatus.AVAILABLE) throw new CaptainBusyException("Captain is not available");
        status = CaptainStatus.ON_RIDE;
        offersAccepted++;
    }
    public void reachPickup(Location location) {
        if (status != CaptainStatus.ON_RIDE) throw new IllegalStateException("Captain is not ON_RIDE");
        moveTo(location);
    }
    public void finishRide(Location location, LocalDateTime time) {
        if (status != CaptainStatus.ON_RIDE) throw new IllegalStateException("Captain is not ON_RIDE");
        moveTo(location); status = CaptainStatus.AVAILABLE; lastFreeAt = time;
    }
    public void recordOfferReceived() { offersReceived++; }
    public void excludeRide(String rideId) { excludedRideIds.add(rideId); }
    public boolean wasExcludedFrom(String rideId) { return excludedRideIds.contains(rideId); }
    public void move(Location location) { moveTo(location); }
    @Override public String getRole() { return "Captain"; }
}
