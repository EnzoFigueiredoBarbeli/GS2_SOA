package com.agrosat.gateway.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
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
                        .title("AgroSat Monitor — API Gateway")
                        .description("""
                                Ponto de entrada único da plataforma AgroSat Monitor.
                                
                                **Autenticação:** Todas as rotas exigem o header `X-API-Key`.
                                Use uma das chaves de demonstração:
                                - `agrosat-public-key-2026`
                                - `fiap-gs-demo-key`
                                
                                **Serviços internos:**
                                - `satellite-service` (porta 8081) — dados climáticos reais via Open-Meteo + NDVI
                                - `alert-service` (porta 8082) — análise de risco e geração de alertas
                                """)
                        .version("1.0.0")
                        .contact(new Contact().name("FIAP GS 2026").email("gs2026@fiap.com.br")))
                .components(new Components()
                        .addSecuritySchemes("ApiKeyAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.APIKEY)
                                        .in(SecurityScheme.In.HEADER)
                                        .name("X-API-Key")));
    }
}
