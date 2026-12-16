package com.example.mediacms.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mediaCmsOpenApi() {
        return new OpenAPI().info(new Info()
                .title("MediaCMS API")
                .description("""
                        Content management API for a multimedia media portal: articles, videos and podcasts \
                        (PostgreSQL + Flyway), comments with nested replies (MongoDB), view statistics, \
                        popularity rating and caching (Redis).""")
                .version("1.0.0"));
    }
}
