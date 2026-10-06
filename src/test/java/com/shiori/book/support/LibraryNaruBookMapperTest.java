package com.shiori.book.support;

import com.shiori.book.dto.BookImportData;
import com.shiori.book.dto.response.LibraryNaruBookResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class LibraryNaruBookMapperTest {

    private static final String ISBN = "9788937460449";

    private final LibraryNaruBookMapper mapper =
            new LibraryNaruBookMapper();

    @Test
    void mapsBookMetadataAndClassification() {
        BookImportData result = mapper.map(
                ISBN,
                book("2000-12-20", "853.4")
        );

        assertAll(
                () -> assertEquals(ISBN, result.isbn()),
                () -> assertEquals("데미안", result.title()),
                () -> assertEquals(
                        "헤르만 헤세",
                        result.author()
                ),
                () -> assertEquals("민음사", result.publisher()),
                () -> assertEquals(
                        "https://example.com/cover.jpg",
                        result.thumbnailUrl()
                ),
                () -> assertEquals("테스트 책소개", result.contents()),
                () -> assertEquals(
                        LocalDate.of(2000, 12, 20),
                        result.publishedAt()
                ),
                () -> assertEquals("8", result.subject()),
                () -> assertNull(result.toc())
        );
    }

    @Test
    void parsesCompactDate() {
        BookImportData result = mapper.map(
                ISBN,
                book("20001220", "853")
        );

        assertEquals(
                LocalDate.of(2000, 12, 20),
                result.publishedAt()
        );
    }

    @Test
    void leavesIncompleteOrInvalidDatesEmpty() {
        for (String date : new String[]{
                "2000", "2000-12", "20230229", "2023-02-29", "", null
        }) {
            BookImportData result =
                    mapper.map(ISBN, book(date, "853"));

            assertNull(result.publishedAt(), "입력 날짜: " + date);
        }
    }

    @Test
    void preservesZeroClassificationAndRejectsInvalidClassification() {
        assertEquals(
                "0",
                mapper.map(ISBN, book("2000", "000")).subject()
        );

        for (String classification : new String[]{
                "문학", "8", "853abc", "", null
        }) {
            assertNull(
                    mapper.map(
                            ISBN,
                            book("2000", classification)
                    ).subject()
            );
        }
    }

    @Test
    void convertsBlankOptionalFieldsToNull() {
        LibraryNaruBookResponse source = new LibraryNaruBookResponse(
                ISBN,
                "데미안",
                " ",
                null,
                "",
                "",
                " ",
                "https://example.com/cover.jpg"
        );

        BookImportData result = mapper.map(ISBN, source);

        assertAll(
                () -> assertNull(result.author()),
                () -> assertNull(result.publisher()),
                () -> assertNull(result.contents()),
                () -> assertNull(result.publishedAt()),
                () -> assertNull(result.subject())
        );
    }

    @Test
    void rejectsMissingBook() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(ISBN, null)
        );
    }

    @Test
    void rejectsDifferentIsbn() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(
                        "9788954646079",
                        book("2000", "853")
                )
        );
    }

    @Test
    void rejectsMissingTitleOrCover() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(
                        ISBN,
                        withTitleAndCover(" ", "https://example.com/cover.jpg")
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(
                        ISBN,
                        withTitleAndCover("데미안", " ")
                )
        );
    }

    @Test
    void rejectsInvalidCoverUrls() {
        for (String url : new String[]{
                "not a url",
                "/cover.jpg",
                "ftp://example.com/cover.jpg",
                "https://user:password@example.com/cover.jpg"
        }) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> mapper.map(
                            ISBN,
                            withTitleAndCover("데미안", url)
                    )
            );
        }
    }

    @Test
    void rejectsTitleExceedingMaximumLength() {
        assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(
                        ISBN,
                        withTitleAndCover(
                                "가".repeat(501),
                                "https://example.com/cover.jpg"
                        )
                )
        );
    }

    @Test
    void removesExplicitAuthorAndTranslatorRoles() {
        assertEquals("조너선 하이트", metadata("조너선 하이트 지음 ;이충호 옮김", null).author());
        assertEquals("데이비드 A. 싱클레어", metadata("데이비드 A. 싱클레어,이한음 옮김", null).author());
        assertEquals("프랑수아즈 사강", metadata("프랑수아즈 사강 [지음] ;김남주 옮김", null).author());
    }

    @Test
    void preservesCoauthorsOrganizationsAndAmbiguousNames() {
        assertEquals("김지음, 박작가", metadata("김지음, 박작가 지음", null).author());
        assertEquals("제인 오스틴, 전승희", metadata("지은이: 제인 오스틴 ;전승희", null).author());
        assertEquals("EBS다큐프라임 <자본주의> 제작팀", metadata("EBS다큐프라임 <자본주의> 제작팀", null).author());
    }

    @Test
    void excludesCommaSeparatedTranslatorAndPhotographer() {
        assertEquals("한스 로슬링", metadata("지은이: 한스 로슬링,옮긴이: 이창신", null).author());
        assertEquals("유시민", metadata("지은이: 유시민,사진: 한경혜", null).author());
        assertEquals("작가", metadata("작가 ;옮긴이: 번역자1,번역자2", null).author());
    }

    @Test
    void removesOriginalAdaptationLabelAndTranslationSuffixes() {
        assertEquals("유발 하라리", metadata("원작·각색: 유발 하라리 ;옮긴이: 김명주", null).author());
        assertEquals("리처드 파인만", metadata("리처드 파인만 지음;김희봉 옮김.", null).author());
        assertEquals("정약용", metadata("정약용 지음 ;다산연구회 편역", null).author());
        assertEquals("작가", metadata("작가 ;번역자 [옮김].", null).author());
    }

    @Test
    void preservesNamesContainingRoleWordsAndAlreadyNormalizedAuthors() {
        assertEquals("김사진, 박편역", metadata("김사진, 박편역", null).author());
        String author = metadata("지은이: 한스 로슬링,옮긴이: 이창신", null).author();
        assertEquals(author, metadata(author, null).author());
        assertNull(metadata("역자: 번역자", null).author());
    }

    @Test
    void cleansIntroductionMarkupWhilePreservingBookNamesAndParagraphs() {
        BookImportData result = metadata("작가", "<p> 첫&nbsp; 문단 &amp; &lt;이방인&gt; </p><p>다음<br/>줄 <b>강조</b></p><script>숨김</script>");
        assertEquals("첫 문단 & <이방인>\n\n다음\n줄 강조", result.contents());
    }

    @Test
    void leavesMissingOrEmptyIntroductionsNull() {
        assertNull(metadata("작가", null).contents());
        assertNull(metadata("작가", "<p>&nbsp;</p>").contents());
        assertEquals("소개 없음", metadata("작가", "소개 없음").contents());
    }

    @Test
    void excludesExplicitIllustratorWithoutRemovingAmbiguousNames() {
        assertEquals("이우신", metadata("이우신,타니구찌 타카시 그림", null).author());
        assertEquals("이우신", metadata("이우신 ;그림: 그림담당1,그림담당2", null).author());
        assertEquals("이우신", metadata("이우신 ;타니구찌 타카시 [그림].", null).author());
        assertEquals("김그림, 박작가", metadata("김그림, 박작가", null).author());
        assertEquals("제인 오스틴, 전승희", metadata("지은이: 제인 오스틴 ;전승희", null).author());
    }

    private BookImportData metadata(String author, String contents) {
        return mapper.map(ISBN, new LibraryNaruBookResponse(
                ISBN, "데미안", author, "민음사", "2000", "853",
                contents, "https://example.com/cover.jpg"
        ));
    }

    private LibraryNaruBookResponse book(
            String publishedDate,
            String classification
    ) {
        return new LibraryNaruBookResponse(
                ISBN,
                " 데미안 ",
                " 지은이: 헤르만 헤세 ;옮긴이: 전영애 ",
                " 민음사 ",
                publishedDate,
                classification,
                " 테스트 책소개 ",
                " https://example.com/cover.jpg "
        );
    }

    private LibraryNaruBookResponse withTitleAndCover(
            String title,
            String thumbnailUrl
    ) {
        return new LibraryNaruBookResponse(
                ISBN,
                title,
                "헤르만 헤세",
                "민음사",
                "2000",
                "853",
                "테스트 책소개",
                thumbnailUrl
        );
    }
}
