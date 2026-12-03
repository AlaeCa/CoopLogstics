package com.cooplogistics.ordercoop.config;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class OpenApiConfig {
    @Bean OpenAPI orderCoopOpenApi() {
        return new OpenAPI().info(new Info().title("CoopLogistics - Order & Coop").version("0.2.0")
                .description("Demonstration locale uniquement. Profil local-demo requis. Aucun JWT/RBAC. "
                        + "Les cooperativeId sont des filtres, pas une preuve d'autorisation. "
                        + "Dates ISO locales sans fuseau, conformes a V1. Pagination base zero, size 1..100."));
    }
}
