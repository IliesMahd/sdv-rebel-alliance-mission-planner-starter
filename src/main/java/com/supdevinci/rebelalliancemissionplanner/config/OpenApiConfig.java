package com.supdevinci.rebelalliancemissionplanner.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

// Informations générales de la documentation OpenAPI.
// Doc JSON : /v3/api-docs ; interface Swagger : /swagger-ui.html
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openApi() {
        return new OpenAPI().info(new Info()
                .title("Rebel Alliance Mission Planner")
                .description("API de préparation des missions de l'Alliance rebelle : catalogue (vaisseaux, planètes, personnages) et missions.")
                .version("v1"));
    }
}
