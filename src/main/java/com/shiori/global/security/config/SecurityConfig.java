package com.shiori.global.security.config;

import com.shiori.global.security.handler.RestAccessDeniedHandler;
import com.shiori.global.security.handler.RestAuthenticationEntryPoint;
import com.shiori.global.security.jwt.JwtRoleConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.RegexRequestMatcher;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler,
            JwtRoleConverter jwtRoleConverter
    ) throws Exception {
        JwtAuthenticationConverter jwtAuthenticationConverter =
                new JwtAuthenticationConverter();

        jwtAuthenticationConverter.setJwtGrantedAuthoritiesConverter(
                jwtRoleConverter
        );

        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(
                                new RegexRequestMatcher(
                                        "^/api/v1/reviews/[0-9]+$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/reviews/[0-9]+/comments$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/books/[0-9]+$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/books/[0-9]+/report$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/books/[0-9]+/sentences$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/users/[0-9]+$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/users/[0-9]+/reviews$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/users/[0-9]+/sentences$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/users/[0-9]+/followers$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/users/[0-9]+/followers$",
                                        "GET"
                                ),
                                new RegexRequestMatcher(
                                        "^/api/v1/users/[0-9]+/followings$",
                                        "GET"
                                )
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/auth/email/send",
                                "/api/v1/auth/email/verify",
                                "/api/v1/auth/signup",
                                "/api/v1/auth/login",
                                "/api/v1/auth/reissue"
                        ).permitAll()
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/auth/nickname/check",
                                "/api/v1/meta/genres",
                                "/api/v1/meta/emotions",
                                "/api/v1/search/suggest",
                                "/api/v1/search",
                                "/api/v1/books",
                                "/api/v1/main/best-books",
                                "/api/v1/main/popular-reviews",
                                "/api/v1/main/curation",
                                "/api/v1/main/hero/common",
                                "/api/v1/main/recommended-books",
                                "/api/v1/main/sentences",
                                "/api/v1/reviews",
                                "/api/v1/hashtags/related"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories
                .createDelegatingPasswordEncoder();
    }
}
