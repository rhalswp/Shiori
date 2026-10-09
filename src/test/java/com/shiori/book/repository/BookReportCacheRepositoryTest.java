package com.shiori.book.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static com.shiori.book.support.BookReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookReportCacheRepositoryTest {

    @Mock private StringRedisTemplate redisTemplate;
    @Mock private ValueOperations<String, String> values;
    private final ObjectMapper mapper = JsonMapper.builder().build();
    private BookReportCacheRepository repository;

    @BeforeEach
    void setUp() {
        repository = new BookReportCacheRepository(redisTemplate, mapper);
        when(redisTemplate.opsForValue()).thenReturn(values);
    }

    @Test
    void decodesReportAndPreservesOriginalJsonForCompareAndSet() {
        var report = reactionReport();
        String json = mapper.writeValueAsString(report);
        when(values.get("book:report:10")).thenReturn(json);
        var cached = repository.find(10L).orElseThrow();
        assertThat(cached.json()).isEqualTo(json);
        assertThat(cached.report()).isEqualTo(report);
    }

    @Test
    void ignoresMalformedAndNullCache() {
        when(values.get("book:report:10")).thenReturn("broken-json", "null");
        assertThat(repository.find(10L)).isEmpty();
        assertThat(repository.find(10L)).isEmpty();
    }

    @Test
    void doesNotReturnAnotherBooksReport() {
        when(values.get("book:report:99")).thenReturn(mapper.writeValueAsString(reactionReport()));
        assertThat(repository.find(99L)).isEmpty();
    }
}
