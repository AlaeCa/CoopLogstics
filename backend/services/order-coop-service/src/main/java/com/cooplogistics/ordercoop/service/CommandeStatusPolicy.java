package com.cooplogistics.ordercoop.service;
import com.cooplogistics.ordercoop.dto.CommandeStatut;
import com.cooplogistics.ordercoop.exception.ApiException;
import org.springframework.stereotype.Component;
@Component
public class CommandeStatusPolicy {
    public void verify(String current, CommandeStatut target) {
        if (current.equals(target.name())) return; // Idempotent retry.
        boolean allowed = switch (current) {
            case "EN_ATTENTE" -> target == CommandeStatut.EN_COURS || target == CommandeStatut.ANNULEE;
            case "EN_COURS" -> target == CommandeStatut.LIVREE || target == CommandeStatut.ECHEC;
            default -> false;
        };
        if (!allowed) throw ApiException.conflict("Transition de statut interdite");
    }
}
