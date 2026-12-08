package com.cooplogistics.ordercoop.security;
import com.cooplogistics.ordercoop.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class CooperativeAuthorizationService {
    public String subject(){return current().keycloakId();}
    private final CooperativePrincipalResolver principals;
    public CooperativeAuthorizationService(CooperativePrincipalResolver principals) { this.principals=principals; }
    private CurrentMember current() { return principals.resolve(SecurityContextHolder.getContext().getAuthentication()); }
    @Transactional(readOnly=true)
    public Long requireCooperative(Long requested) {
        CurrentMember member=current();
        if (member.isMachine()) {
            if (member.cooperativeId()==null || (requested!=null && !member.cooperativeId().equals(requested)))
                throw new ApiException(HttpStatus.FORBIDDEN,"Cooperative cible hors perimetre technique");
            return member.cooperativeId();
        }
        if (member.hasRole("PLATEFORME_ADMIN")) {
            if (requested==null || requested<=0) throw new ApiException(HttpStatus.BAD_REQUEST,"Cooperative cible obligatoire");
            return requested;
        }
        if (member.cooperativeId()==null) throw new ApiException(HttpStatus.FORBIDDEN,"Aucune cooperative rattachee");
        if (requested!=null && !member.cooperativeId().equals(requested))
            throw new ApiException(HttpStatus.FORBIDDEN,"Acces a une autre cooperative interdit");
        return member.cooperativeId();
    }
    @Transactional(readOnly=true)
    public void requireRole(String... allowed) {
        CurrentMember member=current();
        for (String role:allowed) if (member.hasRole(role) || member.hasRole("PLATEFORME_ADMIN")) return;
        throw new ApiException(HttpStatus.FORBIDDEN,"Role insuffisant");
    }
    @Transactional(readOnly=true)
    public void requireMemberOrMachine(Long cooperativeId) {
        CurrentMember member=current();
        if (member.isMachine()) { requireCooperative(cooperativeId); return; }
        if (member.hasRole("PLATEFORME_ADMIN")) { if (cooperativeId==null || cooperativeId<=0) throw new ApiException(HttpStatus.BAD_REQUEST,"Cooperative cible obligatoire"); return; }
        if (member.cooperativeId()==null || !member.cooperativeId().equals(cooperativeId))
            throw new ApiException(HttpStatus.FORBIDDEN,"Acces a une autre cooperative interdit");
    }
    @Transactional(readOnly=true)
    public boolean isMachine() { return current().isMachine(); }
    @Transactional(readOnly=true)
    public boolean isPlatformAdmin() { return current().hasRole("PLATEFORME_ADMIN"); }
    @Transactional(readOnly=true)
    public void requireOwnCooperativeAdministration(Long cooperativeId) {
        CurrentMember member=current();
        if (member.hasRole("PLATEFORME_ADMIN")) return;
        if (!member.hasRole("ADMIN_COOP") || member.cooperativeId()==null || !member.cooperativeId().equals(cooperativeId))
            throw new ApiException(HttpStatus.FORBIDDEN,"Administration de cette cooperative requise");
    }
    public boolean isAuthenticated() {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        return auth instanceof org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken && auth.isAuthenticated();
    }
}
