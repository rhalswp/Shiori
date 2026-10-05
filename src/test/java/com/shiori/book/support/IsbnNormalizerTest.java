package com.shiori.book.support;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IsbnNormalizerTest {

    @Test
    void acceptsValidIsbn13() {
        assertEquals(
                "9788937460449",
                IsbnNormalizer.normalize("9788937460449")
        );
    }

    @Test
    void removesHyphensAndWhitespace() {
        assertEquals(
                "9788937460449",
                IsbnNormalizer.normalize(" 978-89-374-6044-9 ")
        );
    }

    @Test
    void rejectsMissingIsbn() {
        assertThrows(
                IllegalArgumentException.class,
                () -> IsbnNormalizer.normalize(null)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> IsbnNormalizer.normalize(" ")
        );
    }

    @Test
    void rejectsInvalidLength() {
        assertThrows(
                IllegalArgumentException.class,
                () -> IsbnNormalizer.normalize("978893746044")
        );
    }

    @Test
    void rejectsNonNumericCharacters() {
        assertThrows(
                IllegalArgumentException.class,
                () -> IsbnNormalizer.normalize("978893746044X")
        );
    }

    @Test
    void rejectsInvalidPrefix() {
        assertThrows(
                IllegalArgumentException.class,
                () -> IsbnNormalizer.normalize("9778937460440")
        );
    }

    @Test
    void rejectsInvalidCheckDigit() {
        assertThrows(
                IllegalArgumentException.class,
                () -> IsbnNormalizer.normalize("9788937460440")
        );
    }
}