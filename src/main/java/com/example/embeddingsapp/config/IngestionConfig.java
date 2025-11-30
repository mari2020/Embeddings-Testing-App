package com.example.embeddingsapp.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
public class IngestionConfig {

    private static final Logger logger = LoggerFactory.getLogger(IngestionConfig.class);

    @Value("${ingestion.executor.core-pool-size:8}")
    private int corePoolSize;

    @Value("${ingestion.executor.max-pool-size:16}")
    private int maxPoolSize;

    @Value("${ingestion.executor.queue-capacity:100}")
    private int queueCapacity;

    @Bean(name = "ingestionExecutor")
    public Executor ingestionExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix("ingest-worker-");
        // Use CallerRunsPolicy so when the queue is full tasks are executed by the calling thread
        // instead of being rejected. This prevents TaskRejectedException during bursts
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        logger.info("Configured ingestionExecutor core={} max={} queue={}", corePoolSize, maxPoolSize, queueCapacity);
        return executor;
    }
}
