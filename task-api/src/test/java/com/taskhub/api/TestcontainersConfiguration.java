package com.taskhub.api;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> "jdbc:postgresql://localhost:5432/taskhub");
        registry.add("spring.datasource.username", () -> "taskhub");
        registry.add("spring.datasource.password", () -> "taskhub");
    }
}
