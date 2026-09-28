package com.shiori.book.service;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookViewIdentityServiceTest {

    private final BookViewIdentityService service =
            new BookViewIdentityService();

    @Test
    void usesUserIdForLoggedInUser() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        BookViewIdentityService.Identity identity =
                service.resolve(
                        20L,
                        request
                );

        assertEquals(
                "user:20",
                identity.viewerKey()
        );
        assertNull(identity.cookie());
    }

    @Test
    void usesExistingVisitorCookieForGuest() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        String visitorId =
                "7a4f80aa-182d-4b89-b773-36b38845c075";

        request.setCookies(
                new Cookie(
                        BookViewIdentityService.COOKIE_NAME,
                        visitorId
                )
        );

        BookViewIdentityService.Identity identity =
                service.resolve(
                        null,
                        request
                );

        assertEquals(
                "visitor:" + visitorId,
                identity.viewerKey()
        );
        assertNull(identity.cookie());
    }

    @Test
    void createsVisitorCookieForNewGuest() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        BookViewIdentityService.Identity identity =
                service.resolve(
                        null,
                        request
                );

        assertTrue(
                identity.viewerKey()
                        .startsWith("visitor:")
        );
        assertNotNull(identity.cookie());
        assertEquals(
                BookViewIdentityService.COOKIE_NAME,
                identity.cookie().getName()
        );
        assertTrue(identity.cookie().isHttpOnly());
        assertEquals(
                "Lax",
                identity.cookie().getSameSite()
        );
    }

    @Test
    void replacesInvalidVisitorCookie() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setCookies(
                new Cookie(
                        BookViewIdentityService.COOKIE_NAME,
                        "invalid"
                )
        );

        BookViewIdentityService.Identity identity =
                service.resolve(
                        null,
                        request
                );

        assertTrue(
                identity.viewerKey()
                        .startsWith("visitor:")
        );
        assertNotNull(identity.cookie());
    }
}