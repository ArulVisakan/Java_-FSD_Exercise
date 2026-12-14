package com.ridehailing.model.vehicle;
import com.ridehailing.model.common.Money;
import java.util.Objects;

public abstract class Vehicle {
    private final String registrationNumber;
    private final String model;
    private final String colour;

    protected Vehicle(String registrationNumber, String model) {
        this(registrationNumber, model, "White");
    }
    protected Vehicle(String registrationNumber, String model, String colour) {
        if (registrationNumber == null || !registrationNumber.matches("TN-\\d{2}-[A-Z]{1,2}-\\d{4}"))
            throw new IllegalArgumentException("Invalid Tamil Nadu number plate");
        if (model == null || model.isBlank()) throw new IllegalArgumentException("Model cannot be blank");
        this.registrationNumber = registrationNumber;
        this.model = model;
        this.colour = colour == null || colour.isBlank() ? "White" : colour;
    }
    public final String getRegistrationNumber() { return registrationNumber; }
    public final String getModel() { return model; }
    public final String getColour() { return colour; }
    public abstract VehicleType getType();
    public abstract Money baseFare();
    public abstract double perKmRate();
    public abstract double perMinuteRate();
    public abstract Money minimumFare();
    public abstract int seatCapacity();
    public abstract double averageSpeedKmph();
    public abstract double peakSpeedKmph();

    public final Money calculateBaseFare(double distanceKm, long minutes) {
        if (distanceKm < 0 || minutes < 0) throw new IllegalArgumentException("Distance and minutes cannot be negative");
        Money fare = baseFare()
                .plus(Money.of(BigDecimalFromDouble.of(perKmRate()).multiply(BigDecimalFromDouble.of(distanceKm))))
                .plus(Money.of(BigDecimalFromDouble.of(perMinuteRate()).multiply(BigDecimalFromDouble.of(minutes))));
        return Money.max(fare, minimumFare());
    }
    public long travelMinutes(double km, boolean peakHour, boolean congestedZone) {
        if (km < 0) throw new IllegalArgumentException("Distance cannot be negative");
        double speed = peakHour ? peakSpeedKmph() : averageSpeedKmph();
        if (peakHour && congestedZone) speed *= 0.60;
        if (speed <= 0) throw new IllegalStateException("Vehicle speed must be positive");
        long minutes = (long) Math.ceil(km / speed * 60.0);
        return Math.max(1, minutes);
    }
    @Override public boolean equals(Object o) { return o instanceof Vehicle v && registrationNumber.equals(v.registrationNumber); }
    @Override public int hashCode() { return Objects.hash(registrationNumber); }
    @Override public String toString() {
        return getType().getDisplayName() + " " + model + " (" + registrationNumber + ", " + colour + ")";
    }
    private static final class BigDecimalFromDouble {
        static java.math.BigDecimal of(double value) { return java.math.BigDecimal.valueOf(value); }
    }
}
