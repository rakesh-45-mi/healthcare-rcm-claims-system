package com.healthcare.rcm.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient pythonAnalyzerRestClient(
            RestClient.Builder builder,
            @Value("${app.python-analyzer.base-url:http://127.0.0.1:8000}") String baseUrl,
            @Value("${app.python-analyzer.timeout-ms:5000}") int timeoutMs
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);

        return builder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }
}
