package com.shiori.auth.support;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Locale;

@Component
public class VerificationCodeGenerator {

    private static final int CODE_BOUND = 1_000_000;

    private final SecureRandom secureRandom =
            new SecureRandom();

    public String generate() {
        int number = secureRandom.nextInt(CODE_BOUND);

        return String.format(
                Locale.ROOT,
                "%06d",
                number
        );
    }
}