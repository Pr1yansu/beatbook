package in.beatbook.shared;

import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

import org.springframework.stereotype.Component;

/** Applies the same field rules as the web forms to data that arrives another way. */
@Component
public class Checked {

    private final Validator validator;

    Checked(Validator validator) {
        this.validator = validator;
    }

    /** Returns {@code details}, or throws a ConflictException that says what is wrong with it. */
    public <T> T valid(T details) {
        Set<ConstraintViolation<T>> problems = validator.validate(details);
        if (!problems.isEmpty()) {
            throw new ConflictException(
                    problems.stream().map(ConstraintViolation::getMessage).sorted().collect(Collectors.joining(". ")));
        }
        return details;
    }
}
