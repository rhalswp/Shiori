package com.shiori.ai.support;

import com.shiori.ai.config.AiReviewProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@RequiredArgsConstructor
public class AiReviewRateLimiter {

    private final AiReviewProperties properties;

    private boolean started;
    private long lastRequestAt;

    public synchronized void awaitPermit() {
        int requestsPerMinute = properties.requestsPerMinute();

        if (requestsPerMinute <= 0) {
            throw new IllegalStateException(
                    "분당 AI 요청 수는 1 이상이어야 합니다."
            );
        }

        long minuteNanos = Duration.ofMinutes(1).toNanos();
        long intervalNanos =
                (minuteNanos + requestsPerMinute - 1L)
                        / requestsPerMinute;

        if (started) {
            long remaining = intervalNanos
                    - (System.nanoTime() - lastRequestAt);

            while (remaining > 0) {
                try {
                    Thread.sleep(Duration.ofNanos(remaining));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "AI 요청 대기가 중단되었습니다."
                    );
                }

                remaining = intervalNanos
                        - (System.nanoTime() - lastRequestAt);
            }
        }

        lastRequestAt = System.nanoTime();
        started = true;
    }
}