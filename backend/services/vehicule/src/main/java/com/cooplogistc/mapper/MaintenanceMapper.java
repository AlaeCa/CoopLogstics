package com.cooplogistc.mapper;

import com.cooplogistc.dto.MaintenanceRequestDTO;
import com.cooplogistc.dto.MaintenanceResponseDTO;
import com.cooplogistc.entity.Maintenance;
import com.cooplogistc.entity.Vehicule;
import org.springframework.stereotype.Component;

@Component
public class MaintenanceMapper {

    public Maintenance toEntity(MaintenanceRequestDTO dto, Vehicule vehicule) {
        if (dto == null) {
            return null;
        }
        return Maintenance.builder()
                .vehicule(vehicule)
                .type(dto.getType())
                .dateDebut(dto.getDateDebut())
                .dateFin(dto.getDateFin())
                .statut(dto.getStatut())
                .build();
    }

    public MaintenanceResponseDTO toDTO(Maintenance entity) {
        if (entity == null) {
            return null;
        }
        return MaintenanceResponseDTO.builder()
                .id(entity.getId())
                .vehiculeId(entity.getVehicule() != null ? entity.getVehicule().getId() : null)
                .vehiculeImmatriculation(entity.getVehicule() != null ? entity.getVehicule().getImmatriculation() : null)
                .type(entity.getType())
                .dateDebut(entity.getDateDebut())
                .dateFin(entity.getDateFin())
                .statut(entity.getStatut())
                .build();
    }

    public void updateEntityFromDTO(MaintenanceRequestDTO dto, Maintenance entity, Vehicule vehicule) {
        if (dto == null || entity == null) {
            return;
        }
        if (vehicule != null) {
            entity.setVehicule(vehicule);
        }
        entity.setType(dto.getType());
        entity.setDateDebut(dto.getDateDebut());
        entity.setDateFin(dto.getDateFin());
        entity.setStatut(dto.getStatut());
    }
}
