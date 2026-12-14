package com.ridehailing.service;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.payment.PaymentStatus;

public class PaymentService {
    public PaymentStatus pay(Payable payable, Money amount) throws RideHailingException {
        return payable.pay(amount);
    }
}
