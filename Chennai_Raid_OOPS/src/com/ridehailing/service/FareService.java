package com.ridehailing.service;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.vehicle.Vehicle;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class FareService {
    public static final Money GST = Money.of(5);

    public BigDecimal calculateSurge(Location pickup, LocalDateTime time,
                                     int openRequests, int freeCaptains) {
        double surge = 1.0;
        if (ServiceArea.isPeakHour(time)) {
            surge += 0.1;
            if (ServiceArea.isHotspot(pickup)) surge += 0.3;
        }
        int demand = openRequests + 1;
        if (freeCaptains == 0) surge += 0.5;
        else if (demand > freeCaptains)
            surge += 0.25 * (demand - freeCaptains) / (double) freeCaptains;
        BigDecimal result = BigDecimal.valueOf(surge).setScale(1, RoundingMode.HALF_UP);
        return result.min(BigDecimal.valueOf(2.0));
    }

    public FareEstimate estimate(Vehicle vehicle, Location pickup, Location drop,
                                 LocalDateTime time, int openRequests, int freeCaptains) {
        BigDecimal surge = calculateSurge(pickup, time, openRequests, freeCaptains);
        double distance = pickup.distanceTo(drop);
        boolean peak = ServiceArea.isPeakHour(time);
        boolean congested = ServiceArea.isCongested(pickup);
        long minutes = vehicle.travelMinutes(distance, peak, congested);
        Money fareBeforeSurge = vehicle.calculateBaseFare(distance, minutes);
        Money amount = fareBeforeSurge.times(surge.doubleValue());
        return new FareEstimate(amount, surge, minutes);
    }

    public FareReceipt buildReceipt(Ride ride, double actualDistanceKm, long tripMinutes,
                                    long waitingMinutes, Money previousFees,
                                    boolean couponRequested) {
        Vehicle vehicle = ride.getCaptain().getVehicle();
        LocalDateTime tripStart = ride.getStartedAt();
        Money fareBeforeSurge = vehicle.calculateBaseFare(actualDistanceKm, tripMinutes);
        long paidWaitingMinutes = Math.max(0, waitingMinutes - 3);
        Money waiting = paidWaitingMinutes == 0 ? Money.ZERO : Money.of(paidWaitingMinutes);
        BigDecimal surge = ride.getSurgeMultiplier();
        Money surgeCharge = fareBeforeSurge.times(surge.doubleValue()).minus(fareBeforeSurge);
        Money tripFare = fareBeforeSurge.plus(waiting).plus(surgeCharge);

        if (tripStart != null) {
            int hour = tripStart.getHour();
            if (hour >= 23 || hour < 5) {
                Money night = tripFare.percent(20);
                tripFare = tripFare.plus(night);
            }
        }

        Money nightCharge = Money.ZERO;
        if (tripStart != null) {
            int hour = tripStart.getHour();
            if (hour >= 23 || hour < 5)
                nightCharge = fareBeforeSurge.plus(surgeCharge).percent(20);
        }

        Money coupon = Money.ZERO;
        String couponCode = ride.getRequest().getCoupon();
        if (couponRequested && "FIRSTRIDE".equals(couponCode)
                && tripFare.isGreaterThan(Money.of(99))) {
            Money candidate = tripFare.minus(Money.of(50));
            if (candidate.isLessThan(vehicle.minimumFare()))
                coupon = tripFare.minus(vehicle.minimumFare());
            else
                coupon = Money.of(50);
        }
        Money fees = previousFees == null ? Money.ZERO : previousFees;
        return new FareReceipt(actualDistanceKm, tripMinutes, fareBeforeSurge, waiting,
                surgeCharge, nightCharge, coupon, fees);
    }

    public static Money gst(Money subtotal) { return subtotal.percent(5); }
}
