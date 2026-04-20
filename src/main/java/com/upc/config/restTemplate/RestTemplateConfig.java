package com.upc.config.restTemplate;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;
import com.upc.config.restTemplate.RestTemplateRequestInterceptor;

import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    @Autowired
    private RestTemplateRequestInterceptor restTemplateRequestInterceptor;

    @Value("${baseurl}")
    private String baseurl;

    @Bean
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .rootUri(baseurl) // 设置基础URL
                .setConnectTimeout(Duration.ofSeconds(3)) // 连接超时 3 秒
                .setReadTimeout(Duration.ofSeconds(8))   // 读取超时 8 秒
                .interceptors(restTemplateRequestInterceptor)
                .build();
    }
}