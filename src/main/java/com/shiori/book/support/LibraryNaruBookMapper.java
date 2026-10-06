package com.shiori.book.support;

import com.shiori.book.dto.BookImportData;
import com.shiori.book.dto.response.LibraryNaruBookResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.net.URI;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;

@Component
public class LibraryNaruBookMapper {

    private static final DateTimeFormatter COMPACT_DATE =
            DateTimeFormatter.ofPattern("uuuuMMdd")
                    .withResolverStyle(ResolverStyle.STRICT);

    public BookImportData map(
            String requestedIsbn,
            LibraryNaruBookResponse source
    ) {
        if (source == null) {
            throw new IllegalArgumentException("도서 응답이 없습니다.");
        }

        String isbn = IsbnNormalizer.normalize(source.isbn());

        if (!isbn.equals(IsbnNormalizer.normalize(requestedIsbn))) {
            throw new IllegalArgumentException(
                    "요청한 ISBN과 응답 도서의 ISBN이 다릅니다."
            );
        }

        String title = requiredText(source.title(), "도서 제목", 500);
        String author = optionalText(normalizeAuthor(source.author()), "저자", 300);
        String publisher =
                optionalText(source.publisher(), "출판사", 200);
        String thumbnailUrl =
                requiredText(source.thumbnailUrl(), "도서 표지 URL", 500);

        validateThumbnailUrl(thumbnailUrl);

        return new BookImportData(
                isbn,
                title,
                author,
                publisher,
                thumbnailUrl,
                normalizeContents(source.contents()),
                parsePublishedDate(source.publishedDate()),
                resolveSubject(source.classification()),
                null
        );
    }

    public String normalizeAuthor(String value) {
        String text = stripToNull(value);
        if (text == null) {
            return null;
        }

        List<String> authors = new ArrayList<>();
        for (String block : HtmlUtils.htmlUnescape(text).split("[;；]")) {
            // 역할이 명시된 번역·사진·그림 담당만 제외하고, 불명확한 이름은 보존한다.
            if (block.strip().matches("^(옮긴이|역자|번역자|사진|그림)\\s*[:：].*")) {
                continue;
            }
            for (String part : block.split(",")) {
                String name = part.strip();
                if (isNonAuthor(name)) {
                    continue;
                }
                name = name.replaceFirst("^(지은이|저자|글쓴이|원작·각색)\\s*[:：]\\s*", "")
                        .replaceFirst("(?:\\s+지음|\\s+저|\\s*\\[지음\\]|\\s*\\(지음\\))\\s*$", "")
                        .replaceAll("\\s+", " ").strip();
                if (!name.isEmpty()) {
                    authors.add(name);
                }
            }
        }
        return stripToNull(String.join(", ", authors));
    }

    private boolean isNonAuthor(String value) {
        return value.matches("^(옮긴이|역자|번역자|사진|그림)\\s*[:：].*")
                || value.matches(".*(?:\\s+(?:옮김|번역|편역|그림)|\\s*\\[(?:옮김|번역|편역|그림)\\]|\\s*\\((?:옮김|번역|편역|그림)\\))\\s*[.。]?\\s*$");
    }

    public String normalizeContents(String value) {
        if (value == null) {
            return null;
        }

        // 엔티티를 태그 제거 후 해석하여 &lt;도서명&gt; 같은 본문을 보존한다.
        String text = value.replaceAll("(?is)<!--.*?-->", "")
                .replaceAll("(?is)<(script|style)\\b[^>]*>.*?</\\1\\s*>", "")
                .replaceAll("(?i)<br\\s*/?>|</?(?:p|div|li|ul|ol|h[1-6])\\b[^>]*>", "\n")
                .replaceAll("(?i)</?(?:b|strong|i|em|span|a|u|blockquote)\\b[^>]*>", "");
        text = HtmlUtils.htmlUnescape(text).replace('\u00a0', ' ')
                .replace("\r\n", "\n").replace('\r', '\n')
                .replaceAll("[\\t\\x0B\\f ]+", " ")
                .replaceAll(" *\\n *", "\n")
                .replaceAll("\\n{3,}", "\n\n");
        return stripToNull(text);
    }

    private String requiredText(
            String value,
            String fieldName,
            int maxLength
    ) {
        String text = optionalText(value, fieldName, maxLength);

        if (text == null) {
            throw new IllegalArgumentException(
                    fieldName + "이(가) 없습니다."
            );
        }

        return text;
    }

    private String optionalText(
            String value,
            String fieldName,
            int maxLength
    ) {
        String text = stripToNull(value);

        if (text != null
                && text.codePointCount(0, text.length()) > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + "은(는) "
                            + maxLength + "자를 초과할 수 없습니다."
            );
        }

        return text;
    }

    private String stripToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private void validateThumbnailUrl(String value) {
        URI uri;

        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "도서 표지 URL 형식이 올바르지 않습니다."
            );
        }

        if ((!"https".equalsIgnoreCase(uri.getScheme())
                && !"http".equalsIgnoreCase(uri.getScheme()))
                || uri.getHost() == null
                || uri.getUserInfo() != null) {
            throw new IllegalArgumentException(
                    "도서 표지 URL은 유효한 HTTP 또는 HTTPS 주소여야 합니다."
            );
        }
    }

    private LocalDate parsePublishedDate(String value) {
        String text = stripToNull(value);

        if (text == null) {
            return null;
        }

        try {
            if (text.matches("\\d{8}")) {
                return LocalDate.parse(text, COMPACT_DATE);
            }

            if (text.matches("\\d{4}-\\d{2}-\\d{2}")) {
                return LocalDate.parse(
                        text,
                        DateTimeFormatter.ISO_LOCAL_DATE
                );
            }
        } catch (DateTimeParseException exception) {
            return null;
        }

        return null;
    }

    private String resolveSubject(String value) {
        String text = stripToNull(value);

        if (text == null || !text.matches("\\d{3}(\\.\\d+)?")) {
            return null;
        }

        return text.substring(0, 1);
    }
}
