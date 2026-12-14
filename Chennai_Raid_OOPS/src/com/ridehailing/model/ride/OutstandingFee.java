package com.ridehailing.model.ride;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;

public final class OutstandingFee {
    private final Money amount;
    private final Captain originatingCaptain;
    private final CancellationReason reason;
    public OutstandingFee(Money amount, Captain originatingCaptain, CancellationReason reason) {
        if (amount == null) throw new IllegalArgumentException("Fee cannot be null");
        this.amount = amount; this.originatingCaptain = originatingCaptain; this.reason = reason;
    }
    public Money getAmount() { return amount; }
    public Captain getOriginatingCaptain() { return originatingCaptain; }
    public CancellationReason getReason() { return reason; }
}
