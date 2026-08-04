package com.example.ingestion.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ingestionOpenAPI() {

        return new OpenAPI()
                .info(new Info()
                        .title("Generic Data Ingestion Service")
                        .version("1.0")
                        .description("A configurable service for ingesting data from multiple external APIs and storing the data in MongoDB.")
                        .contact(new Contact()
                                .name("Rakshitha Bai V")));
    }
}