package com.shiori.search.service;

import java.text.Normalizer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class SearchSuffixes {

    private static final int MAX_KEYWORD_LENGTH = 50;

    private SearchSuffixes() {
    }

    public static List<String> from(String... values) {
        Set<String> suffixes = new LinkedHashSet<>();

        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }

            String normalized = Normalizer.normalize(
                    value,
                    Normalizer.Form.NFKC
            ).trim().toLowerCase(Locale.ROOT);

            int[] codePoints = normalized.codePoints().toArray();

            for (int start = 0; start < codePoints.length; start++) {
                int length = Math.min(
                        MAX_KEYWORD_LENGTH,
                        codePoints.length - start
                );

                suffixes.add(new String(codePoints, start, length));
            }
        }

        return List.copyOf(suffixes);
    }
}