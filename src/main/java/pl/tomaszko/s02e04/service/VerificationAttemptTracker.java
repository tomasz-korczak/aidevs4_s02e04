package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

@Component
public class VerificationAttemptTracker {

    private int completedAttempts;

    public void recordCompleted() {
        completedAttempts++;
    }

    public int getCompletedAttempts() {
        return completedAttempts;
    }

    public boolean isLimitReached(int limit) {
        return completedAttempts >= limit;
    }

    public boolean canAttempt(int limit) {
        return completedAttempts < limit;
    }
}
