package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class SolverOutcome {

    public enum Status {
        RUNNING,
        SUCCESS,
        HARD_FAIL_VERIFICATION,
        HARD_FAIL_EXPLORATION
    }

    private static final Pattern FLAG_PATTERN = Pattern.compile("\\{FLG:[^}]+}");

    private volatile Status status = Status.RUNNING;
    private volatile String flag;

    public Status getStatus() {
        return status;
    }

    public Optional<String> getFlag() {
        return Optional.ofNullable(flag);
    }

    public boolean isRunning() {
        return status == Status.RUNNING;
    }

    public void markSuccess(String flagValue) {
        this.flag = extractFlag(flagValue).orElse(flagValue);
        this.status = Status.SUCCESS;
    }

    public void markHardFailVerification() {
        this.status = Status.HARD_FAIL_VERIFICATION;
    }

    public void markHardFailExploration() {
        this.status = Status.HARD_FAIL_EXPLORATION;
    }

    public Optional<String> extractFlag(String text) {
        if (text == null) {
            return Optional.empty();
        }
        Matcher matcher = FLAG_PATTERN.matcher(text);
        if (matcher.find()) {
            return Optional.of(matcher.group());
        }
        return Optional.empty();
    }
}
