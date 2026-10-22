package com.shiori.book.support;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookViewClientIpResolverTest {

    private BookViewClientIpResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new BookViewClientIpResolver(
                "127.0.0.1,::1"
        );
    }

    @Test
    void usesRemoteAddressForDirectRequest() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("198.51.100.10");

        assertEquals(
                "198.51.100.10",
                resolver.resolve(request)
        );
    }

    @Test
    void ignoresForwardedHeaderFromUntrustedAddress() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("198.51.100.10");
        request.addHeader(
                "X-Forwarded-For",
                "203.0.113.20"
        );

        assertEquals(
                "198.51.100.10",
                resolver.resolve(request)
        );
    }

    @Test
    void usesClientAddressFromTrustedProxy() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("127.0.0.1");
        request.addHeader(
                "X-Forwarded-For",
                "203.0.113.20"
        );

        assertEquals(
                "203.0.113.20",
                resolver.resolve(request)
        );
    }

    @Test
    void ignoresSpoofedLeftmostForwardedAddress() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("127.0.0.1");
        request.addHeader(
                "X-Forwarded-For",
                "192.0.2.50, 203.0.113.20"
        );

        assertEquals(
                "203.0.113.20",
                resolver.resolve(request)
        );
    }

    @Test
    void skipsTrustedProxyAddressesInForwardedChain() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("127.0.0.1");
        request.addHeader(
                "X-Forwarded-For",
                "203.0.113.20, 127.0.0.1"
        );

        assertEquals(
                "203.0.113.20",
                resolver.resolve(request)
        );
    }

    @Test
    void fallsBackToProxyAddressWithoutForwardedHeader() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("127.0.0.1");

        assertEquals(
                "127.0.0.1",
                resolver.resolve(request)
        );
    }
    @Test
    void rejectsHostnameInForwardedHeader() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("127.0.0.1");
        request.addHeader(
                "X-Forwarded-For",
                "localhost"
        );

        assertEquals(
                "127.0.0.1",
                resolver.resolve(request)
        );
    }

    @Test
    void rejectsInvalidIpv4Address() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("127.0.0.1");
        request.addHeader(
                "X-Forwarded-For",
                "999.10.20.30"
        );

        assertEquals(
                "127.0.0.1",
                resolver.resolve(request)
        );
    }

    @Test
    void acceptsIpv6ClientAddress() {
        MockHttpServletRequest request =
                new MockHttpServletRequest();

        request.setRemoteAddr("::1");
        request.addHeader(
                "X-Forwarded-For",
                "2001:db8::20"
        );

        assertEquals(
                "2001:db8:0:0:0:0:0:20",
                resolver.resolve(request)
        );
    }
}