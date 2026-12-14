package com.ridehailing.model.ride;
import com.ridehailing.model.common.Money;
import java.math.BigDecimal;

public final class FareEstimate {
    private final Money amount;
    private final BigDecimal surge;
    private final long etaMinutes;
    public FareEstimate(Money amount, BigDecimal surge, long etaMinutes) {
        this.amount = amount; this.surge = surge; this.etaMinutes = etaMinutes;
    }
    public Money getAmount() { return amount; }
    public BigDecimal getSurge() { return surge; }
    public long getEtaMinutes() { return etaMinutes; }
    @Override public String toString() { return amount + " (surge " + surge + "x, ETA " + etaMinutes + " min)"; }
}
