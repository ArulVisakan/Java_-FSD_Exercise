package com.ridehailing.model.user;
import com.ridehailing.model.common.Location;
import java.util.Objects;

public abstract class User {
    private final String id;
    private final String name;
    private final String phone;
    private Location location;
    private int ratingCount;
    private int ratingTotal;

    protected User(String id, String name, String phone, Location location) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Name cannot be blank");
        if (phone == null || !phone.matches("\\+91 \\d{5} \\d{5}"))
            throw new IllegalArgumentException("Phone must match +91 98401 23456 format");
        if (location == null) throw new IllegalArgumentException("Location cannot be null");
        this.id = id; this.name = name; this.phone = phone; this.location = location;
    }
    public final String getId() { return id; }
    public final String getName() { return name; }
    public final String getPhone() { return phone; }
    public final Location getLocation() { return location; }
    public abstract String getRole();
    protected final void moveTo(Location location) {
        if (location == null) throw new IllegalArgumentException("Location cannot be null");
        this.location = location;
    }
    public final void receiveRating(int stars) {
        if (stars < 1 || stars > 5) throw new IllegalArgumentException("Stars must be 1-5");
        ratingCount++; ratingTotal += stars;
    }
    public final double getAverageRating() { return ratingCount == 0 ? 0.0 : (double) ratingTotal / ratingCount; }
    public final int getRatingCount() { return ratingCount; }
    public final int getRatingTotal() { return ratingTotal; }
    @Override public final boolean equals(Object o) { return o instanceof User u && id.equals(u.id); }
    @Override public final int hashCode() { return Objects.hash(id); }
    @Override public String toString() { return getRole() + " " + name + " (" + id + ")"; }
}
