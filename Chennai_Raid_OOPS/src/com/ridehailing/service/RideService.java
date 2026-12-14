
package com.ridehailing.service;

import com.ridehailing.exception.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.notification.*;
import com.ridehailing.time.SimulatedClock;
import java.time.LocalDateTime;
import java.util.*;

public class RideService {

    private final SimulatedClock clock;
    private final Random random;
    private final MatchingService matching;
    private final FareService fareService;
    private final PaymentService paymentService;
    private final EarningsService earningsService;
    private final List<Notifier> notifiers;
    private final NotificationLog notificationLog;

    private final List<Ride> rides = new ArrayList<>();
    private final List<Captain> captains;

    public RideService(
            SimulatedClock clock,
            Random random,
            MatchingService matching,
            FareService fareService,
            PaymentService paymentService,
            EarningsService earningsService,
            NotificationLog notificationLog,
            List<Notifier> notifiers,
            List<Captain> captains) {

        this.clock = clock;
        this.random = random;
        this.matching = matching;
        this.fareService = fareService;
        this.paymentService = paymentService;
        this.earningsService = earningsService;
        this.notificationLog = notificationLog;
        this.notifiers = notifiers;
        this.captains = captains;
    }

    // Book ride using CASH by default
    public Ride bookRide(
            Customer customer,
            Location pickup,
            Location drop,
            VehicleType type,
            int passengers) throws RideHailingException {

        return bookRide(
                customer, pickup, drop, type, passengers,
                PaymentMethod.CASH
        );
    }

    // Book ride with payment method
    public Ride bookRide(
            Customer customer,
            Location pickup,
            Location drop,
            VehicleType type,
            int passengers,
            PaymentMethod method) throws RideHailingException {

        return bookRide(
                customer, pickup, drop, type, passengers,
                method, null
        );
    }

    // Book ride with payment method and coupon
    public Ride bookRide(
            Customer customer,
            Location pickup,
            Location drop,
            VehicleType type,
            int passengers,
            PaymentMethod method,
            String coupon) throws RideHailingException {

        if (customer == null || pickup == null || drop == null || type == null) {
            throw new InvalidBookingException(
                    "Customer, locations and vehicle type are required"
            );
        }

        // 1. Validate service area
        if (!ServiceArea.isInside(pickup)
                || !ServiceArea.isInside(drop)) {

            throw new OutOfServiceAreaException(
                    "Pickup and drop must be inside Chennai Metro"
            );
        }

        // 2. Validate trip distance
        double distance = pickup.distanceTo(drop);

        if (distance < 0.5 || distance > 60) {
            throw new InvalidBookingException(
                    "Trip distance must be from 0.5 to 60 km"
            );
        }

        // 3. Check payment pending rides first
        if (customer.getRideHistory().stream().anyMatch(
                r -> r.getStatus() == RideStatus.PAYMENT_PENDING)) {

            throw new PaymentPendingException(
                    "Customer has a ride with payment pending"
            );
        }

        // 4. Check active rides
        if (customer.getRideHistory().stream().anyMatch(
                r -> r.getStatus().isActive())) {

            throw new ActiveRideExistsException(
                    "Customer already has an active ride"
            );
        }

        // 5. Validate passenger capacity
        if (!type.canCarry(passengers)) {
            throw new InvalidBookingException(
                    "Passengers exceed "
                            + type.getDisplayName() + " capacity"
            );
        }

        // 6. Pickup must be within 1 km of customer
        if (customer.getLocation() == null
                || pickup.distanceTo(customer.getLocation()) > 1.0) {

            throw new InvalidBookingException(
                    "Pickup is more than 1 km from customer location"
            );
        }

        // 7. Validate coupon
        if (coupon != null) {
            if (!coupon.equals("FIRSTRIDE")
                    || customer.getUsedCoupons().contains(coupon)) {

                throw new InvalidBookingException(
                        "Unknown or already used coupon"
                );
            }
        }

        // Default payment method
        if (method == null) {
            method = PaymentMethod.CASH;
        }

        // 8. Count nearby open requests
        int openRequests = (int) rides.stream()
                .filter(r -> r.getStatus() == RideStatus.REQUESTED)
                .filter(r ->
                        r.getRequest().getPickup()
                                .distanceTo(pickup) <= 7.5)
                .count();

        // 9. Count nearby free captains of the requested type
        int freeCaptains = (int) captains.stream()
                .filter(c -> c.getStatus() == CaptainStatus.AVAILABLE)
                .filter(c -> c.getVehicle().getType() == type)
                .filter(c ->
                        c.getLocation().distanceTo(pickup) <= 7.5)
                .count();

        // 10. Calculate fare estimate
        VehicleEstimate estimateVehicle = new VehicleEstimate(type);

        FareEstimate estimate = fareService.estimate(
                estimateVehicle.vehicle,
                pickup,
                drop,
                clock.now(),
                openRequests,
                freeCaptains
        );

        // 11. Create ride request
        RideRequest request = new RideRequest(
                customer,
                pickup,
                drop,
                type,
                passengers,
                method,
                coupon,
                clock.now()
        );

        // 12. Create ride
        Ride ride = new Ride(
                request,
                estimate.getSurge(),
                estimate,
                random
        );

        rides.add(ride);
        customer.addRide(ride);

        // 13. Notify customer
        notify(
                customer,
                RideEvent.RIDE_REQUESTED,
                "Ride " + ride.getId() + " requested"
        );

        // 14. Find and assign captain
        matching.dispatch(ride);

        // 15. Notify assigned captain
        Captain captain = ride.getCaptain();

        if (captain != null) {
            notify(
                    captain,
                    RideEvent.CAPTAIN_ASSIGNED,
                    "Accepted ride " + ride.getId()
            );
        }

        return ride;
    }

