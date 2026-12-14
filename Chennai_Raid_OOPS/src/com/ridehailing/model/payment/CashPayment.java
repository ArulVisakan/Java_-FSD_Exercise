package com.ridehailing.model.payment;
import com.ridehailing.model.common.Money;

public class CashPayment implements Payable {
    private PaymentStatus status = PaymentStatus.NOT_ATTEMPTED;
    private String message = "";
    @Override public PaymentStatus pay(Money amount) {
        if (status != PaymentStatus.NOT_ATTEMPTED) throw new IllegalStateException("Payment object used twice");
        status = PaymentStatus.SUCCESS; message = "Cash collected";
        return status;
    }
    @Override public PaymentMethod method() { return PaymentMethod.CASH; }
    @Override public PaymentStatus status() { return status; }
    @Override public String resultMessage() { return message; }
}
