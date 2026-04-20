package com.upc.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class ExecutorConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService downloadExecutor() {
        // 固定大小线程池：按你需要的线程数调整
        return Executors.newFixedThreadPool(4);
    }
}