    // Cancel ride
    public void cancel(
            Ride ride,
            CancellationReason reason,
            CancellationReason.Party party,
            LocalDateTime at) throws InvalidRideStatusException {

        if (ride == null || reason == null || party == null || at == null) {
            throw new IllegalArgumentException(
                    "Ride, reason, party and time are required"
            );
        }

        Money fee = Money.ZERO;

        // Customer cancels after 2 minutes of assignment
        if (reason == CancellationReason.CUSTOMER_CHANGED_PLANS
                && ride.getStatus() == RideStatus.CAPTAIN_ASSIGNED
                && ride.getAssignedAt() != null
                && at.isAfter(ride.getAssignedAt().plusMinutes(2))) {

            fee = ride.getRequest()
                    .getVehicleType()
                    .getLateCancelFee();
        }

        // Customer cancels after captain arrives
        if (reason == CancellationReason.CUSTOMER_CHANGED_PLANS
                && ride.getStatus() == RideStatus.CAPTAIN_ARRIVED) {

            fee = ride.getRequest()
                    .getVehicleType()
                    .getLateCancelFee();
        }

        // Customer no-show
        if (reason == CancellationReason.CUSTOMER_NO_SHOW) {

            fee = ride.getRequest()
                    .getVehicleType()
                    .getNoShowFee();
        }

        // Cancel ride through Ride state transition
        ride.cancel(reason, party, fee, at);

        // Store unpaid cancellation fee
        if (!fee.isZero() && ride.getCaptain() != null) {

            ride.getRequest().getCustomer().addOutstandingFee(
                    new OutstandingFee(
                            fee,
                            ride.getCaptain(),
                            reason
                    )
            );
        }

        // Notify customer
        notify(
                ride.getRequest().getCustomer(),
                RideEvent.RIDE_CANCELLED,
                "Ride cancelled: " + reason
        );

        // Release captain
        if (ride.getCaptain() != null) {

            ride.getCaptain().finishRide(
                    ride.getRequest().getPickup(),
                    at
            );
        }
    }

