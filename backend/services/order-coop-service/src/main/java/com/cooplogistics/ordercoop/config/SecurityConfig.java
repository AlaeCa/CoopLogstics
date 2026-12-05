package com.cooplogistics.ordercoop.config;
import com.cooplogistics.ordercoop.security.AudienceValidator;
import com.cooplogistics.ordercoop.security.KeycloakRoleConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import com.cooplogistics.ordercoop.security.CooperativeContextFilter;
import org.springframework.web.cors.*;
import java.util.*;

@Configuration @EnableWebSecurity @EnableMethodSecurity
public class SecurityConfig {
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, CooperativeContextFilter cooperativeContextFilter) throws Exception {
        return http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // API accepts bearer headers only; no browser cookies or ambient credentials.
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health").permitAll()
                        .requestMatchers("/v3/api-docs/**","/swagger-ui/**","/swagger-ui.html").hasAnyRole("MEMBRE_COOP","ADMIN_COOP","SERVICE_TECHNIQUE","PLATEFORME_ADMIN")
                        .requestMatchers("/actuator/**").denyAll()
                        .requestMatchers("/api/**").hasAnyRole("MEMBRE_COOP","ADMIN_COOP","SERVICE_TECHNIQUE","PLATEFORME_ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(token -> {
                    var converter=new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter();
                    converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter());
                    return converter.convert(token);
                })))
                .addFilterAfter(cooperativeContextFilter, BearerTokenAuthenticationFilter.class)
                .build();
    }
    @Bean FilterRegistrationBean<CooperativeContextFilter> cooperativeContextFilterRegistration(CooperativeContextFilter filter) {
        FilterRegistrationBean<CooperativeContextFilter> registration=new FilterRegistrationBean<>(filter);
        registration.setEnabled(false); // Run only after Spring Security has authenticated the bearer token.
        return registration;
    }
    @Bean JwtDecoder jwtDecoder(@Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuer,
                                @Value("${order-coop.security.audience:order-coop-api}") String audience) {
        String jwkSetUri=issuer.replaceAll("/$", "")+"/protocol/openid-connect/certs";
        NimbusJwtDecoder decoder=NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> defaults=JwtValidators.createDefaultWithIssuer(issuer);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(defaults,new AudienceValidator(audience)));
        return decoder;
    }
    @Bean CorsConfigurationSource corsConfigurationSource(Environment env,
            @Value("${order-coop.security.cors.allowed-origins:}") String origins) {
        if(Arrays.asList(env.getActiveProfiles()).contains("local-demo"))
            throw new IllegalStateException("Profile local-demo is forbidden: it disables authentication");
        CorsConfiguration c=new CorsConfiguration(); c.setAllowedOrigins(origins.isBlank()?List.of():Arrays.asList(origins.split(",")));
        c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization","Content-Type")); c.setExposedHeaders(List.of("Location")); c.setAllowCredentials(false); c.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source=new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/api/**",c); return source;
    }
}
