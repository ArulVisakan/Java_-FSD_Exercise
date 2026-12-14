package com.ridehailing.model.common;

import java.time.LocalDateTime;

public final class ServiceArea {
    private ServiceArea() {}
    public static boolean isInside(Location location) {
        if (location == null) throw new IllegalArgumentException("Location cannot be null");
        return location.getLatitude() >= 12.80 && location.getLatitude() <= 13.20
                && location.getLongitude() >= 80.00 && location.getLongitude() <= 80.32;
    }
    public static boolean isHotspot(Location location) {
        return location.isWithinKm(ChennaiPlaces.CHENNAI_CENTRAL, 1.5)
                || location.isWithinKm(ChennaiPlaces.KOYAMBEDU, 1.5)
                || location.isWithinKm(ChennaiPlaces.CHENNAI_AIRPORT, 1.5);
    }
    public static boolean isCongested(Location location) {
        return location.isWithinKm(ChennaiPlaces.T_NAGAR, 3)
                || location.isWithinKm(ChennaiPlaces.KOYAMBEDU, 3)
                || location.isWithinKm(ChennaiPlaces.PERUNGUDI, 3)
                || location.isWithinKm(ChennaiPlaces.SHOLINGANALLUR, 3);
    }
    public static boolean isPeakHour(LocalDateTime time) {
        int minutes = time.getHour() * 60 + time.getMinute();
        return (minutes >= 480 && minutes <= 660) || (minutes >= 1020 && minutes <= 1260);
    }
}
