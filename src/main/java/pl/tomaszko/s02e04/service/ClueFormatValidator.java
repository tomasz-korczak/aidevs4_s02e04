package pl.tomaszko.s02e04.service;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class ClueFormatValidator {

    private static final Pattern DATE_PATTERN = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern CONFIRMATION_PATTERN = Pattern.compile("^SEC-.{32}$");

    public Optional<String> validateDate(String date) {
        if (date == null || !DATE_PATTERN.matcher(date).matches()) {
            return Optional.of("Invalid date format; expected YYYY-MM-DD");
        }
        return Optional.empty();
    }

    public Optional<String> validatePassword(String password) {
        if (password == null || password.isBlank()) {
            return Optional.of("Password must not be blank");
        }
        return Optional.empty();
    }

    public Optional<String> validateConfirmationCode(String confirmationCode) {
        if (confirmationCode == null || !CONFIRMATION_PATTERN.matcher(confirmationCode).matches()) {
            return Optional.of("Invalid confirmation code; expected SEC- followed by exactly 32 characters");
        }
        return Optional.empty();
    }

    public Optional<String> validateAll(String password, String date, String confirmationCode) {
        Optional<String> passwordError = validatePassword(password);
        if (passwordError.isPresent()) {
            return passwordError;
        }
        Optional<String> dateError = validateDate(date);
        if (dateError.isPresent()) {
            return dateError;
        }
        return validateConfirmationCode(confirmationCode);
    }
}
