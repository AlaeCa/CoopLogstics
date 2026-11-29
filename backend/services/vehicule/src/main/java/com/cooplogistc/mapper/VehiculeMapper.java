package com.cooplogistc.mapper;

import com.cooplogistc.dto.VehiculeRequestDTO;
import com.cooplogistc.dto.VehiculeResponseDTO;
import com.cooplogistc.entity.Vehicule;
import org.springframework.stereotype.Component;

@Component
public class VehiculeMapper {

    public Vehicule toEntity(VehiculeRequestDTO dto) {
        if (dto == null) {
            return null;
        }
        return Vehicule.builder()
                .immatriculation(dto.getImmatriculation() != null ? dto.getImmatriculation().trim().toUpperCase() : null)
                .type(dto.getType())
                .capaciteKg(dto.getCapaciteKg())
                .capaciteM3(dto.getCapaciteM3())
                .statut(dto.getStatut())
                .consommation(dto.getConsommation())
                .build();
    }

    public VehiculeResponseDTO toDTO(Vehicule entity) {
        if (entity == null) {
            return null;
        }
        return VehiculeResponseDTO.builder()
                .id(entity.getId())
                .immatriculation(entity.getImmatriculation())
                .type(entity.getType())
                .capaciteKg(entity.getCapaciteKg())
                .capaciteM3(entity.getCapaciteM3())
                .statut(entity.getStatut())
                .consommation(entity.getConsommation())
                .build();
    }

    public void updateEntityFromDTO(VehiculeRequestDTO dto, Vehicule entity) {
        if (dto == null || entity == null) {
            return;
        }
        entity.setImmatriculation(dto.getImmatriculation() != null ? dto.getImmatriculation().trim().toUpperCase() : entity.getImmatriculation());
        entity.setType(dto.getType());
        entity.setCapaciteKg(dto.getCapaciteKg());
        entity.setCapaciteM3(dto.getCapaciteM3());
        entity.setStatut(dto.getStatut());
        entity.setConsommation(dto.getConsommation());
    }
}
