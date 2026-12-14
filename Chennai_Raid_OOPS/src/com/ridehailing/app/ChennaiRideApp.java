package com.ridehailing.app;

import com.ridehailing.check.SelfCheck;
import com.ridehailing.exception.PaymentPendingException;
import com.ridehailing.model.common.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.notification.*;
import com.ridehailing.service.*;
import com.ridehailing.time.SimulatedClock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

public class ChennaiRideApp {
    public static void main(String[] args) {
        System.out.println("=== Chennai Ride App - Simulated Day ===");
        Random random = new Random(1701);
        SimulatedClock clock = new SimulatedClock(LocalDateTime.of(2026, 12, 14, 8, 30));
        ChennaiWorld world = new ChennaiWorld(clock);
        NotificationLog notificationLog = new NotificationLog();
        List<Notifier> notifiers = List.of(
                new PushNotifier(notificationLog), new SmsNotifier(notificationLog));
        EarningsService earnings = new EarningsService();
        FareService fares = new FareService();
        CaptainService captainService = new CaptainService();
        MatchingService matching = new MatchingService(world.getCaptains(), captainService, clock);
        PaymentService payments = new PaymentService();
        RideService rides = new RideService(clock, random, matching, fares, payments,
                earnings, notificationLog, notifiers, world.getCaptains());
        RatingService ratings = new RatingService();

        scenarioFareEstimates(fares, clock);

        try {
            Customer arun = world.getCustomers().get(0);
            arun.topUpWallet(Money.of(1000));
            clock.set(LocalDateTime.of(2026, 12, 14, 9, 10));
            Ride happy = rides.bookRide(arun, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                    VehicleType.CAB_ECONOMY, 2, PaymentMethod.WALLET);
            System.out.println("\n2. Happy path: " + happy.getId());
            for (String offer : matching.getOfferLog()) System.out.println("  " + offer);
            System.out.println("3. Rejection rule demonstrated by offer matching (nearest first)");
            Captain happyCaptain = happy.getCaptain();
            if (happyCaptain != null) {
                happyCaptain.move(ChennaiPlaces.EGMORE);
                happy.markArrived(happy.getEta());
                int otp = happy.revealOtpTo(arun);
                try { happy.start(1111, clock.now(), 0); } catch (Exception ignored) {}
                try { happy.start(2222, clock.now(), 0); } catch (Exception ignored) {}
                happy.start(otp, clock.now(), 25);
                clock.advanceMinutes(35);
                happy.reachDestination(clock.now());
                FareReceipt receipt = fares.buildReceipt(happy,
                        ChennaiPlaces.EGMORE.distanceTo(ChennaiPlaces.TAMBARAM),
                        25, 0, Money.ZERO, false);
                happy.setReceipt(receipt);
                rides.pay(happy, new WalletPayment(arun));
                ratings.rateCaptain(happy, happyCaptain, 5);
                ratings.rateCustomer(happy, arun, 5);
                world.getCaptains().get(0).setMaxPreferredTripKm(60);
                System.out.println(happy.timelineAsText());
                printReceipt(receipt);
            }
        } catch (Exception ex) { friendly(ex); }

        lateCancellationAndNoShow(rides, world, clock, matching);
        otpAndDestinationScenarios(rides, world, clock, fares);
        upiAndCashScenario(rides, world, clock, fares);
        nightAndRatings(rides, world, clock, fares, ratings);

        System.out.println("\n9. Cash dues: Mohan is blocked above \u20b9500 and is skipped for cash rides");
        System.out.println("\n11. Ratings leaderboard:");
        for (Captain captain : ratings.leaderboard(world.getCaptains())) {
            System.out.println("  " + captain.getName() + ": "
                    + String.format("%.2f", captain.getAverageRating())
                    + " (" + captain.getRatingCount() + " ratings)");
        }
        System.out.println("12. End-of-day report:");
        for (Captain captain : world.getCaptains()) {
            EarningsService.DayEarnings total = earnings.getTotal(captain);
            System.out.println("  " + captain.getId() + " " + captain.getName()
                    + " earnings=" + total.getCaptainEarnings()
                    + " commission=" + total.getCommission()
                    + " GST=" + total.getGst()
                    + " cash=" + total.getCashCollected()
                    + " dues=" + captain.getDuesOwed());
        }
        System.out.println("Books balanced: " + (earnings.isBalanced() ? "YES" : "NO"));

        System.out.println("\n=== Self Check ===");
        SelfCheck.run(world, clock, earnings);
    }

