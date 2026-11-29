package com.cooplogistc.mapper;

import com.cooplogistc.client.dto.ChauffeurDTO;
import com.cooplogistc.dto.AffectationVehiculeRequestDTO;
import com.cooplogistc.dto.AffectationVehiculeResponseDTO;
import com.cooplogistc.entity.AffectationVehicule;
import com.cooplogistc.entity.Vehicule;
import org.springframework.stereotype.Component;

@Component
public class AffectationVehiculeMapper {

    public AffectationVehicule toEntity(AffectationVehiculeRequestDTO dto, Vehicule vehicule) {
        if (dto == null) {
            return null;
        }
        return AffectationVehicule.builder()
                .vehicule(vehicule)
                .chauffeurId(dto.getChauffeurId())
                .dateDebut(dto.getDateDebut())
                .dateFin(dto.getDateFin())
                .statut(dto.getStatut())
                .build();
    }

    public AffectationVehiculeResponseDTO toDTO(AffectationVehicule entity) {
        return toDTO(entity, null);
    }

    public AffectationVehiculeResponseDTO toDTO(AffectationVehicule entity, ChauffeurDTO chauffeur) {
        if (entity == null) {
            return null;
        }
        return AffectationVehiculeResponseDTO.builder()
                .id(entity.getId())
                .vehiculeId(entity.getVehicule() != null ? entity.getVehicule().getId() : null)
                .vehiculeImmatriculation(entity.getVehicule() != null ? entity.getVehicule().getImmatriculation() : null)
                .chauffeurId(entity.getChauffeurId())
                .chauffeur(chauffeur)
                .dateDebut(entity.getDateDebut())
                .dateFin(entity.getDateFin())
                .statut(entity.getStatut())
                .build();
    }

    public void updateEntityFromDTO(AffectationVehiculeRequestDTO dto, AffectationVehicule entity, Vehicule vehicule) {
        if (dto == null || entity == null) {
            return;
        }
        if (vehicule != null) {
            entity.setVehicule(vehicule);
        }
        entity.setChauffeurId(dto.getChauffeurId());
        entity.setDateDebut(dto.getDateDebut());
        entity.setDateFin(dto.getDateFin());
        entity.setStatut(dto.getStatut());
    }
}
