package com.shiori.book.external;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(NationalLibraryProperties.class)
public class NationalLibraryConfig {

    @Bean
    public RestClient nationalLibraryRestClient(
            NationalLibraryProperties properties
    ) {
        return RestClient.builder()
                .baseUrl(properties.baseUrl())
                .build();
    }
}