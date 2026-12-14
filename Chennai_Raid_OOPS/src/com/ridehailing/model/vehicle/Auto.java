package com.ridehailing.model.vehicle;
import com.ridehailing.model.common.Money;

public final class Auto extends Vehicle {
    public Auto(String registrationNumber, String model) { super(registrationNumber, model); }
    public Auto(String registrationNumber, String model, String colour) { super(registrationNumber, model, colour); }
    @Override public VehicleType getType() { return VehicleType.AUTO; }
    @Override public Money baseFare() { return Money.of(25); }
    @Override public double perKmRate() { return 11.0; }
    @Override public double perMinuteRate() { return 1.0; }
    @Override public Money minimumFare() { return Money.of(35); }
    @Override public int seatCapacity() { return 3; }
    @Override public double averageSpeedKmph() { return 30; }
    @Override public double peakSpeedKmph() { return 22; }
}
