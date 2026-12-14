package com.ridehailing.model.ride;
import java.time.LocalDateTime;

public final class TimelineEntry {
    private final LocalDateTime time;
    private final RideStatus status;
    private final String note;
    public TimelineEntry(LocalDateTime time, RideStatus status, String note) {
        this.time = time; this.status = status; this.note = note;
    }
    public LocalDateTime getTime() { return time; }
    public RideStatus getStatus() { return status; }
    public String getNote() { return note; }
    @Override public String toString() { return time + " | " + status.getLabel() + " | " + note; }
}
