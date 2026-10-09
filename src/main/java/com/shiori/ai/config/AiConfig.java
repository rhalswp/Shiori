package com.shiori.ai.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import java.time.Clock;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({
        AiReviewProperties.class,
        GeminiProperties.class,
        GeminiQuotaProperties.class
})
public class AiConfig {

    @Bean
    public Clock geminiQuotaClock() {
        return Clock.systemUTC();
    }

    @Bean
    public RestClient geminiRestClient() {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();

        JdkClientHttpRequestFactory requestFactory =
                new JdkClientHttpRequestFactory(httpClient);

        requestFactory.setReadTimeout(
                Duration.ofSeconds(60)
        );

        return RestClient.builder()
                .baseUrl(
                        "https://generativelanguage.googleapis.com"
                )
                .requestFactory(requestFactory)
                .build();
    }
}
