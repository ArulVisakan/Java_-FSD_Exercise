package com.ridehailing.app;
import com.ridehailing.model.common.ChennaiPlaces;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.*;
import com.ridehailing.time.SimulatedClock;
import java.time.LocalDateTime;
import java.util.*;

public class ChennaiWorld {
    private final List<Customer> customers = new ArrayList<>();
    private final List<Captain> captains = new ArrayList<>();
    private final SimulatedClock clock;

    public ChennaiWorld(SimulatedClock clock) {
        this.clock = clock;
        seedCustomers();
        seedCaptains();
    }
    private void seedCustomers() {
        customers.add(new Customer("Arun", "+91 98401 11111", ChennaiPlaces.EGMORE, "arun@okhdfcbank"));
        customers.add(new Customer("Meera", "+91 98401 22222", ChennaiPlaces.T_NAGAR, "meera@okhdfcbank"));
        customers.add(new Customer("Karthik", "+91 98401 33333", ChennaiPlaces.CHENNAI_CENTRAL, "karthik@okhdfcbank"));
        customers.add(new Customer("Divya", "+91 98401 44444", ChennaiPlaces.TAMBARAM, "divya@okhdfcbank"));
    }
    private void seedCaptains() {
        Captain c1 = new Captain("Ravi", "+91 98401 50001", ChennaiPlaces.EGMORE,
                new CabEconomy("TN-09-AB-1001", "Dzire"), 10);
        Captain c2 = captain("Suresh", ChennaiPlaces.EGMORE, new CabEconomy("TN-09-AB-1002", "Etios"));
        Captain c3 = captain("Ganesh", ChennaiPlaces.KOYAMBEDU, new CabPremium("TN-09-CD-2001", "Innova"));
        Captain c4 = captain("Vikram", ChennaiPlaces.CHENNAI_CENTRAL, new CabPremium("TN-09-CD-2002", "Crysta"));
        Captain c5 = captain("Prakash", ChennaiPlaces.T_NAGAR, new Bike("TN-09-EF-3001", "Splendor"));
        Captain c6 = captain("Mani", ChennaiPlaces.CHENNAI_AIRPORT, new Bike("TN-09-EF-3002", "Activa"));
        Captain c7 = captain("Raj", ChennaiPlaces.T_NAGAR, new Auto("TN-09-GH-4001", "Bajaj"));
        Captain c8 = captain("Mohan", ChennaiPlaces.SHOLINGANALLUR, new Auto("TN-09-GH-4002", "TVS"));
        c8 = new Captain("Mohan", "+91 98401 88888", ChennaiPlaces.SHOLINGANALLUR,
                new Auto("TN-09-GH-4002", "TVS"), 60, 4, 16, Money.of(540));
        captains.clear();
        Collections.addAll(captains, c1, c2, c3, c4, c5, c6, c7, c8);
        for (Captain c : captains) {
            if (c == c8) continue;
            if (c.getStatus() == com.ridehailing.model.user.CaptainStatus.KYC_PENDING) c.verifyKyc();
        }
        captains.forEach(c -> {
            try { c.goOnline(c.getLocation(), clock.now()); } catch (Exception ignored) {}
        });
    }
    private Captain captain(String name, com.ridehailing.model.common.Location location, Vehicle vehicle) {
        Captain captain = new Captain(name, "+91 98401 " + String.format("%05d", 5000 + captains.size()), location, vehicle);
        return captain;
    }
    public List<Customer> getCustomers() { return customers; }
    public List<Captain> getCaptains() { return captains; }
}
