package com.ridehailing.model.ride;
import com.ridehailing.exception.*;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import java.time.LocalDateTime;
import java.util.*;

public class Ride {
    private static int counter = 5001;
    private final String id;
    private final RideRequest request;
    private final int otp;
    private final java.math.BigDecimal surgeMultiplier;
    private final FareEstimate fareEstimate;
    private RideStatus status = RideStatus.REQUESTED;
    private Captain captain;
    private final List<TimelineEntry> timeline = new ArrayList<>();
    private LocalDateTime assignedAt;
    private LocalDateTime eta;
    private LocalDateTime startedAt;
    private LocalDateTime destinationChangedAt;
    private Location currentPosition;
    private Location originalDrop;
    private Location changedDrop;
    private boolean destinationChanged;
    private boolean endEarly;
    private double legOneKm;
    private double legTwoKm;
    private double legThreeKm;
    private FareReceipt receipt;
    private int wrongOtpAttempts;
    private CancellationReason cancellationReason;
    private Money feesForRide = com.ridehailing.model.common.Money.ZERO;

    public Ride(RideRequest request, java.math.BigDecimal surgeMultiplier, FareEstimate fareEstimate, Random random) {
        if (request == null) throw new IllegalArgumentException("Ride request cannot be null");
        if (surgeMultiplier == null) throw new IllegalArgumentException("Surge cannot be null");
        this.id = "RIDE-" + counter++;
        this.request = request;
        this.otp = 1000 + random.nextInt(9000);
        this.surgeMultiplier = surgeMultiplier;
        this.fareEstimate = fareEstimate;
        this.originalDrop = request.getDrop();
        this.currentPosition = request.getPickup();
        addTimeline(request.getRequestedTime(), RideStatus.REQUESTED, "Ride requested");
    }

