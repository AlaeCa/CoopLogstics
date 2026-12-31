package com.cooplogistics.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) { SpringApplication.run(GatewayApplication.class,args); }

    @Bean
    org.springframework.cloud.gateway.config.HttpClientCustomizer disableTransportRetry() {
        return client -> client.disableRetry(true);
    }

    @Bean
    RouteLocator routes(RouteLocatorBuilder builder, @Value("${gateway.delivery-uri}") String delivery) {
        return builder.routes()
            .route("order", r -> r.path("/api/me","/api/cooperatives/**","/api/adresses/**","/api/commandes/**","/api/imports/commandes","/api/factures/**","/api/reclamations/**").uri("lb://order-coop-service"))
            .route("chauffeur", r -> r.path("/api/chauffeurs/**","/api/disponibilites/**").uri("lb://chauffeur-service"))
            .route("vehicule", r -> r.path("/api/vehicules/**","/api/affectations/**","/api/maintenances/**").uri("lb://vehicule"))
            .route("tournee", r -> r.path("/api/tournees/**","/api/validations-mutualisation/**").uri("lb://tournee"))
            .route("simulation", r -> r.path("/api/simulations/**").uri("lb://simulation-service"))
            .route("cost", r -> r.path("/api/repartitions-cout/**").uri("lb://cost-allocation"))
            .route("delivery", r -> r.path("/deliveries/**","/tracking/tournees/**","/notifications/me").uri(delivery))
            .build();
    }
}
