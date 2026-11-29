package com.cooplogistic.tournee.mapper;

import com.cooplogistic.tournee.client.dto.VehiculeDTO;
import com.cooplogistic.tournee.dto.TourneeDetailResponseDTO;
import com.cooplogistic.tournee.dto.TourneeRequestDTO;
import com.cooplogistic.tournee.dto.TourneeResponseDTO;
import com.cooplogistic.tournee.entity.Tournee;
import com.cooplogistic.tournee.enums.StatutTournee;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class TourneeMapper {

    private final ArretMapper arretMapper;
    private final TourneeCommandeMapper tourneeCommandeMapper;
    private final ValidationMutualisationMapper validationMutualisationMapper;

    public Tournee toEntity(TourneeRequestDTO dto) {
        if (dto == null) {
            return null;
        }
        return Tournee.builder()
                .reference(dto.getReference())
                .vehiculeId(dto.getVehiculeId())
                .affectationId(dto.getAffectationId())
                .dateDepart(dto.getDateDepart())
                .dateFin(dto.getDateFin())
                .statut(dto.getStatut() != null ? dto.getStatut() : StatutTournee.BROUILLON)
                .distanceTotale(dto.getDistanceTotale() != null ? dto.getDistanceTotale() : BigDecimal.ZERO)
                .coutTotal(dto.getCoutTotal() != null ? dto.getCoutTotal() : BigDecimal.ZERO)
                .build();
    }

    public TourneeResponseDTO toDTO(Tournee entity) {
        if (entity == null) {
            return null;
        }
        return TourneeResponseDTO.builder()
                .id(entity.getId())
                .reference(entity.getReference())
                .vehiculeId(entity.getVehiculeId())
                .affectationId(entity.getAffectationId())
                .dateDepart(entity.getDateDepart())
                .dateFin(entity.getDateFin())
                .statut(entity.getStatut())
                .distanceTotale(entity.getDistanceTotale())
                .coutTotal(entity.getCoutTotal())
                .build();
    }

    public TourneeDetailResponseDTO toDetailDTO(Tournee entity, BigDecimal poidsTotal, BigDecimal volumeTotal, VehiculeDTO vehicule) {
        if (entity == null) {
            return null;
        }
        return TourneeDetailResponseDTO.builder()
                .id(entity.getId())
                .reference(entity.getReference())
                .vehiculeId(entity.getVehiculeId())
                .affectationId(entity.getAffectationId())
                .dateDepart(entity.getDateDepart())
                .dateFin(entity.getDateFin())
                .statut(entity.getStatut())
                .distanceTotale(entity.getDistanceTotale())
                .coutTotal(entity.getCoutTotal())
                .poidsTotalCharge(poidsTotal != null ? poidsTotal : BigDecimal.ZERO)
                .volumeTotalCharge(volumeTotal != null ? volumeTotal : BigDecimal.ZERO)
                .arrets(entity.getArrets() != null ? entity.getArrets().stream()
                        .map(arretMapper::toDTO)
                        .collect(Collectors.toList()) : Collections.emptyList())
                .commandes(entity.getCommandes() != null ? entity.getCommandes().stream()
                        .map(tourneeCommandeMapper::toDTO)
                        .collect(Collectors.toList()) : Collections.emptyList())
                .validations(entity.getValidations() != null ? entity.getValidations().stream()
                        .map(validationMutualisationMapper::toDTO)
                        .collect(Collectors.toList()) : Collections.emptyList())
                .vehicule(vehicule)
                .build();
    }

    public void updateEntityFromDTO(TourneeRequestDTO dto, Tournee entity) {
        if (dto == null || entity == null) {
            return;
        }
        entity.setReference(dto.getReference());
        entity.setVehiculeId(dto.getVehiculeId());
        entity.setAffectationId(dto.getAffectationId());
        entity.setDateDepart(dto.getDateDepart());
        entity.setDateFin(dto.getDateFin());
        if (dto.getStatut() != null) {
            entity.setStatut(dto.getStatut());
        }
        if (dto.getDistanceTotale() != null) {
            entity.setDistanceTotale(dto.getDistanceTotale());
        }
        if (dto.getCoutTotal() != null) {
            entity.setCoutTotal(dto.getCoutTotal());
        }
    }
}
