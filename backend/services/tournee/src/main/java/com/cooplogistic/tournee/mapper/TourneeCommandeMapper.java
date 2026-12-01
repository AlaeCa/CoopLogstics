package com.cooplogistic.tournee.mapper;

import com.cooplogistic.tournee.dto.TourneeCommandeRequestDTO;
import com.cooplogistic.tournee.dto.TourneeCommandeResponseDTO;
import com.cooplogistic.tournee.entity.Tournee;
import com.cooplogistic.tournee.entity.TourneeCommande;
import org.springframework.stereotype.Component;

@Component
public class TourneeCommandeMapper {

    public TourneeCommande toEntity(TourneeCommandeRequestDTO dto, Tournee tournee) {
        if (dto == null) {
            return null;
        }
        return TourneeCommande.builder()
                .tournee(tournee)
                .commandeId(dto.getCommandeId())
                .cooperativeId(dto.getCooperativeId())
                .poidsCharge(dto.getPoidsCharge())
                .volumeCharge(dto.getVolumeCharge())
                .build();
    }

    public TourneeCommandeResponseDTO toDTO(TourneeCommande entity) {
        if (entity == null) {
            return null;
        }
        return TourneeCommandeResponseDTO.builder()
                .id(entity.getId())
                .tourneeId(entity.getTournee() != null ? entity.getTournee().getId() : null)
                .commandeId(entity.getCommandeId())
                .cooperativeId(entity.getCooperativeId())
                .poidsCharge(entity.getPoidsCharge())
                .volumeCharge(entity.getVolumeCharge())
                .build();
    }
}
