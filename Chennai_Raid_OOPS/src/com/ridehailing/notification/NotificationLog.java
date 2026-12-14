package com.ridehailing.notification;
import com.ridehailing.model.user.User;
import java.util.*;

public class NotificationLog {
    private final Map<String, List<String>> messages = new LinkedHashMap<>();
    public void add(User recipient, RideEvent event, String message) {
        messages.computeIfAbsent(recipient.getId(), k -> new ArrayList<>())
                .add(event + ": " + message);
    }
    public List<String> forUser(User recipient) {
        return Collections.unmodifiableList(messages.getOrDefault(recipient.getId(), List.of()));
    }
    public void printAll() {
        messages.forEach((id, entries) -> {
            System.out.println("Notifications for " + id + ":");
            entries.forEach(e -> System.out.println("  " + e));
        });
    }
}