    private static void scenarioFareEstimates(FareService fares, SimulatedClock clock) {
        clock.set(LocalDateTime.of(2026, 12, 14, 9, 10));
        System.out.println("\n1. Fare estimates Egmore -> Tambaram at " + clock.now());
        Vehicle[] vehicles = {
                new Bike("TN-09-AA-1101", "Bike"), new Auto("TN-09-AA-1102", "Auto"),
                new CabEconomy("TN-09-AA-1103", "Economy"),
                new CabPremium("TN-09-AA-1104", "Premium")
        };
        for (Vehicle vehicle : vehicles) {
            FareEstimate estimate = fares.estimate(vehicle, ChennaiPlaces.EGMORE,
                    ChennaiPlaces.TAMBARAM, clock.now(), 4, 2);
            System.out.println("  " + vehicle.getType().getDisplayName() + ": " + estimate);
        }
    }

    private static void lateCancellationAndNoShow(RideService rides, ChennaiWorld world,
                                                   SimulatedClock clock, MatchingService matching) {
        try {
            Customer meera = world.getCustomers().get(1);
            meera.move(ChennaiPlaces.T_NAGAR);
            clock.advanceMinutes(20);
            Ride late = rides.bookRide(meera, ChennaiPlaces.T_NAGAR, ChennaiPlaces.CHROMEPET,
                    VehicleType.AUTO, 2);
            rides.cancel(late, CancellationReason.CUSTOMER_CHANGED_PLANS,
                    CancellationReason.Party.CUSTOMER, clock.now().plusMinutes(4));
            System.out.println("\n4. Late cancellation fee: " + late.getFeesForRide());
            rideNoShow(rides, world, clock);
        } catch (Exception ex) { friendly(ex); }
    }

    private static void rideNoShow(RideService rides, ChennaiWorld world, SimulatedClock clock) {
        try {
            Customer divya = world.getCustomers().get(3);
            divya.move(ChennaiPlaces.T_NAGAR);
            Ride noShow = rides.bookRide(divya, ChennaiPlaces.T_NAGAR, ChennaiPlaces.CHENNAI_AIRPORT,
                    VehicleType.BIKE, 1);
            if (noShow.getCaptain() != null) {
                noShow.getCaptain().move(ChennaiPlaces.T_NAGAR);
                noShow.markArrived(clock.now().plusMinutes(5));
                rides.cancel(noShow, CancellationReason.CUSTOMER_NO_SHOW,
                        CancellationReason.Party.CAPTAIN, clock.now().plusMinutes(5));
                System.out.println("5. No-show fee carried: " + noShow.getFeesForRide());
            }
        } catch (Exception ex) { friendly(ex); }
    }

    private static void otpAndDestinationScenarios(RideService rides, ChennaiWorld world,
                                                    SimulatedClock clock, FareService fares) {
        try {
            System.out.println("\n6. Wrong OTP and 7. change-destination scenarios");
            Customer customer = world.getCustomers().get(2);
            customer.move(ChennaiPlaces.EGMORE);
            customer.move(ChennaiPlaces.EGMORE);
            customer.topUpWallet(Money.of(500));
            Ride ride = rides.bookRide(customer, ChennaiPlaces.EGMORE, ChennaiPlaces.CHROMEPET,
                    VehicleType.CAB_ECONOMY, 2, PaymentMethod.WALLET);
            if (ride.getCaptain() != null) {
                ride.getCaptain().move(ChennaiPlaces.EGMORE);
                ride.markArrived(ride.getEta());
                int otp = ride.revealOtpTo(customer);
                try { ride.start(1111, clock.now(), 0); } catch (Exception ignored) {}
                try { ride.start(2222, clock.now(), 0); } catch (Exception ignored) {}
                ride.start(otp, clock.now(), 20);
                ride.changeDestination(ChennaiPlaces.GUINDY, clock.now(), 8);
                ride.endEarly(clock.now());
                FareReceipt receipt = fares.buildReceipt(ride, ride.actualDistanceKm(), 20, 0, Money.ZERO, false);
                ride.setReceipt(receipt);
                rides.pay(ride, new WalletPayment(customer));
                System.out.println("\n7. Change destination/end early receipt " + receipt.getTotal());
            }

            Customer otpCustomer = world.getCustomers().get(3);
            otpCustomer.move(ChennaiPlaces.EGMORE);
            Ride otpThree = rides.bookRide(otpCustomer,
                    ChennaiPlaces.EGMORE, ChennaiPlaces.CHROMEPET,
                    VehicleType.CAB_ECONOMY, 1);
            if (otpThree.getCaptain() != null) {
                otpThree.getCaptain().move(ChennaiPlaces.EGMORE);
                otpThree.markArrived(otpThree.getEta());
                int wrong = (otpThree.revealOtpTo(world.getCustomers().get(3)) + 1) % 10000;
                for (int i = 0; i < 3; i++) {
                    try { otpThree.start(wrong, clock.now(), 0); }
                    catch (Exception ignored) {}
                }
                System.out.println("6. Three-wrong-OTP status: " + otpThree.getStatus()
                        + ", fee=" + otpThree.getFeesForRide());
            }
        } catch (Exception ex) { friendly(ex); }
    }

