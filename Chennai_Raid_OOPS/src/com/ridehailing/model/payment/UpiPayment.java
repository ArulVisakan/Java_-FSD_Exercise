package com.ridehailing.model.payment;
import com.ridehailing.model.common.Money;
import java.util.Random;

public class UpiPayment implements Payable {
    private final Random random;
    private final boolean bankOutage;
    private PaymentStatus status = PaymentStatus.NOT_ATTEMPTED;
    private String message = "";
    public UpiPayment(Random random, boolean bankOutage) {
        this.random = random; this.bankOutage = bankOutage;
    }
    @Override public PaymentStatus pay(Money amount) {
        if (status != PaymentStatus.NOT_ATTEMPTED) throw new IllegalStateException("Payment object used twice");
        if (bankOutage) {
            status = PaymentStatus.FAILED; message = "UPI bank outage";
        } else {
            status = PaymentStatus.SUCCESS;
            long reference = 100_000_000_000L + (Math.abs(random.nextLong()) % 900_000_000_000L);
            message = "UPI success ref " + String.format("%012d", reference);
        }
        return status;
    }
    @Override public PaymentMethod method() { return PaymentMethod.UPI; }
    @Override public PaymentStatus status() { return status; }
    @Override public String resultMessage() { return message; }
}
