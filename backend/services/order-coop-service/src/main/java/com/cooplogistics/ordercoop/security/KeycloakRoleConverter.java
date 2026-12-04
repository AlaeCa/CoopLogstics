package com.cooplogistics.ordercoop.security;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.stereotype.Component;
import java.util.*;
@Component
public class KeycloakRoleConverter implements Converter<Jwt,Collection<GrantedAuthority>> {
    private static final Set<String> ALLOWED=Set.of("MEMBRE_COOP","ADMIN_COOP","SERVICE_TECHNIQUE","PLATEFORME_ADMIN");
    private final JwtGrantedAuthoritiesConverter scopes=new JwtGrantedAuthoritiesConverter();
    @Override public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<GrantedAuthority> result=new HashSet<>();
        Collection<GrantedAuthority> scopeAuthorities=scopes.convert(jwt);
        if (scopeAuthorities!=null) result.addAll(scopeAuthorities);
        Object access=jwt.getClaims().get("realm_access");
        if(access instanceof Map<?,?> map && map.get("roles") instanceof Collection<?> roles)
            roles.stream().filter(String.class::isInstance).map(String.class::cast).filter(ALLOWED::contains)
                    .map(role -> new SimpleGrantedAuthority("ROLE_"+role)).forEach(result::add);
        Object resource=jwt.getClaims().get("resource_access");
        if(resource instanceof Map<?,?> clients) {
            for (Object clientValue : clients.values()) {
                if (!(clientValue instanceof Map<?,?> client)) continue;
                Object clientRoles=client.get("roles");
                if (!(clientRoles instanceof Collection<?> values)) continue;
                for (Object value : values) {
                    if (value instanceof String role && ALLOWED.contains(role)) result.add(new SimpleGrantedAuthority("ROLE_"+role));
                }
            }
        }
        return Set.copyOf(result);
    }
}
