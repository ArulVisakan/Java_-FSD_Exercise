package com.ridehailing.model.user;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.OutstandingFee;
import java.util.*;

public class Customer extends User {
    private static int counter = 1001;
    private final String upiId;
    private Money walletBalance = Money.ZERO;
    private final List<Ride> rideHistory = new ArrayList<>();
    private final List<Money> outstandingFees = new ArrayList<>();
    private final List<OutstandingFee> outstandingFeeDetails = new ArrayList<>();
    private final Set<String> usedCoupons = new HashSet<>();

    public Customer(String name, String phone, Location location, String upiId) {
        this("CUS-" + counter++, name, phone, location, upiId);
    }
    private Customer(String id, String name, String phone, Location location, String upiId) {
        super(id, name, phone, location);
        if (upiId == null || !upiId.contains("@")) throw new IllegalArgumentException("UPI ID must contain @");
        this.upiId = upiId;
    }
    public String getUpiId() { return upiId; }
    public Money getWalletBalance() { return walletBalance; }
    public void topUpWallet(Money amount) {
        if (amount == null || amount.isZero()) throw new IllegalArgumentException("Top-up must be positive");
        if (amount.isGreaterThan(Money.of(10000))) throw new IllegalArgumentException("Top-up cannot exceed 10000");
        walletBalance = walletBalance.plus(amount);
    }
    public void debitWallet(Money amount) throws InsufficientWalletBalanceException {
        if (walletBalance.isLessThan(amount)) throw new InsufficientWalletBalanceException(walletBalance, amount);
        walletBalance = walletBalance.minus(amount);
    }
    public List<Ride> getRideHistory() { return Collections.unmodifiableList(rideHistory); }
    public void addRide(Ride ride) { rideHistory.add(ride); }
    public List<Money> getOutstandingFees() { return Collections.unmodifiableList(outstandingFees); }
    public void addOutstandingFee(Money fee) { if (!fee.isZero()) outstandingFees.add(fee); }
    public void addOutstandingFee(OutstandingFee fee) {
        outstandingFeeDetails.add(fee);
        addOutstandingFee(fee.getAmount());
    }
    public List<OutstandingFee> getOutstandingFeeDetails() { return Collections.unmodifiableList(outstandingFeeDetails); }
    public Money clearOutstandingFees() {
        Money total = Money.ZERO;
        for (Money fee : outstandingFees) total = total.plus(fee);
        outstandingFees.clear();
        outstandingFeeDetails.clear();
        return total;
    }
    public Set<String> getUsedCoupons() { return Collections.unmodifiableSet(usedCoupons); }
    public void useCoupon(String coupon) { usedCoupons.add(coupon); }
    public void move(Location location) { moveTo(location); }
    @Override public String getRole() { return "Customer"; }
}
