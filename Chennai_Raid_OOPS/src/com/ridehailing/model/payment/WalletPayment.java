package com.ridehailing.model.payment;
import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;

public class WalletPayment implements Payable {
    private final Customer customer;
    private PaymentStatus status = PaymentStatus.NOT_ATTEMPTED;
    private String message = "";
    public WalletPayment(Customer customer) { this.customer = customer; }
    @Override public PaymentStatus pay(Money amount) throws InsufficientWalletBalanceException {
        if (status != PaymentStatus.NOT_ATTEMPTED) throw new IllegalStateException("Payment object used twice");
        try {
            customer.debitWallet(amount);
            status = PaymentStatus.SUCCESS;
            message = "Paid from wallet";
        } catch (InsufficientWalletBalanceException ex) {
            status = PaymentStatus.FAILED;
            message = ex.getMessage();
            throw ex;
        }
        return status;
    }
    @Override public PaymentMethod method() { return PaymentMethod.WALLET; }
    @Override public PaymentStatus status() { return status; }
    @Override public String resultMessage() { return message; }
}
