package com.ridehailing.time;
import java.time.LocalDateTime;

public class SimulatedClock {
    private LocalDateTime now;
    public SimulatedClock(LocalDateTime start) {
        if (start == null) throw new IllegalArgumentException("Clock start cannot be null");
        this.now = start;
    }
    public LocalDateTime now() { return now; }
    public void advanceMinutes(long minutes) {
        if (minutes < 0) throw new IllegalArgumentException("Minutes cannot be negative");
        now = now.plusMinutes(minutes);
    }
    public void set(LocalDateTime time) {
        if (time == null) throw new IllegalArgumentException("Time cannot be null");
        now = time;
    }
}
