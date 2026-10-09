package com.shiori.main.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.ThreadPoolExecutor;

@Configuration(proxyBeanMethods = false)
@EnableAsync
public class RecommendationAsyncConfig {

    @Bean
    public ThreadPoolTaskExecutor recommendationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // 추천 작업이 한꺼번에 실행되지 않도록 작업 스레드 하나로 처리
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(20);
        executor.setThreadNamePrefix("recommendation-");

        // 대기열이 가득 차면 요청 스레드에서 대신 실행하지 않고 거절
        executor.setRejectedExecutionHandler(
                new ThreadPoolExecutor.AbortPolicy()
        );

        return executor;
    }

    @Bean
    public ThreadPoolTaskScheduler recommendationLockScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();

        // 추천 작업이 실행 중이어도 잠금 연장은 별도 스레드에서 처리
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("recommendation-lock-");
        scheduler.setRemoveOnCancelPolicy(true);

        return scheduler;
    }
}