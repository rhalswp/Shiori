package com.shiori.book.support;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class BookViewClientIpResolver {

    private static final String FORWARDED_FOR =
            "X-Forwarded-For";

    private final Set<String> trustedProxies;

    public BookViewClientIpResolver(
            @Value(
                    "${shiori.book-view.trusted-proxies:"
                            + "127.0.0.1,::1}"
            )
            String trustedProxies
    ) {
        this.trustedProxies =
                Arrays.stream(
                                trustedProxies.split(",")
                        )
                        .map(String::trim)
                        .map(this::normalize)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toUnmodifiableSet());
    }

    public String resolve(
            HttpServletRequest request
    ) {
        String remoteAddress =
                normalize(request.getRemoteAddr());

        if (remoteAddress == null) {
            return "unknown";
        }

        if (!trustedProxies.contains(remoteAddress)) {
            return remoteAddress;
        }

        String forwardedFor =
                request.getHeader(FORWARDED_FOR);

        if (forwardedFor == null
                || forwardedFor.isBlank()) {
            return remoteAddress;
        }

        String[] addresses =
                forwardedFor.split(",");

        for (int index = addresses.length - 1;
             index >= 0;
             index--) {

            String candidate =
                    normalize(addresses[index].trim());

            if (candidate == null) {
                continue;
            }

            if (!trustedProxies.contains(candidate)) {
                return candidate;
            }
        }

        return remoteAddress;
    }

    private String normalize(
            String address
    ) {
        if (address == null || address.isBlank()) {
            return null;
        }

        try {
            return InetAddress.getByName(address)
                    .getHostAddress();
        } catch (UnknownHostException exception) {
            return null;
        }
    }
}