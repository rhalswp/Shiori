package com.shiori.ai.client;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.dto.response.GeminiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiClientTest {

    private static final String URL =
            "https://generativelanguage.googleapis.com"
                    + "/v1beta/models/test-model:generateContent";

    private MockRestServiceServer server;
    private RestClient restClient;
    private GeminiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com");

        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
        client = new GeminiClient(
                restClient,
                properties(true, "test-key")
        );
    }

    @Test
    void sendsPromptAndApiKeyAndReturnsResponse() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(content().json("""
                        {
                          "contents": [{
                            "role": "user",
                            "parts": [{"text": "테스트 프롬프트"}]
                          }],
                          "generationConfig": {
                            "responseMimeType": "application/json"
                          }
                        }
                        """))
                .andRespond(withSuccess("""
                        {
                          "candidates": [{
                            "content": {
                              "parts": [{
                                "text": "{\\"status\\":\\"FAILED\\"}"
                              }]
                            },
                            "finishReason": "STOP"
                          }]
                        }
                        """, MediaType.APPLICATION_JSON));

        GeminiResponse response =
                client.generate("테스트 프롬프트");

        assertThat(response).isNotNull();
        assertThat(response.candidates().getFirst().finishReason())
                .isEqualTo("STOP");
        assertThat(response.candidates().getFirst()
                .content().parts().getFirst().text())
                .isEqualTo("{\"status\":\"FAILED\"}");

        server.verify();
    }

    @Test
    void rejectsDisabledFeatureWithoutRequest() {
        client = new GeminiClient(
                restClient,
                properties(false, "test-key")
        );

        assertThrows(IllegalStateException.class,
                () -> client.generate("테스트 프롬프트"));

        server.verify();
    }

    @Test
    void rejectsMissingApiKeyWithoutRequest() {
        client = new GeminiClient(
                restClient,
                properties(true, "")
        );

        assertThrows(IllegalStateException.class,
                () -> client.generate("테스트 프롬프트"));

        server.verify();
    }

    @Test
    void rejectsBlankPromptWithoutRequest() {
        assertThrows(IllegalArgumentException.class,
                () -> client.generate(" "));

        server.verify();
    }

    @Test
    void propagatesRateLimitErrorToCaller() {
        server.expect(requestTo(URL))
                .andRespond(withStatus(
                        HttpStatus.TOO_MANY_REQUESTS
                ));

        RestClientResponseException exception = assertThrows(
                RestClientResponseException.class,
                () -> client.generate("테스트 프롬프트")
        );

        assertThat(exception.getStatusCode())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);

        server.verify();
    }

    private AiReviewProperties properties(
            boolean enabled,
            String apiKey
    ) {
        return new AiReviewProperties(
                enabled,
                1L,
                apiKey,
                "test-model",
                1,
                3,
                1
        );
    }
}
