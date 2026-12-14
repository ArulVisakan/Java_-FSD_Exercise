package com.ridehailing.model.common;

import java.util.Objects;

public final class Location {
    private final String name;
    private final double latitude;
    private final double longitude;

    public Location(String name, double latitude, double longitude) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Location name cannot be blank");
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
    }
    public String getName() { return name; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }

    public double distanceTo(Location other) {
        Objects.requireNonNull(other, "Location cannot be null");
        double lat1 = Math.toRadians(latitude);
        double lat2 = Math.toRadians(other.latitude);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(other.longitude - longitude);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
    public boolean isWithinKm(Location other, double km) {
        return distanceTo(other) <= km;
    }
    public boolean isWithinMeters(Location other, double metres) {
        return distanceTo(other) * 1000.0 <= metres;
    }
    public Location pointTowards(Location dest, double fraction, String name) {
        if (fraction < 0 || fraction > 1) throw new IllegalArgumentException("Fraction must be from 0 to 1");
        return new Location(name,
                latitude + (dest.latitude - latitude) * fraction,
                longitude + (dest.longitude - longitude) * fraction);
    }
    @Override public boolean equals(Object o) {
        if (!(o instanceof Location l)) return false;
        return Double.compare(latitude, l.latitude) == 0 && Double.compare(longitude, l.longitude) == 0;
    }
    @Override public int hashCode() { return Objects.hash(latitude, longitude); }
    @Override public String toString() { return name + " (" + latitude + ", " + longitude + ")"; }
}
