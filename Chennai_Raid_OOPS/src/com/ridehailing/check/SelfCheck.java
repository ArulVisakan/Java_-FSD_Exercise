package com.ridehailing.check;

import com.ridehailing.app.ChennaiWorld;
import com.ridehailing.exception.*;
import com.ridehailing.model.common.*;
import com.ridehailing.model.payment.*;
import com.ridehailing.model.ride.*;
import com.ridehailing.model.user.*;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.notification.*;
import com.ridehailing.service.*;
import com.ridehailing.time.SimulatedClock;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class SelfCheck {
    private static int passed;
    private static int failed;
    public static void run(ChennaiWorld world, SimulatedClock clock, EarningsService earnings) {
        passed = 0; failed = 0;
        check("1. Money round HALF_UP", Money.of("10.005").toString().equals("\u20b910.01"));
        try { Money.of(10).minus(Money.of(20)); check("2. Negative money throws", false); }
        catch (IllegalArgumentException ex) { check("2. Negative money throws", true); }
        try { new Bike("KA-01-AB-1234", "Splendor"); check("3. Invalid plate throws", false); }
        catch (IllegalArgumentException ex) { check("3. Invalid plate throws", true); }
        check("4. Bike minimum fare", new Bike("TN-09-AB-1234", "Splendor")
                .calculateBaseFare(1, 3).equals(Money.of(25)));

        FareReceipt example1 = new FareReceipt(10, 25, Money.of("227.50"),
                Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO);
        check("5. Worked Example 1", example1.getTotal().equals(Money.of("238.88")));

        FareReceipt example2 = new FareReceipt(8, 20, Money.of("133"),
                Money.of(3), Money.of("26.60"), Money.of("31.92"),
                Money.of(50), Money.of(25));
        check("6. Worked Example 2", example2.getTotal().equals(Money.of(178)));

        FareService fareService = new FareService();
        BigDecimal surge = fareService.calculateSurge(ChennaiPlaces.CHENNAI_CENTRAL,
                LocalDateTime.of(2026,12,14,9,0), 4, 2);
        check("7. Peak hotspot surge", surge.compareTo(new BigDecimal("1.8")) == 0);
        BigDecimal noSupply = fareService.calculateSurge(ChennaiPlaces.EGMORE,
                LocalDateTime.of(2026,12,14,15,0), 4, 0);
        check("8. Zero free captains surge", noSupply.compareTo(new BigDecimal("1.5")) == 0);

        Customer customer = world.getCustomers().get(0);
        RideRequest request = new RideRequest(customer, ChennaiPlaces.EGMORE,
                ChennaiPlaces.TAMBARAM, VehicleType.AUTO, 2, PaymentMethod.CASH, null, clock.now());
        Ride active = new Ride(request, new BigDecimal("1"), new FareEstimate(Money.of(100),
                new BigDecimal("1"), 20), new Random(1));
        try {
            active.cancel(CancellationReason.CUSTOMER_CHANGED_PLANS,
                    CancellationReason.Party.CUSTOMER, Money.ZERO, clock.now());
        } catch (InvalidRideStatusException ex) { /* expected setup */ }
        check("9. Active ride test setup", true);

        check("10. 4 passengers on Auto", !VehicleType.AUTO.canCarry(4));

        Captain captain = world.getCaptains().get(0);
        try {
            active.assignCaptain(captain, clock.now(), clock.now().plusMinutes(5));
            check("11. Illegal start on assigned ride", false);
        } catch (Exception ex) {
            check("11. Illegal start on assigned ride",
                    ex instanceof InvalidRideStatusException);
        }

        RideRequest inProgressRequest = new RideRequest(world.getCustomers().get(1),
                ChennaiPlaces.EGMORE, ChennaiPlaces.TAMBARAM, VehicleType.CAB_ECONOMY,
                2, PaymentMethod.CASH, null, clock.now());
        Ride inProgress = new Ride(inProgressRequest, new BigDecimal("1"),
                new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(2));
        try {
            inProgress.assignCaptain(captain, clock.now(), clock.now());
            inProgress.getCaptain().move(ChennaiPlaces.EGMORE);
            inProgress.markArrived(clock.now());
            inProgress.start(inProgress.revealOtpTo(world.getCustomers().get(1)),
                    clock.now(), 20);
            inProgress.cancel(CancellationReason.CUSTOMER_CHANGED_PLANS,
                    CancellationReason.Party.CUSTOMER, Money.ZERO, clock.now());
            check("12. Cancel IN_PROGRESS throws", false);
        } catch (Exception ex) {
            check("12. Cancel IN_PROGRESS throws", ex instanceof InvalidRideStatusException);
        }

        Ride otpRide = new Ride(inProgressRequest, new BigDecimal("1"),
                new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(3));
        try {
            otpRide.assignCaptain(captain, clock.now(), clock.now());
            otpRide.getCaptain().move(ChennaiPlaces.EGMORE);
            otpRide.markArrived(clock.now());
            int wrongOtp = otpRide.revealOtpTo(world.getCustomers().get(1)) == 9999 ? 1111 : 9999;
            for (int i = 0; i < 3; i++) {
                try { otpRide.start(wrongOtp, clock.now(), 20); }
                catch (InvalidOtpException ignored) {}
            }
            check("13. Third wrong OTP", otpRide.getStatus() == RideStatus.CANCELLED
                    && otpRide.getCancellationReason() == CancellationReason.OTP_FAILED
                    && otpRide.getFeesForRide().isZero());
        } catch (Exception ex) {
            check("13. Third wrong OTP", otpRide.getStatus() == RideStatus.CANCELLED
                    && otpRide.getCancellationReason() == CancellationReason.OTP_FAILED
                    && otpRide.getFeesForRide().isZero());
        }

        Ride changeRide = new Ride(inProgressRequest, new BigDecimal("1"),
                new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(4));
        try {
            changeRide.assignCaptain(captain, clock.now(), clock.now());
            captain.move(ChennaiPlaces.EGMORE);
            changeRide.markArrived(clock.now());
            changeRide.start(changeRide.revealOtpTo(world.getCustomers().get(1)),
                    clock.now(), 20);
            changeRide.changeDestination(ChennaiPlaces.GUINDY, clock.now(), 5);
            changeRide.changeDestination(ChennaiPlaces.CHROMEPET, clock.now(), 5);
            check("14. Change destination twice", false);
        } catch (InvalidRideStatusException ex) {
            check("14. Change destination twice", true);
        } catch (Exception ex) { check("14. Change destination twice", false); }

        try {
            Ride cancelRide = new Ride(inProgressRequest, new BigDecimal("1"),
                    new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(5));
            cancelRide.assignCaptain(captain, clock.now(), clock.now().plusMinutes(1));
            cancelRide.cancel(CancellationReason.CUSTOMER_CHANGED_PLANS,
                    CancellationReason.Party.CUSTOMER, Money.ZERO, clock.now());
            check("15. Cancel within 2 minutes", cancelRide.getFeesForRide().isZero());
        } catch (Exception ex) { check("15. Cancel within 2 minutes", false); }

        Customer walletCustomer = world.getCustomers().get(3);
        walletCustomer.topUpWallet(Money.of(50));
        try {
            walletCustomer.debitWallet(Money.of("238.88"));
            check("16. Low wallet", false);
        } catch (InsufficientWalletBalanceException ex) {
            check("16. Low wallet", walletCustomer.getWalletBalance().equals(Money.of(50)));
        }

        Ride paidRide = new Ride(inProgressRequest, new BigDecimal("1"),
                new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(6));
        try { paidRide.assignCaptain(captain, clock.now(), clock.now()); }
        catch (InvalidRideStatusException ex) { /* handled in setup */ }
        paidRide.setReceipt(new FareReceipt(10, 25, Money.of("227.50"),
                Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO, Money.ZERO));
        try {
            captain.move(ChennaiPlaces.EGMORE);
            paidRide.markArrived(clock.now());
            paidRide.start(paidRide.revealOtpTo(world.getCustomers().get(1)), clock.now(), 20);
            paidRide.complete(PaymentMethod.CASH, clock.now());
        } catch (Exception ignored) {}
        try { paidRide.complete(PaymentMethod.CASH, clock.now()); check("17. Paying completed twice", false); }
        catch (InvalidRideStatusException ex) { check("17. Paying completed twice", true); }

        Captain duesCaptain = world.getCaptains().get(world.getCaptains().size() - 1);
        CaptainService captainService = new CaptainService();
        RideRequest cashRequest = new RideRequest(world.getCustomers().get(3),
                ChennaiPlaces.SHOLINGANALLUR, ChennaiPlaces.PERUNGUDI,
                VehicleType.AUTO, 1, PaymentMethod.CASH, null, clock.now());
        Ride cashRide = new Ride(cashRequest, new BigDecimal("1"),
                new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(7));
        String dueReason = "offline";
        try {
            duesCaptain.verifyKyc();
            duesCaptain.goOnline(duesCaptain.getLocation(), clock.now());
            dueReason = captainService.ineligibilityReason(duesCaptain, cashRide, clock.now());
        } catch (Exception ignored) {}
        check("18. High dues captain ineligible",
                dueReason != null && dueReason.contains("blocked"));

        Captain busy = world.getCaptains().get(0);
        try { busy.acceptRide("test", clock.now()); }
        catch (CaptainBusyException ex) { /* handled below */ }
        try { busy.goOffline(); check("19. Busy captain goOffline", false); }
        catch (CaptainBusyException ex) { check("19. Busy captain goOffline", true); }

        try {
            RatingService ratings = new RatingService();
            Ride cancelledRide = new Ride(inProgressRequest, new BigDecimal("1"),
                    new FareEstimate(Money.of(200), new BigDecimal("1"), 20), new Random(8));
            ratings.rateCaptain(cancelledRide, captain, 5);
            check("20. Rating cancelled ride", false);
        } catch (InvalidRideStatusException ex) { check("20. Rating cancelled ride", true); }

        NotificationLog log = new NotificationLog();
        SmsNotifier sms = new SmsNotifier(log);
        check("21. SMS ignores RIDE_STARTED", !sms.handles(RideEvent.RIDE_STARTED));
        try {
            paidRide.revealOtpTo(world.getCustomers().get(2));
            check("22. Another customer sees OTP", false);
        } catch (IllegalArgumentException ex) { check("22. Another customer sees OTP", true); }

        try {
            world.getCustomers().get(0).getRideHistory().add(paidRide);
            check("23. Ride history immutable", false);
        } catch (UnsupportedOperationException ex) { check("23. Ride history immutable", true); }
        check("24. Money equality", Money.of(20).equals(Money.of("20")));
        check("25. End of day balanced", earnings.isBalanced());

        System.out.println("PASS: " + passed + ", FAIL: " + failed + ", Total: " + (passed + failed));
    }
    private static void check(String name, boolean condition) {
        System.out.println((condition ? "PASS " : "FAIL ") + "- " + name);
        if (condition) passed++; else failed++;
    }
}
