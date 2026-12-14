package com.ridehailing.model.vehicle;
import com.ridehailing.model.common.Money;

public abstract class Cab extends Vehicle {
    protected Cab(String registrationNumber, String model) { super(registrationNumber, model); }
    protected Cab(String registrationNumber, String model, String colour) { super(registrationNumber, model, colour); }
    @Override public double averageSpeedKmph() { return 40; }
    @Override public double peakSpeedKmph() { return 32; }
    public abstract int luggageCapacity();
    public final boolean hasAirConditioning() { return true; }
    @Override public String toString() { return super.toString() + ", AC=" + hasAirConditioning(); }
}
