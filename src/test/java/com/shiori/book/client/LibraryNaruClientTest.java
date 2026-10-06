package com.shiori.book.client;

import com.shiori.book.config.LibraryNaruProperties;
import com.shiori.book.dto.response.LibraryNaruBookResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class LibraryNaruClientTest {

    private MockRestServiceServer server;

    private LibraryNaruClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://data4library.kr");

        server = MockRestServiceServer.bindTo(builder).build();
        client = new LibraryNaruClient(
                builder.build(),
                new LibraryNaruProperties("test-key")
        );
    }

    @Test
    void returnsBookWithMetadata() {
        server.expect(requestTo(
                        "https://data4library.kr/api/srchDtlList"
                                + "?authKey=test-key"
                                + "&isbn13=9788937460449"
                                + "&format=json"
                                + "&loaninfoYN=N"
                ))
                .andRespond(withSuccess("""
                        {
                          "response": {
                            "request": {"isbn13": "9788937460449"},
                            "detail": [{
                              "book": {
                                "isbn13": "9788937460449",
                                "bookname": "데미안",
                                "authors": "헤르만 헤세",
                                "publisher": "민음사",
                                "publication_date": "2000",
                                "class_no": "853",
                                "description": "테스트 책소개",
                                "bookImageURL": "https://example.com/cover.jpg",
                                "unused": "무시되는 값"
                              }
                            }]
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        LibraryNaruBookResponse book =
                client.findByIsbn("978-89-374-6044-9").orElseThrow();

        assertAll(
                () -> assertEquals("9788937460449", book.isbn()),
                () -> assertEquals("데미안", book.title()),
                () -> assertEquals("헤르만 헤세", book.author()),
                () -> assertEquals("민음사", book.publisher()),
                () -> assertEquals("2000", book.publishedDate()),
                () -> assertEquals("853", book.classification()),
                () -> assertEquals("테스트 책소개", book.contents()),
                () -> assertEquals(
                        "https://example.com/cover.jpg",
                        book.thumbnailUrl()
                )
        );

        server.verify();
    }

    @Test
    void returnsEmptyWhenNoBooksExist() {
        expectJson("""
                {"response": {"detail": []}}
                """);

        assertTrue(client.findByIsbn("9788937460449").isEmpty());

        server.verify();
    }

    @Test
    void excludesInvalidAndDifferentIsbns() {
        expectJson("""
                {
                  "response": {
                    "detail": [
                      null,
                      {"book": null},
                      {"book": {"isbn13": "invalid"}},
                      {"book": {"isbn13": "9788954646079"}}
                    ]
                  }
                }
                """);

        assertTrue(client.findByIsbn("9788937460449").isEmpty());

        server.verify();
    }

    @Test
    void rejectsInvalidIsbnBeforeRequest() {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.findByIsbn("invalid")
        );

        server.verify();
    }

    @Test
    void rejectsMissingApiKeyBeforeRequest() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer emptyKeyServer =
                MockRestServiceServer.bindTo(builder).build();

        LibraryNaruClient emptyKeyClient = new LibraryNaruClient(
                builder.build(),
                new LibraryNaruProperties("")
        );

        assertThrows(
                IllegalStateException.class,
                () -> emptyKeyClient.findByIsbn("9788937460449")
        );

        emptyKeyServer.verify();
    }

    @Test
    void rejectsMissingResponse() {
        expectJson("{}");

        assertThrows(
                IllegalStateException.class,
                () -> client.findByIsbn("9788937460449")
        );

        server.verify();
    }

    @Test
    void rejectsApiError() {
        expectJson("""
                {"response": {"error": "인증 오류"}}
                """);

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.findByIsbn("9788937460449")
        );

        assertEquals(
                "도서관 정보나루 API가 오류를 반환했습니다.",
                exception.getMessage()
        );

        server.verify();
    }

    @Test
    void rejectsMissingDetail() {
        expectJson("""
                {"response": {}}
                """);

        assertThrows(
                IllegalStateException.class,
                () -> client.findByIsbn("9788937460449")
        );

        server.verify();
    }

    @Test
    void hidesApiKeyWhenRequestFails() {
        server.expect(anything())
                .andRespond(withServerError());

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> client.findByIsbn("9788937460449")
        );

        assertFalse(exception.getMessage().contains("test-key"));
        assertNull(exception.getCause());

        server.verify();
    }

    @Test
    void reportsCallLimitWithoutExposingResponseText() {
        expectJson("""
                {"response": {
                  "errCode": "outOflimit",
                  "error": "private-test-key"
                }}
                """);

        LibraryNaruException exception = assertThrows(
                LibraryNaruException.class,
                () -> client.findByIsbn("9788937460449")
        );

        assertTrue(exception.getMessage().contains("호출 한도"));
        assertFalse(exception.getMessage().contains("private-test-key"));
        assertNull(exception.getCause());
        server.verify();
    }

    private void expectJson(String json) {
        server.expect(anything())
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }
}