    public String getId() { return id; }
    public RideRequest getRequest() { return request; }
    public int getOtp() { return otp; }
    public java.math.BigDecimal getSurgeMultiplier() { return surgeMultiplier; }
    public FareEstimate getFareEstimate() { return fareEstimate; }
    public RideStatus getStatus() { return status; }
    public Captain getCaptain() { return captain; }
    public LocalDateTime getAssignedAt() { return assignedAt; }
    public LocalDateTime getEta() { return eta; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public Location getCurrentPosition() { return currentPosition; }
    public FareReceipt getReceipt() { return receipt; }
    public CancellationReason getCancellationReason() { return cancellationReason; }
    public int getWrongOtpAttempts() { return wrongOtpAttempts; }
    public com.ridehailing.model.common.Money getFeesForRide() { return feesForRide; }
    public void setFeesForRide(com.ridehailing.model.common.Money fee) { feesForRide = fee; }

    public void assignCaptain(Captain captain, LocalDateTime at, LocalDateTime eta) throws InvalidRideStatusException {
        if (status != RideStatus.REQUESTED) throw new InvalidRideStatusException("Ride is not REQUESTED");
        if (captain.getVehicle().getType() != request.getVehicleType())
            throw new InvalidRideStatusException("Captain vehicle type does not match");
        this.captain = captain; this.assignedAt = at; this.eta = eta;
        status = RideStatus.CAPTAIN_ASSIGNED;
        addTimeline(at, status, "Assigned captain " + captain.getName());
    }
    public void markArrived(LocalDateTime at) throws InvalidRideStatusException {
        if (status != RideStatus.CAPTAIN_ASSIGNED) throw new InvalidRideStatusException("Ride is not CAPTAIN_ASSIGNED");
        if (at.isBefore(eta)) throw new InvalidRideStatusException("Captain cannot arrive before ETA");
        if (!captain.getLocation().isWithinMeters(request.getPickup(), 100))
            throw new InvalidRideStatusException("Captain is more than 100 m from pickup");
        status = RideStatus.CAPTAIN_ARRIVED;
        addTimeline(at, status, "Captain arrived");
    }
    public int revealOtpTo(Customer customer) {
        if (customer == null || !customer.equals(request.getCustomer()))
            throw new IllegalArgumentException("Only the ride customer may reveal the OTP");
        return otp;
    }
    public void start(int enteredOtp, LocalDateTime at, long minutes) throws InvalidRideStatusException, InvalidOtpException {
        if (status != RideStatus.CAPTAIN_ARRIVED) throw new InvalidRideStatusException("Ride is not CAPTAIN_ARRIVED");
        if (enteredOtp != otp) {
            wrongOtpAttempts++;
            if (wrongOtpAttempts >= 3) {
                cancellationReason = CancellationReason.OTP_FAILED;
                status = RideStatus.CANCELLED;
                addTimeline(at, status, "Cancelled after 3 wrong OTP attempts");
                throw new InvalidOtpException(0);
            }
            throw new InvalidOtpException(3 - wrongOtpAttempts);
        }
        startedAt = at; status = RideStatus.IN_PROGRESS; currentPosition = request.getPickup();
        legOneKm = 0;
        addTimeline(at, status, "Trip started with OTP");
    }
    public void changeDestination(Location newDrop, LocalDateTime at, double traveledKm) throws InvalidRideStatusException {
        if (status != RideStatus.IN_PROGRESS) throw new InvalidRideStatusException("Ride is not IN_PROGRESS");
        if (destinationChanged) throw new InvalidRideStatusException("Destination has already changed once");
        destinationChanged = true; destinationChangedAt = at; changedDrop = newDrop;
        double originalDistance = request.getPickup().distanceTo(newDrop);
        double fraction = Math.min(1.0, traveledKm / Math.max(0.001, originalDistance));
        currentPosition = request.getPickup().pointTowards(newDrop, fraction, "Mid trip");
        legOneKm = traveledKm;
        legTwoKm = currentPosition.distanceTo(newDrop);
        addTimeline(at, status, "Destination changed to " + newDrop.getName());
    }
    public void endEarly(LocalDateTime at) throws InvalidRideStatusException {
        if (status != RideStatus.IN_PROGRESS) throw new InvalidRideStatusException("Ride is not IN_PROGRESS");
        endEarly = true;
        changedDrop = currentPosition;
        addTimeline(at, status, "Trip ended early at " + currentPosition.getName());
    }
    public void reachDestination(LocalDateTime at) throws InvalidRideStatusException {
        if (status != RideStatus.IN_PROGRESS) throw new InvalidRideStatusException("Ride is not IN_PROGRESS");
        addTimeline(at, status, "Reached destination");
    }
    public void complete(PaymentMethod method, LocalDateTime at) throws InvalidRideStatusException {
        if (status != RideStatus.IN_PROGRESS && status != RideStatus.PAYMENT_PENDING)
            throw new InvalidRideStatusException("Ride cannot be completed");
        if (receipt == null) throw new InvalidRideStatusException("Ride needs a receipt before completion");
        status = RideStatus.COMPLETED;
        addTimeline(at, status, "Ride completed and paid by " + method);
    }
    public void markPaymentPending(LocalDateTime at) throws InvalidRideStatusException {
        if (status != RideStatus.IN_PROGRESS && status != RideStatus.PAYMENT_PENDING)
            throw new InvalidRideStatusException("Ride is not payable");
        status = RideStatus.PAYMENT_PENDING;
        addTimeline(at, status, "Payment pending");
    }
    public void cancel(CancellationReason reason, CancellationReason.Party party,
                       com.ridehailing.model.common.Money fee, LocalDateTime at)
            throws InvalidRideStatusException {
        if (!status.canBeCancelled()) throw new InvalidRideStatusException("IN_PROGRESS rides cannot be cancelled");
        if (!reason.getParty().equals(party)) throw new IllegalArgumentException("Party is not allowed for cancellation reason");
        cancellationReason = reason; feesForRide = fee == null ? com.ridehailing.model.common.Money.ZERO : fee;
        status = RideStatus.CANCELLED;
        addTimeline(at, status, "Cancelled: " + reason);
    }
    public void setReceipt(FareReceipt receipt) {
        if (receipt == null) throw new IllegalArgumentException("Receipt cannot be null");
        this.receipt = receipt;
    }

    public double actualDistanceKm() {
        if (endEarly) return request.getPickup().distanceTo(changedDrop);
        Location effectiveDrop = destinationChanged ? changedDrop : originalDrop;
        if (destinationChanged) {
            return legOneKm + legTwoKm + legThreeKm;
        }
        return request.getPickup().distanceTo(effectiveDrop);
    }
    public List<TimelineEntry> getTimeline() { return Collections.unmodifiableList(timeline); }
    public String timelineAsText() {
        StringBuilder sb = new StringBuilder();
        for (TimelineEntry entry : timeline) sb.append(entry).append("\n");
        return sb.toString().trim();
    }
    private void addTimeline(LocalDateTime time, RideStatus status, String note) {
        timeline.add(new TimelineEntry(time, status, note));
    }
    @Override public final boolean equals(Object o) { return o instanceof Ride r && id.equals(r.id); }
    @Override public final int hashCode() { return Objects.hash(id); }
    @Override public String toString() { return id + " " + status.getLabel(); }
}
