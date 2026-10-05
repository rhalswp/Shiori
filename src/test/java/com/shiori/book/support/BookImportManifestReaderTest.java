package com.shiori.book.support;

import com.shiori.book.dto.BookImportManifest;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class BookImportManifestReaderTest {

    @TempDir
    Path tempDir;

    private ValidatorFactory validatorFactory;
    private BookImportManifestReader reader;

    @BeforeEach
    void setUp() {
        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        reader = new BookImportManifestReader(
                JsonMapper.builder().build(),
                validatorFactory.getValidator()
        );
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void readsValidManifest() throws IOException {
        Path file = writeJson("""
                {
                  "version": 1,
                  "books": [
                    {
                      "isbn": "9788937460449",
                      "title": "테스트 도서"
                    }
                  ]
                }
                """);

        BookImportManifest result = reader.read(file);

        assertAll(
                () -> assertEquals(1, result.version()),
                () -> assertEquals(1, result.books().size()),
                () -> assertEquals(
                        "9788937460449",
                        result.books().getFirst().isbn()
                ),
                () -> assertEquals(
                        "테스트 도서",
                        result.books().getFirst().title()
                )
        );
    }

    @Test
    void rejectsMissingFile() {
        assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(tempDir.resolve("missing.json"))
        );
    }

    @Test
    void rejectsMalformedJson() throws IOException {
        Path file = writeJson("{ invalid json");

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(file)
        );
    }

    @Test
    void rejectsUnsupportedVersion() throws IOException {
        Path file = writeJson("""
                {
                  "version": 2,
                  "books": [
                    {
                      "isbn": "9788937460449",
                      "title": "테스트 도서"
                    }
                  ]
                }
                """);

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(file)
        );
    }

    @Test
    void rejectsEmptyBookList() throws IOException {
        Path file = writeJson("""
                {
                  "version": 1,
                  "books": []
                }
                """);

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(file)
        );
    }

    @Test
    void validatesFieldsInsideBookEntries() throws IOException {
        Path file = writeJson("""
                {
                  "version": 1,
                  "books": [
                    {
                      "isbn": " ",
                      "title": ""
                    }
                  ]
                }
                """);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(file)
        );

        assertTrue(exception.getMessage().contains("isbn"));
        assertTrue(exception.getMessage().contains("title"));
    }

    @Test
    void rejectsNullBookEntry() throws IOException {
        Path file = writeJson("""
                {
                  "version": 1,
                  "books": [null]
                }
                """);

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(file)
        );
    }

    @Test
    void rejectsNullManifest() throws IOException {
        Path file = writeJson("null");

        assertThrows(
                IllegalArgumentException.class,
                () -> reader.read(file)
        );
    }

    private Path writeJson(String json) throws IOException {
        Path file = tempDir.resolve("books.json");
        Files.writeString(file, json);
        return file;
    }
}