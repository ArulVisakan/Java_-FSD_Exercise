package com.ridehailing.model.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Money implements Comparable<Money> {
    public static final Money ZERO = new Money(BigDecimal.ZERO);
    private final BigDecimal amount;

    private Money(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Amount cannot be null");
        if (amount.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Money cannot be negative");
        this.amount = amount.setScale(2, RoundingMode.HALF_UP);
    }

    public static Money of(long amount) { return new Money(BigDecimal.valueOf(amount)); }
    public static Money of(String amount) { return new Money(new BigDecimal(amount)); }
    public static Money of(BigDecimal amount) { return new Money(amount); }
    public BigDecimal amount() { return amount; }
    public Money plus(Money other) { return of(amount.add(other.amount)); }
    public Money minus(Money other) {
        BigDecimal result = amount.subtract(other.amount);
        if (result.compareTo(BigDecimal.ZERO) < 0) throw new IllegalArgumentException("Insufficient money");
        return of(result);
    }
    public Money times(double factor) {
        return of(amount.multiply(BigDecimal.valueOf(factor)).setScale(2, RoundingMode.HALF_UP));
    }
    public Money percent(int percent) {
        return of(amount.multiply(BigDecimal.valueOf(percent)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
    }
    public boolean isGreaterThan(Money other) { return amount.compareTo(other.amount) > 0; }
    public boolean isLessThan(Money other) { return amount.compareTo(other.amount) < 0; }
    public boolean isZero() { return amount.compareTo(BigDecimal.ZERO) == 0; }
    public static Money max(Money a, Money b) { return a.isGreaterThan(b) ? a : b; }
    public static Money min(Money a, Money b) { return a.isLessThan(b) ? a : b; }

    @Override public int compareTo(Money other) { return amount.compareTo(other.amount); }
    @Override public boolean equals(Object o) { return o instanceof Money m && amount.compareTo(m.amount) == 0; }
    @Override public int hashCode() { return amount.stripTrailingZeros().hashCode(); }
    @Override public String toString() {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ENGLISH);
        symbols.setGroupingSeparator(',');
        DecimalFormat format = new DecimalFormat("\u20b9#,##0.00", symbols);
        return format.format(amount);
    }
}
