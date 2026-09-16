package com.shiori.auth.validation;

import com.shiori.auth.dto.request.SignupRequest;
import com.shiori.user.entity.Gender;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Year;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SignupRequestValidationTest {

    private ValidatorFactory validatorFactory;
    private Validator validator;

    @BeforeEach
    void setUp() {
        validatorFactory =
                Validation.buildDefaultValidatorFactory();
        validator = validatorFactory.getValidator();
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void acceptsValidBirthYear() {
        int birthYear = Year.now().getValue() - 20;
        SignupRequest request = createRequest(birthYear);

        Set<ConstraintViolation<SignupRequest>> violations =
                validator.validate(request);

        assertTrue(violations.isEmpty());
    }

    @Test
    void rejectsBirthYearYoungerThanFifteen() {
        int birthYear = Year.now().getValue() - 14;
        SignupRequest request = createRequest(birthYear);

        Set<ConstraintViolation<SignupRequest>> violations =
                validator.validate(request);

        assertTrue(hasBirthYearViolation(violations));
    }

    @Test
    void rejectsBirthYearOlderThanNinetyNine() {
        int birthYear = Year.now().getValue() - 100;
        SignupRequest request = createRequest(birthYear);

        Set<ConstraintViolation<SignupRequest>> violations =
                validator.validate(request);

        assertTrue(hasBirthYearViolation(violations));
    }

    private SignupRequest createRequest(int birthYear) {
        return new SignupRequest(
                "user@example.com",
                "Password1!",
                "reader",
                birthYear,
                Gender.NONE,
                Set.of(1L),
                Set.of(1L),
                5
        );
    }

    private boolean hasBirthYearViolation(
            Set<ConstraintViolation<SignupRequest>> violations
    ) {
        return violations.stream()
                .anyMatch(violation ->
                        violation.getPropertyPath()
                                .toString()
                                .equals("birthYear")
                );
    }
}