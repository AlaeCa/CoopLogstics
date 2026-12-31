package com.cooplogistics.gateway;

import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

@Configuration
class GatewaySecurity {
    static final String MEMBER="MEMBRE_COOP", ADMIN="ADMIN_COOP", PLATFORM="PLATEFORME_ADMIN", TECH="SERVICE_TECHNIQUE", DRIVER="CHAUFFEUR";
    @Bean
    ReactiveJwtDecoder decoder(@Value("${gateway.issuer}") String issuer,@Value("${gateway.audience}") String audience) {
        var decoder=NimbusReactiveJwtDecoder.withJwkSetUri(issuer.replaceAll("/$","")+"/protocol/openid-connect/certs").build();
        OAuth2TokenValidator<Jwt> claims=jwt -> jwt.getExpiresAt()!=null && jwt.getSubject()!=null && !jwt.getSubject().isBlank() && jwt.getAudience()!=null && jwt.getAudience().contains(audience)
            ? OAuth2TokenValidatorResult.success() : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(issuer),claims));
        return decoder;
    }

    @Bean
    SecurityWebFilterChain security(ServerHttpSecurity http,@Value("${gateway.cors-origins}") String origins) {
        var cors=new CorsConfiguration();
        cors.setAllowedOrigins(origins.isBlank()?List.of():Arrays.stream(origins.split(",")).map(String::trim).toList());
        cors.setAllowedMethods(List.of("GET","POST","PUT","PATCH","OPTIONS"));
        cors.setAllowedHeaders(List.of("Content-Type","Authorization","X-Correlation-ID"));
        cors.setExposedHeaders(List.of("X-Correlation-ID","Location","Retry-After"));
        var source=new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**",cors);
        return http.securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
            .csrf(ServerHttpSecurity.CsrfSpec::disable)
            .cors(c->c.configurationSource(source))
            .authorizeExchange(a->a
                .pathMatchers(HttpMethod.GET,"/actuator/health").permitAll()
                .pathMatchers(HttpMethod.POST,"/api/reclamations/{id}/justificatifs").hasAnyRole(MEMBER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.GET,"/api/reclamations/{id}/justificatifs","/api/reclamations/{id}/justificatifs/{piece}",
                    "/api/reclamations/{id}/decision","/api/factures/{id}/document","/api/factures/ventilation/{tourneeId}",
                    "/api/factures/synthese","/api/commandes/{id}/documents-livraison").hasAnyRole(MEMBER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.GET,"/api/commandes","/api/commandes/{id}","/api/commandes/{id}/simulation").hasAnyRole(MEMBER,ADMIN,PLATFORM,TECH)
                .pathMatchers(HttpMethod.GET,"/api/commandes/{id}/suivi","/api/cooperatives","/api/cooperatives/{id}","/api/reclamations","/api/reclamations/{id}","/api/factures","/api/factures/{id}").hasAnyRole(MEMBER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.GET,"/api/adresses","/api/adresses/{id}","/api/adresses/{id}/geocodage").hasAnyRole(ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.POST,"/api/imports/commandes","/api/commandes","/api/reclamations").hasAnyRole(MEMBER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.PUT,"/api/commandes/{id}/creneaux").hasAnyRole(MEMBER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.POST,"/api/cooperatives").hasRole(PLATFORM)
                .pathMatchers(HttpMethod.POST,"/api/adresses").hasAnyRole(ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.PUT,"/api/cooperatives/{id}").hasAnyRole(ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.PATCH,"/api/commandes/{id}/statut","/api/reclamations/{id}/statut").hasAnyRole(ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.GET,"/api/me").hasAnyRole(MEMBER,ADMIN)
                // Application mobile : delivery-service vérifie en plus que la ressource appartient au chauffeur
                .pathMatchers(HttpMethod.GET,"/deliveries","/deliveries/{id}","/deliveries/{id}/proofs","/deliveries/{id}/incidents",
                    "/tracking/tournees/{id}/positions","/tracking/tournees/{id}/positions/latest").hasAnyRole(DRIVER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.PATCH,"/deliveries/{id}/status").hasAnyRole(DRIVER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.POST,"/deliveries/{id}/proofs","/deliveries/{id}/incidents").hasAnyRole(DRIVER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.POST,"/tracking/tournees/{id}/positions").hasRole(DRIVER)
                .pathMatchers(HttpMethod.GET,"/notifications/me").hasAnyRole(DRIVER,MEMBER,ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.POST,"/deliveries").hasAnyRole(ADMIN,PLATFORM)
                .pathMatchers(HttpMethod.PATCH,"/deliveries/{id}/assignment").hasAnyRole(ADMIN,PLATFORM)
                .anyExchange().denyAll())
            .oauth2ResourceServer(o->o.jwt(j->j.jwtAuthenticationConverter(jwt->{
                Map<String,Object> realm=jwt.getClaimAsMap("realm_access");
                var roles=realm!=null && realm.get("roles") instanceof Collection<?> values ? values : List.of();
                var allowed=roles.contains(TECH)?Set.of(TECH):Set.of(MEMBER,ADMIN,PLATFORM,DRIVER);
                var authorities=allowed.stream().filter(roles::contains).map(r->new SimpleGrantedAuthority("ROLE_"+r)).toList();
                return Mono.just(new JwtAuthenticationToken(jwt,authorities));
            }))).build();
    }
}
