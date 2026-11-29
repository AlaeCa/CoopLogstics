package com.cooplogistic.chauffeur.mapper;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import com.cooplogistic.chauffeur.entity.Chauffeur;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class ChauffeurMapper {

    private final DisponibiliteMapper disponibiliteMapper;

    public Chauffeur toEntity(ChauffeurRequestDTO dto) {
        if (dto == null) {
            return null;
        }
        return Chauffeur.builder()
                .keycloakId(dto.getKeycloakId())
                .nom(dto.getNom())
                .telephone(dto.getTelephone())
                .numeroPermis(dto.getNumeroPermis())
                .statut(dto.getStatut())
                .build();
    }

    public ChauffeurResponseDTO toResponseDTO(Chauffeur entity) {
        if (entity == null) {
            return null;
        }
        return ChauffeurResponseDTO.builder()
                .id(entity.getId())
                .keycloakId(entity.getKeycloakId())
                .nom(entity.getNom())
                .telephone(entity.getTelephone())
                .numeroPermis(entity.getNumeroPermis())
                .statut(entity.getStatut())
                .build();
    }

    public ChauffeurDetailResponseDTO toDetailResponseDTO(Chauffeur entity) {
        return toDetailResponseDTO(entity, entity != null ? entity.getDisponibilites() : Collections.emptyList());
    }

    public ChauffeurDetailResponseDTO toDetailResponseDTO(Chauffeur entity, java.util.List<com.cooplogistic.chauffeur.entity.Disponibilite> disponibilites) {
        if (entity == null) {
            return null;
        }
        return ChauffeurDetailResponseDTO.builder()
                .id(entity.getId())
                .keycloakId(entity.getKeycloakId())
                .nom(entity.getNom())
                .telephone(entity.getTelephone())
                .numeroPermis(entity.getNumeroPermis())
                .statut(entity.getStatut())
                .disponibilites(disponibilites == null ? Collections.emptyList() :
                        disponibilites.stream()
                                .map(disponibiliteMapper::toResponseDTO)
                                .collect(Collectors.toList()))
                .build();
    }

    public void updateEntityFromDTO(ChauffeurRequestDTO dto, Chauffeur entity) {
        if (dto == null || entity == null) {
            return;
        }
        entity.setKeycloakId(dto.getKeycloakId());
        entity.setNom(dto.getNom());
        entity.setTelephone(dto.getTelephone());
        entity.setNumeroPermis(dto.getNumeroPermis());
        entity.setStatut(dto.getStatut());
    }
}
