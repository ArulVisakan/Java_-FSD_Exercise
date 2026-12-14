package com.ridehailing.model.ride;
import com.ridehailing.model.common.Money;

public final class FareReceipt {
    private final double distanceKm;
    private final long minutes;
    private final Money fareBeforeSurge;
    private final Money waitingCharge;
    private final Money surgeCharge;
    private final Money nightCharge;
    private final Money tripFare;
    private final Money couponDiscount;
    private final Money previousFees;
    private final Money subtotal;
    private final Money gst;
    private final Money total;

    public FareReceipt(double distanceKm, long minutes, Money fareBeforeSurge, Money waitingCharge,
                       Money surgeCharge, Money nightCharge, Money couponDiscount, Money previousFees) {
        this.distanceKm = distanceKm; this.minutes = minutes; this.fareBeforeSurge = fareBeforeSurge;
        this.waitingCharge = waitingCharge; this.surgeCharge = surgeCharge; this.nightCharge = nightCharge;
        this.couponDiscount = couponDiscount; this.previousFees = previousFees;
        this.tripFare = fareBeforeSurge.plus(waitingCharge).plus(surgeCharge).plus(nightCharge);
        Money beforeGst = tripFare.minus(couponDiscount).plus(previousFees);
        this.subtotal = beforeGst;
        this.gst = beforeGst.percent(5);
        this.total = subtotal.plus(gst);
    }
    public double getDistanceKm() { return distanceKm; }
    public long getMinutes() { return minutes; }
    public Money getFareBeforeSurge() { return fareBeforeSurge; }
    public Money getWaitingCharge() { return waitingCharge; }
    public Money getSurgeCharge() { return surgeCharge; }
    public Money getNightCharge() { return nightCharge; }
    public Money getTripFare() { return tripFare; }
    public Money getCouponDiscount() { return couponDiscount; }
    public Money getPreviousFees() { return previousFees; }
    public Money getSubtotal() { return subtotal; }
    public Money getGst() { return gst; }
    public Money getTotal() { return total; }
}
