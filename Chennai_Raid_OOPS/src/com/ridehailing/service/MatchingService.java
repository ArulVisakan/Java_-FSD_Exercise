package com.ridehailing.service;
import com.ridehailing.exception.NoCaptainAvailableException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import com.ridehailing.time.SimulatedClock;
import java.time.LocalDateTime;
import java.util.*;

public class MatchingService {
    private final List<Captain> captains;
    private final CaptainService captainService;
    private final SimulatedClock clock;
    private final List<String> offerLog = new ArrayList<>();
    public MatchingService(List<Captain> captains, CaptainService captainService, SimulatedClock clock) {
        this.captains = captains; this.captainService = captainService; this.clock = clock;
    }

    public Captain dispatch(Ride ride) throws NoCaptainAvailableException {
        List<Captain> eligible = captains.stream()
                .filter(c -> captainService.isEligible(c, ride, clock.now()))
                .sorted(Comparator.comparingDouble((Captain c) ->
                        c.getLocation().distanceTo(ride.getRequest().getPickup()))
                        .thenComparing(Captain::getId))
                .toList();
        int rejections = 0;
        for (Captain captain : eligible) {
            captain.recordOfferReceived();
            double distance = captain.getLocation().distanceTo(ride.getRequest().getPickup());
            offerLog.add("Offer " + ride.getId() + " -> " + captain.getId()
                    + " (" + String.format("%.1f km)", distance));
            if (ride.getRequest().getPickup().distanceTo(ride.getRequest().getDrop())
                    > captain.getMaxPreferredTripKm()) {
                rejections++;
                captain.excludeRide(ride.getId());
                offerLog.add("  " + captain.getId() + " rejected: trip exceeds preferred limit");
                if (rejections >= 3) break;
            } else {
                try {
                    long etaMinutes = captain.getVehicle().travelMinutes(
                            captain.getLocation().distanceTo(ride.getRequest().getPickup()),
                            false, false);
                    ride.assignCaptain(captain, clock.now(), clock.now().plusMinutes(etaMinutes));
                    captain.acceptRide(ride.getId(), clock.now());
                    offerLog.add("  " + captain.getId() + " accepted; ETA " + etaMinutes + " min");
                    return captain;
                } catch (Exception ex) {
                    offerLog.add("  " + captain.getId() + " exception: " + ex.getMessage());
                }
            }
        }
        try {
            ride.cancel(CancellationReason.NO_CAPTAIN_AVAILABLE, CancellationReason.Party.SYSTEM,
                    Money.ZERO, clock.now());
        } catch (Exception ignored) {}
        throw new NoCaptainAvailableException("No eligible captain is available");
    }
    public List<String> getOfferLog() { return Collections.unmodifiableList(offerLog); }
}
