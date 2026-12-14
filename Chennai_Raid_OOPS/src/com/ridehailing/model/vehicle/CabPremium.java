package com.ridehailing.model.vehicle;
import com.ridehailing.model.common.Money;

public final class CabPremium extends Cab {
    public CabPremium(String registrationNumber, String model) { super(registrationNumber, model); }
    public CabPremium(String registrationNumber, String model, String colour) { super(registrationNumber, model, colour); }
    @Override public VehicleType getType() { return VehicleType.CAB_PREMIUM; }
    @Override public Money baseFare() { return Money.of(80); }
    @Override public double perKmRate() { return 20.0; }
    @Override public double perMinuteRate() { return 2.0; }
    @Override public Money minimumFare() { return Money.of(150); }
    @Override public int seatCapacity() { return 6; }
    @Override public double averageSpeedKmph() { return 42; }
    @Override public int luggageCapacity() { return 4; }
}
