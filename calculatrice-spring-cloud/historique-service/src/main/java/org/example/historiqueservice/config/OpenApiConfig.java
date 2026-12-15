package org.example.historiqueservice.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .addServersItem(new Server()
                        .url("http://localhost:8888/historique-service")
                        .description("Via la passerelle"))
                .addServersItem(new Server()
                        .url("http://localhost:8082")
                        .description("Direct (historique-service)"));
    }
}