package com.agrosat.satellite.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {

    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AgroSat — Satellite Service")
                        .description("Serviço responsável por coletar e fornecer dados satelitais de fazendas. " +
                                     "Integra com Open-Meteo API para dados climáticos reais e calcula NDVI " +
                                     "via modelo estatístico.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("FIAP GS 2026")
                                .email("gs2026@fiap.com.br")));
    }
}
