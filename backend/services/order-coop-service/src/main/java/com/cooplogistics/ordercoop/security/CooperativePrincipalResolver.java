package com.cooplogistics.ordercoop.security;
import com.cooplogistics.ordercoop.entity.Utilisateur;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.repository.UtilisateurRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.Set;
import java.util.stream.Collectors;
@Component
public class CooperativePrincipalResolver {
    private final UtilisateurRepository users;
    public CooperativePrincipalResolver(UtilisateurRepository users) { this.users=users; }
    @Transactional(readOnly=true)
    public CurrentMember resolve(Authentication authentication) {
        if (!(authentication instanceof JwtAuthenticationToken jwt) || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken)
            throw new ApiException(HttpStatus.UNAUTHORIZED,"Authentification JWT requise");
        String subject=jwt.getToken().getSubject();
        if (subject==null || subject.isBlank()) throw new ApiException(HttpStatus.UNAUTHORIZED,"Sujet JWT absent");
        Utilisateur user=users.findByKeycloakIdAndActifTrue(subject)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN,"Utilisateur absent, inactif ou non rattache"));
        Set<String> roles=authentication.getAuthorities().stream().map(a -> a.getAuthority())
                .filter(a -> a.startsWith("ROLE_")).map(a -> a.substring(5)).collect(Collectors.toUnmodifiableSet());
        return CurrentMember.from(user,roles);
    }
}
