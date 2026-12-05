package com.cooplogistics.ordercoop.security;
import com.cooplogistics.ordercoop.entity.Utilisateur;
import java.util.Set;
public record CurrentMember(Long utilisateurId, Long cooperativeId, String keycloakId, Set<String> roles) {
    public boolean hasRole(String role) { return roles.contains(role); }
    public boolean isMachine() { return hasRole("SERVICE_TECHNIQUE"); }
    public static CurrentMember from(Utilisateur user, Set<String> roles) {
        return new CurrentMember(user.getId(), user.getCooperative()==null ? null : user.getCooperative().getId(), user.getKeycloakId(), Set.copyOf(roles));
    }
}
