package com.cooplogistic.tournee.mapper;

import com.cooplogistic.tournee.dto.ArretRequestDTO;
import com.cooplogistic.tournee.dto.ArretResponseDTO;
import com.cooplogistic.tournee.entity.Arret;
import com.cooplogistic.tournee.entity.Tournee;
import org.springframework.stereotype.Component;

@Component
public class ArretMapper {

    public Arret toEntity(ArretRequestDTO dto, Tournee tournee) {
        if (dto == null) {
            return null;
        }
        return Arret.builder()
                .tournee(tournee)
                .ordre(dto.getOrdre())
                .type(dto.getType())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .heurePrevue(dto.getHeurePrevue())
                .heureReelle(dto.getHeureReelle())
                .build();
    }

    public ArretResponseDTO toDTO(Arret entity) {
        if (entity == null) {
            return null;
        }
        return ArretResponseDTO.builder()
                .id(entity.getId())
                .tourneeId(entity.getTournee() != null ? entity.getTournee().getId() : null)
                .ordre(entity.getOrdre())
                .type(entity.getType())
                .latitude(entity.getLatitude())
                .longitude(entity.getLongitude())
                .heurePrevue(entity.getHeurePrevue())
                .heureReelle(entity.getHeureReelle())
                .build();
    }
}
