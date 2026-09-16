package com.shiori.auth.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Year;

public class BirthYearValidator
        implements ConstraintValidator<ValidBirthYear, Integer> {

    private static final int MIN_AGE = 15;
    private static final int MAX_AGE = 99;

    @Override
    public boolean isValid(
            Integer birthYear,
            ConstraintValidatorContext context
    ) {
        if (birthYear == null) {
            return true;
        }

        int currentYear = Year.now().getValue();
        int earliestBirthYear = currentYear - MAX_AGE;
        int latestBirthYear = currentYear - MIN_AGE;

        return birthYear >= earliestBirthYear
                && birthYear <= latestBirthYear;
    }
}