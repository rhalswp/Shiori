package com.shiori.book.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class BookViewIdentityService {

    public static final String COOKIE_NAME =
            "bookViewVisitor";

    private static final Duration COOKIE_MAX_AGE =
            Duration.ofDays(365);

    public Identity resolve(
            Long userId,
            HttpServletRequest request
    ) {
        if (userId != null) {
            return new Identity(
                    "user:" + userId,
                    null
            );
        }

        String visitorId = findVisitorId(request);

        if (visitorId != null) {
            return new Identity(
                    "visitor:" + visitorId,
                    null
            );
        }

        String createdVisitorId =
                UUID.randomUUID().toString();

        ResponseCookie cookie =
                ResponseCookie.from(
                                COOKIE_NAME,
                                createdVisitorId
                        )
                        .httpOnly(true)
                        .secure(request.isSecure())
                        .sameSite("Lax")
                        .path("/")
                        .maxAge(COOKIE_MAX_AGE)
                        .build();

        return new Identity(
                "visitor:" + createdVisitorId,
                cookie
        );
    }

    private String findVisitorId(
            HttpServletRequest request
    ) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return null;
        }

        for (Cookie cookie : cookies) {
            if (!COOKIE_NAME.equals(cookie.getName())) {
                continue;
            }

            String value = cookie.getValue();

            if (isUuid(value)) {
                return value;
            }
        }

        return null;
    }

    private boolean isUuid(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }

        try {
            UUID.fromString(value);
            return true;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    public record Identity(
            String viewerKey,
            ResponseCookie cookie
    ) {
    }
}