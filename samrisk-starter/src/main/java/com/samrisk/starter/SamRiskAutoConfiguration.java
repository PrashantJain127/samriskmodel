package com.samrisk.starter;

import java.time.Duration;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.web.client.RestTemplate;

@AutoConfiguration
@ConditionalOnProperty(name = "samrisk.enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(com.samrisk.config.SamRiskProperties.class)
@EntityScan("com.samrisk.data.model")
@EnableJpaRepositories("com.samrisk.data.dao")
@ComponentScan(basePackages = {"com.samrisk.data.lookup", "com.samrisk.service", "com.samrisk.web"})
public class SamRiskAutoConfiguration {

    @Bean
    public RestTemplate samriskMlRestTemplate(RestTemplateBuilder builder) {
        return builder
                .connectTimeout(Duration.ofMillis(3000))
                .readTimeout(Duration.ofMillis(3000))
                .build();
    }
}

