package com.projectgreen.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI projectGreenOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Project Green API")
                        .version("1.0.0")
                        .description("Location-based land information platform for Karnataka. "
                                + "Connects geotagged photographs → GPS coordinates → "
                                + "GIS parcel identification → government land records.")
                        .contact(new Contact()
                                .name("Project Green Team")
                                .email("team@projectgreen.com")))
                .addSecurityItem(new SecurityRequirement().addList("Bearer Authentication"))
                .components(new Components()
                        .addSecuritySchemes("Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Enter your JWT token")));
    }
}
