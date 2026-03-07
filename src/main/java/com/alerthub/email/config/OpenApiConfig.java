package com.alerthub.email.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI emailMicroserviceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AlertHub Email Microservice")
                        .version("1.0.0")
                        .description("Email notification microservice for the AlertHub platform. "
                                + "Consumes email notification events from Kafka and sends emails via SMTP. "
                                + "Provides REST endpoints for manual test email sending and health monitoring."));
    }
}
