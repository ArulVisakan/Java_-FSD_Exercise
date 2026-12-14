package com.ridehailing.notification;
import com.ridehailing.model.user.User;
import java.util.Set;

public class SmsNotifier implements Notifier {
    private final NotificationLog log;
    private static final Set<RideEvent> IMPORTANT = Set.of(
            RideEvent.CAPTAIN_ASSIGNED, RideEvent.RIDE_COMPLETED,
            RideEvent.PAYMENT_SUCCESS, RideEvent.PAYMENT_FAILED, RideEvent.RIDE_CANCELLED);
    public SmsNotifier(NotificationLog log) { this.log = log; }
    @Override public boolean handles(RideEvent event) { return IMPORTANT.contains(event); }
    @Override public void notify(User recipient, RideEvent event, String message) {
        log.add(recipient, event, "SMS: " + message);
    }
}
