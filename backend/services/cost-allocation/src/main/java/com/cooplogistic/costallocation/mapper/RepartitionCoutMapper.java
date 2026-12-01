package com.cooplogistic.costallocation.mapper;

import com.cooplogistic.costallocation.dto.RepartitionCoutResponseDTO;
import com.cooplogistic.costallocation.entity.RepartitionCout;
import org.springframework.stereotype.Component;

@Component
public class RepartitionCoutMapper {

    public RepartitionCoutResponseDTO toDTO(RepartitionCout entity) {
        if (entity == null) {
            return null;
        }
        return RepartitionCoutResponseDTO.builder()
                .id(entity.getId())
                .tourneeId(entity.getTourneeId())
                .cooperativeId(entity.getCooperativeId())
                .montant(entity.getMontant())
                .pourcentage(entity.getPourcentage())
                .methode(entity.getMethode())
                .coutTotalTournee(entity.getCoutTotalTournee())
                .dateCalcul(entity.getDateCalcul())
                .build();
    }
}
