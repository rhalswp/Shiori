package com.shiori.ai.client;

import com.shiori.ai.config.GeminiProperties;
import com.shiori.ai.dto.response.GeminiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import com.shiori.ai.service.GeminiQuotaService;
import com.shiori.ai.exception.GeminiQuotaExceededException;

import static org.mockito.Mockito.*;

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
    private GeminiQuotaService quotaService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
                .baseUrl("https://generativelanguage.googleapis.com");

        server = MockRestServiceServer.bindTo(builder).build();
        restClient = builder.build();
        quotaService = mock(GeminiQuotaService.class);
        client = new GeminiClient(
                restClient,
                properties(true, "test-key"),
                quotaService
        );
    }

    @Test
    void sendsPromptAndApiKeyAndReturnsResponse() {
        when(quotaService.tryAcquire("test-model"))
                .thenReturn(true);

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
                properties(false, "test-key"),
                quotaService
        );

        assertThrows(IllegalStateException.class,
                () -> client.generate("테스트 프롬프트"));

        server.verify();
    }

    @Test
    void rejectsMissingApiKeyWithoutRequest() {
        client = new GeminiClient(
                restClient,
                properties(true, ""),
                quotaService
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
        when(quotaService.tryAcquire("test-model"))
                .thenReturn(true);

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

    private GeminiProperties properties(
            boolean enabled,
            String apiKey
    ) {
        return new GeminiProperties(
                enabled,
                apiKey,
                "test-model"
        );
    }

    @Test
    void rejectsExceededQuotaWithoutRequest() {
        when(quotaService.tryAcquire("test-model"))
                .thenReturn(false);

        GeminiQuotaExceededException exception = assertThrows(
                GeminiQuotaExceededException.class,
                () -> client.generate("테스트 프롬프트")
        );

        assertThat(exception.getMessage())
                .isEqualTo("Gemini 공통 호출 한도에 도달했습니다.");

        verify(quotaService).tryAcquire("test-model");
        verifyNoMoreInteractions(quotaService);
        server.verify();
    }

    @Test
    void preventsRequestWhenQuotaCheckFails() {
        when(quotaService.tryAcquire("test-model"))
                .thenThrow(new IllegalStateException(
                        "Redis 연결에 실패했습니다."
                ));

        assertThrows(
                IllegalStateException.class,
                () -> client.generate("테스트 프롬프트")
        );

        verify(quotaService).tryAcquire("test-model");
        verifyNoMoreInteractions(quotaService);
        server.verify();
    }
}
