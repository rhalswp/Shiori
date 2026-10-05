package com.shiori.book.support;

import com.shiori.book.dto.BookImportManifest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class BookImportManifestReader {

    private final ObjectMapper objectMapper;
    private final Validator validator;

    public BookImportManifestReader(
            ObjectMapper objectMapper,
            Validator validator
    ) {
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    public BookImportManifest read(Path path) {
        if (path == null || !Files.isRegularFile(path)) {
            throw new IllegalArgumentException(
                    "도서 적재 목록 파일을 찾을 수 없습니다."
            );
        }

        BookImportManifest manifest;

        try (InputStream input = Files.newInputStream(path)) {
            manifest = objectMapper.readValue(
                    input,
                    BookImportManifest.class
            );
        } catch (JacksonException exception) {
            throw new IllegalArgumentException(
                    "도서 적재 목록의 JSON 형식이 올바르지 않습니다."
            );
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "도서 적재 목록 파일을 읽지 못했습니다."
            );
        }

        if (manifest == null) {
            throw new IllegalArgumentException(
                    "도서 적재 목록이 없습니다."
            );
        }

        Set<ConstraintViolation<BookImportManifest>> violations =
                validator.validate(manifest);

        if (!violations.isEmpty()) {
            String details = violations.stream()
                    .map(violation ->
                            violation.getPropertyPath()
                                    + ": "
                                    + violation.getMessage()
                    )
                    .sorted()
                    .collect(Collectors.joining(", "));

            throw new IllegalArgumentException(
                    "도서 적재 목록을 확인해 주세요. " + details
            );
        }

        return manifest;
    }
}