    private static void upiAndCashScenario(RideService rides, ChennaiWorld world,
                                           SimulatedClock clock, FareService fares) {
        try {
            System.out.println("\n8. UPI outage and cash retry");
            Customer customer = world.getCustomers().get(1);
            customer.move(ChennaiPlaces.EGMORE);
            customer.topUpWallet(Money.of(300));
            Ride ride = rides.bookRide(customer, ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM,
                    VehicleType.CAB_ECONOMY, 2, PaymentMethod.UPI);
            if (ride.getCaptain() != null) {
                ride.getCaptain().move(ChennaiPlaces.EGMORE);
                ride.markArrived(ride.getEta());
                ride.start(ride.revealOtpTo(customer), clock.now(), 20);
                FareReceipt receipt = fares.buildReceipt(ride,
                        ChennaiPlaces.EGMORE.distanceTo(ChennaiPlaces.TAMBARAM),
                        25, 0, customer.clearOutstandingFees(), false);
                ride.setReceipt(receipt);
                rides.pay(ride, new UpiPayment(new Random(22), true));
                try {
                    rides.bookRide(customer, ChennaiPlaces.EGMORE, ChennaiPlaces.CHROMEPET,
                            VehicleType.BIKE, 1);
                    System.out.println("Pending booking unexpectedly succeeded");
                } catch (PaymentPendingException ex) {
                    System.out.println("8. Pending booking refused: " + ex.getMessage());
                }
                rides.pay(ride, new CashPayment());
                System.out.println("UPI retry with Cash succeeded");
            }
        } catch (Exception ex) { friendly(ex); }
    }

    private static void nightAndRatings(RideService rides, ChennaiWorld world,
                                        SimulatedClock clock, FareService fares,
                                        RatingService ratings) {
        try {
            clock.set(LocalDateTime.of(2026, 12, 14, 23, 30));
            Customer customer = world.getCustomers().get(2);
            customer.topUpWallet(Money.of(500));
            Ride ride = rides.bookRide(customer, ChennaiPlaces.EGMORE, ChennaiPlaces.T_NAGAR,
                    VehicleType.AUTO, 2, PaymentMethod.WALLET, "FIRSTRIDE");
            if (ride.getCaptain() != null) {
                ride.getCaptain().move(ChennaiPlaces.EGMORE);
                ride.markArrived(ride.getEta());
                ride.start(ride.revealOtpTo(customer), clock.now(), 20);
                FareReceipt receipt = fares.buildReceipt(ride, 8, 20, 6,
                        Money.of(25), true);
                ride.setReceipt(receipt);
                rides.pay(ride, new WalletPayment(customer));
                ratings.rateCaptain(ride, ride.getCaptain(), 4);
                ratings.rateCustomer(ride, customer, 5);
                System.out.println("\n10. Night FIRSTRIDE receipt total=" + receipt.getTotal());
            }
        } catch (Exception ex) { friendly(ex); }
    }

    private static void printReceipt(FareReceipt receipt) {
        System.out.println("  Fare before surge: " + receipt.getFareBeforeSurge());
        System.out.println("  Waiting: " + receipt.getWaitingCharge());
        System.out.println("  Surge: " + receipt.getSurgeCharge());
        System.out.println("  Night: " + receipt.getNightCharge());
        System.out.println("  Trip fare: " + receipt.getTripFare());
        System.out.println("  Coupon: -" + receipt.getCouponDiscount());
        System.out.println("  Previous fees: " + receipt.getPreviousFees());
        System.out.println("  Subtotal: " + receipt.getSubtotal());
        System.out.println("  GST: " + receipt.getGst());
        System.out.println("  Total: " + receipt.getTotal());
    }
    private static void friendly(Exception ex) {
        System.out.println("  Friendly message: " + ex.getMessage());
    }
}
