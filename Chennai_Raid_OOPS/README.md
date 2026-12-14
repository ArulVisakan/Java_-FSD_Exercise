# Chennai Ride App

A Java 17 console implementation of the Chennai Ride OOPs assignment.

## Run

Windows:

```bat
build.bat
```

PowerShell or Linux:

```bash
bash build.sh
```

Manual compile:

```bash
javac --release 17 -d out $(find src -name "*.java")
java -cp out com.ridehailing.app.ChennaiRideApp
```

## OOPs concept map

- Encapsulation: private fields in `User`, `Ride`, `Vehicle`, `Customer`, and `Captain`; ride status changes only through `assignCaptain`, `start`, `cancel`, `complete`, and related methods.
- Abstract classes: `User`, `Vehicle`, and `Cab`.
- Interfaces: `Payable` and `Notifier`.
- Hierarchical inheritance: `User -> Customer/Captain`; `Vehicle -> Bike/Auto/Cab`.
- Multilevel inheritance: `Vehicle -> Cab -> CabEconomy/CabPremium`.
- Runtime polymorphism: `Vehicle.calculateBaseFare` calls overridden rate methods.
- Dynamic dispatch: `PaymentService.pay(Payable, Money)` invokes the payment implementation's `pay` method.
- Overloading: constructors in `Captain` and `Vehicle`; `RideService.bookRide` overloads.
- Composition: `Captain` holds a final `Vehicle`.
- Aggregation: `Ride` holds `Customer` and `Captain` references.
- Immutability: `Money`, `Location`, `FareReceipt`, `TimelineEntry`.
- Enums: `VehicleType`, `RideStatus`, `CaptainStatus`, `PaymentMethod`, and `CancellationReason`.
- Static members: ID counters and fare constants; platform constants are in fare and earnings services.
- Final keyword: `Bike`, `CabEconomy`, `CabPremium`, `Money`, `Vehicle.calculateBaseFare`, and `User` equality methods.
- Equality: entity equality by ID in `User` and `Ride`; value equality in `Money` and `Location`.
- Checked custom exceptions: business outcomes extend `RideHailingException`.

## Exception design

Checked `RideHailingException` subclasses represent caller-visible business outcomes such as invalid bookings, no captains, payment failures, and status violations. The caller is therefore forced to handle or report these outcomes.

Unchecked `IllegalArgumentException` and `IllegalStateException` represent programming mistakes or impossible object states: negative money, invalid locations or names, malformed registration plates, duplicate payment use, and invalid object transitions.

## Determinism

OTP and UPI randomness use explicit seeded `Random` instances. The main application uses a `SimulatedClock`, and all fare calculations use `BigDecimal`/`Money`.
