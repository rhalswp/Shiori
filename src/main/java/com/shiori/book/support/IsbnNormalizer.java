package com.shiori.book.support;

public final class IsbnNormalizer {

    private IsbnNormalizer() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "ISBN을 입력해 주세요."
            );
        }

        String isbn = value.replaceAll("[\\s-]", "");

        if (!isbn.matches("97[89]\\d{10}")) {
            throw new IllegalArgumentException(
                    "ISBN은 978 또는 979로 시작하는 숫자 13자리여야 합니다."
            );
        }

        int sum = 0;

        for (int index = 0; index < 12; index++) {
            int digit = isbn.charAt(index) - '0';
            int weight = index % 2 == 0 ? 1 : 3;
            sum += digit * weight;
        }

        int expectedCheckDigit = (10 - sum % 10) % 10;
        int actualCheckDigit = isbn.charAt(12) - '0';

        if (actualCheckDigit != expectedCheckDigit) {
            throw new IllegalArgumentException(
                    "ISBN 체크섬이 올바르지 않습니다."
            );
        }

        return isbn;
    }
}