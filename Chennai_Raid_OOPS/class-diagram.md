```mermaid
classDiagram
    User <|-- Customer
    User <|-- Captain
    Vehicle <|-- Bike
    Vehicle <|-- Auto
    Vehicle <|-- Cab
    Cab <|-- CabEconomy
    Cab <|-- CabPremium
    Captain *-- Vehicle
    Ride *-- RideRequest
    Ride o-- Customer
    Ride o-- Captain
    Payable <|.. UpiPayment
    Payable <|.. CashPayment
    Payable <|.. WalletPayment
    Notifier <|.. PushNotifier
    Notifier <|.. SmsNotifier
    RideService --> MatchingService
    RideService --> FareService
    RideService --> PaymentService
    RideService --> EarningsService
```
