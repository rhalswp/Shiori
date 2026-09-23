package com.shiori.book.external;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class NationalLibraryClientTest {

    private MockRestServiceServer server;
    private NationalLibraryClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        server = MockRestServiceServer
                .bindTo(builder)
                .build();

        client = new NationalLibraryClient(
                builder
                        .baseUrl("https://library.example")
                        .build(),
                new NationalLibraryProperties(
                        "https://library.example",
                        "test-key"
                )
        );
    }

    @Test
    void searchesBooksByTitle() {
        server.expect(requestTo(
                "https://library.example/SearchApi.do"
                        + "?cert_key=test-key"
                        + "&result_style=json"
                        + "&page_no=1"
                        + "&page_size=10"
                        + "&title=%EB%8D%B0%EB%AF%B8%EC%95%88"
        )).andRespond(withSuccess(
                """
                {
                  "docs": [
                    {
                      "EA_ISBN": "9788954699914",
                      "TITLE": "데미안",
                      "AUTHOR": "헤르만 헤세",
                      "PUBLISHER": "민음사",
                      "TITLE_URL": "https://image.example/demian.jpg"
                    }
                  ]
                }
                """,
                MediaType.APPLICATION_JSON
        ));

        List<NationalLibraryBook> result =
                client.searchByTitle("데미안");

        assertEquals(1, result.size());
        assertEquals(
                "9788954699914",
                result.getFirst().isbn()
        );
        assertEquals(
                "데미안",
                result.getFirst().title()
        );
        assertEquals(
                "헤르만 헤세",
                result.getFirst().author()
        );

        server.verify();
    }

    @Test
    void rejectsMissingApiKey() {
        NationalLibraryClient noKeyClient =
                new NationalLibraryClient(
                        RestClient.create(
                                "https://library.example"
                        ),
                        new NationalLibraryProperties(
                                "https://library.example",
                                ""
                        )
                );

        assertThrows(
                IllegalStateException.class,
                () -> noKeyClient.searchByTitle("데미안")
        );
    }

    @Test
    void searchesBookByIsbn() {
        server.expect(requestTo(
                "https://library.example/SearchApi.do"
                        + "?cert_key=test-key"
                        + "&result_style=json"
                        + "&page_no=1"
                        + "&page_size=10"
                        + "&isbn=9788954699914"
        )).andRespond(withSuccess(
                """
                {
                  "docs": [
                    {
                      "EA_ISBN": "9788954699914",
                      "TITLE": "데미안",
                      "AUTHOR": "헤르만 헤세",
                      "PUBLISHER": "민음사",
                      "TITLE_URL": "https://image.example/demian.jpg",
                      "SUBJECT": "8"
                    }
                  ]
                }
                """,
                MediaType.APPLICATION_JSON
        ));

        List<NationalLibraryBook> result =
                client.searchByIsbn("9788954699914");

        assertEquals(1, result.size());
        assertEquals(
                "9788954699914",
                result.getFirst().isbn()
        );
        assertEquals(
                "8",
                result.getFirst().subject()
        );

        server.verify();
    }
}