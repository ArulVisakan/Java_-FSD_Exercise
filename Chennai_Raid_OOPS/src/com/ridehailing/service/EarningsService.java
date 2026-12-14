package com.ridehailing.service;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.OutstandingFee;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.payment.PaymentMethod;
import java.time.LocalDate;
import java.util.*;

public class EarningsService {
    public static class DayEarnings {
        private Money captainEarnings = Money.ZERO;
        private Money commission = Money.ZERO;
        private Money gst = Money.ZERO;
        private Money cashCollected = Money.ZERO;
        private Money digitalCollected = Money.ZERO;
        public void addCaptainEarnings(Money amount) { captainEarnings = captainEarnings.plus(amount); }
        public void addCommission(Money amount) { commission = commission.plus(amount); }
        public void addGst(Money amount) { gst = gst.plus(amount); }
        public void addCash(Money amount) { cashCollected = cashCollected.plus(amount); }
        public void addDigital(Money amount) { digitalCollected = digitalCollected.plus(amount); }
        public Money getCaptainEarnings() { return captainEarnings; }
        public Money getCommission() { return commission; }
        public Money getGst() { return gst; }
        public Money getCashCollected() { return cashCollected; }
        public Money getDigitalCollected() { return digitalCollected; }
    }

    private final Map<Captain, Map<LocalDate, DayEarnings>> records = new IdentityHashMap<>();
    private final Map<Captain, DayEarnings> totals = new IdentityHashMap<>();
    private Money paidByCustomers = Money.ZERO;
    private Money cashCollected = Money.ZERO;
    private Money digitalCollected = Money.ZERO;

    public void recordPayment(Ride ride, Customer customer, Captain rideCaptain,
                              PaymentMethod method, FareReceipt receipt, LocalDate day) {
        paidByCustomers = paidByCustomers.plus(receipt.getTotal());
        if (method == PaymentMethod.CASH) cashCollected = cashCollected.plus(receipt.getTotal());
        else digitalCollected = digitalCollected.plus(receipt.getTotal());

        Money rideNet = receipt.getSubtotal().minus(receipt.getPreviousFees());
        Money rideCaptainShare = rideNet.percent(80);
        Money rideCommission = rideNet.percent(20);
        record(rideCaptain, day, rideCaptainShare, rideCommission, receipt.getGst(),
                method == PaymentMethod.CASH ? receipt.getTotal() : Money.ZERO,
                method == PaymentMethod.CASH ? Money.ZERO : receipt.getTotal());

        if (method == PaymentMethod.CASH) {
            Money duesAdded = receipt.getTotal().minus(rideCaptainShare);
            rideCaptain.addDues(duesAdded);
        }

        for (OutstandingFee fee : customer.getOutstandingFeeDetails()) {
            if (fee.getOriginatingCaptain() != null) {
                Money feeShare = fee.getAmount().percent(80);
                Money feeCommission = fee.getAmount().percent(20);
                record(fee.getOriginatingCaptain(), day, feeShare, feeCommission, Money.ZERO,
                        Money.ZERO, Money.ZERO);
            }
        }
        if (customer.getOutstandingFeeDetails().isEmpty()
                && !receipt.getPreviousFees().isZero()) {
            Money feeShare = receipt.getPreviousFees().percent(80);
            Money feeCommission = receipt.getPreviousFees().percent(20);
            record(rideCaptain, day, feeShare, feeCommission, Money.ZERO,
                    method == PaymentMethod.CASH ? Money.ZERO : Money.ZERO,
                    Money.ZERO);
        }
        customer.clearOutstandingFees();
    }

    private void record(Captain captain, LocalDate day, Money earnings, Money commission,
                        Money gst, Money cash, Money digital) {
        records.computeIfAbsent(captain, k -> new LinkedHashMap<>())
                .computeIfAbsent(day, k -> new DayEarnings())
                .addCaptainEarnings(earnings);
        DayEarnings dayRecord = records.get(captain).get(day);
        dayRecord.addCommission(commission);
        dayRecord.addGst(gst);
        dayRecord.addCash(cash);
        dayRecord.addDigital(digital);
        DayEarnings total = totals.computeIfAbsent(captain, k -> new DayEarnings());
        total.addCaptainEarnings(earnings);
        total.addCommission(commission);
        total.addGst(gst);
        total.addCash(cash);
        total.addDigital(digital);
    }

    public DayEarnings getTotal(Captain captain) {
        return totals.getOrDefault(captain, new DayEarnings());
    }
    public boolean isBalanced() {
        Money captainAndPlatform = Money.ZERO;
        for (DayEarnings total : totals.values()) {
            captainAndPlatform = captainAndPlatform.plus(total.captainEarnings)
                    .plus(total.commission).plus(total.gst);
        }
        return captainAndPlatform.equals(paidByCustomers)
                && paidByCustomers.equals(cashCollected.plus(digitalCollected));
    }
}
