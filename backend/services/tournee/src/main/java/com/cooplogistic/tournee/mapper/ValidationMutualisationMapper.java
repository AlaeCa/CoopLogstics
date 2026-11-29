package com.cooplogistic.tournee.mapper;

import com.cooplogistic.tournee.dto.ValidationMutualisationResponseDTO;
import com.cooplogistic.tournee.entity.ValidationMutualisation;
import org.springframework.stereotype.Component;

@Component
public class ValidationMutualisationMapper {

    public ValidationMutualisationResponseDTO toDTO(ValidationMutualisation entity) {
        if (entity == null) {
            return null;
        }
        return ValidationMutualisationResponseDTO.builder()
                .id(entity.getId())
                .tourneeId(entity.getTournee() != null ? entity.getTournee().getId() : null)
                .cooperativeId(entity.getCooperativeId())
                .statut(entity.getStatut())
                .dateValidation(entity.getDateValidation())
                .build();
    }
}
