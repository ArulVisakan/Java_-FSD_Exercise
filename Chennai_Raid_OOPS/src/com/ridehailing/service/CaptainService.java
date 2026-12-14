package com.ridehailing.service;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import java.time.LocalDateTime;

public class CaptainService {
    public String ineligibilityReason(Captain captain, Ride ride, LocalDateTime now) {
        if (captain.getStatus() == null || !captain.getStatus().canReceiveOffers())
            return "offline";
        if (!captain.getVehicle().getType().equals(ride.getRequest().getVehicleType()))
            return "wrong vehicle";
        double distance = captain.getLocation().distanceTo(ride.getRequest().getPickup());
        if (distance > 7.5)
            return String.format("too far (%.1f km at %s)", distance, captain.getLocation().getName());
        if (captain.getLastFreeAt() != null && now.isBefore(captain.getLastFreeAt()))
            return "not free until " + captain.getLastFreeAt();
        if (ride.getRequest().getPaymentMethod().name().equals("CASH") && captain.isBlockedForCash())
            return "blocked for cash rides (owes " + captain.getDuesOwed() + ")";
        if (captain.wasExcludedFrom(ride.getId()))
            return "previously rejected or cancelled";
        return null;
    }

    public boolean isEligible(Captain captain, Ride ride, LocalDateTime now) {
        return ineligibilityReason(captain, ride, now) == null;
    }
}
