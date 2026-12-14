package com.ridehailing.service;
import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.User;
import java.util.*;

public class RatingService {
    private final Set<String> captainRatedRides = new HashSet<>();
    private final Set<String> customerRatedRides = new HashSet<>();
    public void rateCaptain(Ride ride, Captain captain, int stars) throws InvalidRideStatusException {
        if (ride.getStatus() != RideStatus.COMPLETED) throw new InvalidRideStatusException("Only completed rides can be rated");
        if (captainRatedRides.contains(ride.getId())) throw new InvalidRideStatusException("Captain already rated");
        captain.receiveRating(stars); captainRatedRides.add(ride.getId());
    }
    public void rateCustomer(Ride ride, User customer, int stars) throws InvalidRideStatusException {
        if (ride.getStatus() != RideStatus.COMPLETED) throw new InvalidRideStatusException("Only completed rides can be rated");
        if (customerRatedRides.contains(ride.getId())) throw new InvalidRideStatusException("Customer already rated");
        customer.receiveRating(stars); customerRatedRides.add(ride.getId());
    }
    public List<Captain> leaderboard(List<Captain> captains) {
        Comparator<Captain> comparator = Comparator
                .comparing(Captain::getAverageRating)
                .reversed()
                .thenComparing(Comparator.comparingInt(Captain::getRatingCount).reversed());
        List<Captain> copy = new ArrayList<>(captains);
        copy.sort(comparator);
        return copy;
    }
    public List<Captain> flaggedCaptains(List<Captain> captains) {
        return captains.stream().filter(Captain::isFlagged).toList();
    }
}
