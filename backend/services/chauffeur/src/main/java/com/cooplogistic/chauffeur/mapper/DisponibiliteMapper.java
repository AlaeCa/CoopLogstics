package com.cooplogistic.chauffeur.mapper;

import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import com.cooplogistic.chauffeur.entity.Chauffeur;
import com.cooplogistic.chauffeur.entity.Disponibilite;
import org.springframework.stereotype.Component;

@Component
public class DisponibiliteMapper {

    public Disponibilite toEntity(DisponibiliteRequestDTO dto, Chauffeur chauffeur) {
        if (dto == null) {
            return null;
        }
        return Disponibilite.builder()
                .chauffeur(chauffeur)
                .dateDebut(dto.getDateDebut())
                .dateFin(dto.getDateFin())
                .statut(dto.getStatut())
                .build();
    }

    public DisponibiliteResponseDTO toResponseDTO(Disponibilite entity) {
        if (entity == null) {
            return null;
        }
        return DisponibiliteResponseDTO.builder()
                .id(entity.getId())
                .chauffeurId(entity.getChauffeur() != null ? entity.getChauffeur().getId() : null)
                .dateDebut(entity.getDateDebut())
                .dateFin(entity.getDateFin())
                .statut(entity.getStatut())
                .build();
    }

    public void updateEntityFromDTO(DisponibiliteRequestDTO dto, Disponibilite entity, Chauffeur chauffeur) {
        if (dto == null || entity == null) {
            return;
        }
        if (chauffeur != null) {
            entity.setChauffeur(chauffeur);
        }
        entity.setDateDebut(dto.getDateDebut());
        entity.setDateFin(dto.getDateFin());
        entity.setStatut(dto.getStatut());
    }
}