    // Process payment
    public PaymentStatus pay(
            Ride ride,
            Payable payable)
            throws RideHailingException, InvalidRideStatusException {

        if (ride == null || payable == null) {
            throw new IllegalArgumentException(
                    "Ride and payment details are required"
            );
        }

        // Prevent duplicate payment
        if (ride.getStatus() == RideStatus.COMPLETED) {
            throw new InvalidRideStatusException(
                    "A completed ride cannot be paid twice"
            );
        }

        // Payment is allowed only for eligible statuses
        if (ride.getStatus() != RideStatus.IN_PROGRESS
                && ride.getStatus() != RideStatus.PAYMENT_PENDING) {

            throw new InvalidRideStatusException(
                    "Ride must be in progress or payment pending"
            );
        }

        if (ride.getReceipt() == null) {
            throw new InvalidRideStatusException(
                    "Ride has no receipt"
            );
        }

        if (ride.getCaptain() == null) {
            throw new InvalidRideStatusException(
                    "Ride has no assigned captain"
            );
        }

        try {

            PaymentStatus status = paymentService.pay(
                    payable,
                    ride.getReceipt().getTotal()
            );

            if (status == PaymentStatus.SUCCESS) {

                // Complete ride
                ride.complete(
                        payable.method(),
                        clock.now()
                );

                // Mark coupon as used
                if (ride.getRequest().getCoupon() != null) {

                    ride.getRequest().getCustomer().useCoupon(
                            ride.getRequest().getCoupon()
                    );
                }

                // Record captain and platform earnings
                earningsService.recordPayment(
                        ride,
                        ride.getRequest().getCustomer(),
                        ride.getCaptain(),
                        payable.method(),
                        ride.getReceipt(),
                        clock.now().toLocalDate()
                );

                // Release captain
                ride.getCaptain().finishRide(
                        ride.getRequest().getDrop(),
                        clock.now()
                );

                // Notify payment success
                notify(
                        ride.getRequest().getCustomer(),
                        RideEvent.PAYMENT_SUCCESS,
                        "Payment successful: "
                                + payable.resultMessage()
                );

                // Notify ride completion
                notify(
                        ride.getRequest().getCustomer(),
                        RideEvent.RIDE_COMPLETED,
                        "Ride " + ride.getId() + " completed"
                );

                return status;
            }

            // Payment failed
            ride.markPaymentPending(clock.now());

            notify(
                    ride.getRequest().getCustomer(),
                    RideEvent.PAYMENT_FAILED,
                    payable.resultMessage()
            );

            return status;

        } catch (InsufficientWalletBalanceException ex) {

            // Wallet payment failed
            ride.markPaymentPending(clock.now());

            notify(
                    ride.getRequest().getCustomer(),
                    RideEvent.PAYMENT_FAILED,
                    ex.getMessage()
            );

            throw ex;
        }
    }

    // Notification handling
    public void notify(
            User recipient,
            RideEvent event,
            String message) {

        for (Notifier notifier : notifiers) {

            if (notifier.handles(event)) {
                notifier.notify(recipient, event, message);
            }
        }
    }

    // Return all rides as an unmodifiable list
    public List<Ride> getRides() {
        return Collections.unmodifiableList(rides);
    }

    // Create a vehicle for fare estimation
    private static class VehicleEstimate {

        final com.ridehailing.model.vehicle.Vehicle vehicle;

        VehicleEstimate(VehicleType type) {

            switch (type) {

                case BIKE:
                    vehicle = new com.ridehailing.model.vehicle.Bike(
                            "TN-01-AA-0001", "Bike"
                    );
                    break;

                case AUTO:
                    vehicle = new com.ridehailing.model.vehicle.Auto(
                            "TN-01-AA-0002", "Auto"
                    );
                    break;

                case CAB_ECONOMY:
                    vehicle = new com.ridehailing.model.vehicle.CabEconomy(
                            "TN-01-AA-0003", "Economy"
                    );
                    break;

                case CAB_PREMIUM:
                    vehicle = new com.ridehailing.model.vehicle.CabPremium(
                            "TN-01-AA-0004", "Premium"
                    );
                    break;

                default:
                    throw new IllegalArgumentException(
                            "Unknown vehicle type"
                    );
            }
        }
    }
}
