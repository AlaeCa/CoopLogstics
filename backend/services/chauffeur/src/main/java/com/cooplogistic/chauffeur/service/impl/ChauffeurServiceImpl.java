package com.cooplogistic.chauffeur.service.impl;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import com.cooplogistic.chauffeur.entity.Chauffeur;
import com.cooplogistic.chauffeur.exception.DuplicateResourceException;
import com.cooplogistic.chauffeur.exception.ResourceNotFoundException;
import com.cooplogistic.chauffeur.mapper.ChauffeurMapper;
import com.cooplogistic.chauffeur.repository.ChauffeurRepository;
import com.cooplogistic.chauffeur.service.ChauffeurService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ChauffeurServiceImpl implements ChauffeurService {

    private final ChauffeurRepository chauffeurRepository;
    private final com.cooplogistic.chauffeur.repository.DisponibiliteRepository disponibiliteRepository;
    private final ChauffeurMapper chauffeurMapper;

    @Override
    public ChauffeurResponseDTO createChauffeur(ChauffeurRequestDTO dto) {
        log.info("Création d'un nouveau chauffeur avec keycloakId: {}", dto.getKeycloakId());

        if (chauffeurRepository.existsByKeycloakId(dto.getKeycloakId())) {
            throw new DuplicateResourceException("Un chauffeur existe déjà avec le Keycloak ID: " + dto.getKeycloakId());
        }

        if (chauffeurRepository.existsByNumeroPermis(dto.getNumeroPermis())) {
            throw new DuplicateResourceException("Un chauffeur existe déjà avec le numéro de permis: " + dto.getNumeroPermis());
        }

        Chauffeur chauffeur = chauffeurMapper.toEntity(dto);
        Chauffeur savedChauffeur = chauffeurRepository.save(chauffeur);
        log.info("Chauffeur créé avec succès avec ID: {}", savedChauffeur.getId());

        return chauffeurMapper.toResponseDTO(savedChauffeur);
    }

    @Override
    @Transactional(readOnly = true)
    public ChauffeurDetailResponseDTO getChauffeurById(Long id) {
        log.info("Recherche du chauffeur avec l'ID: {}", id);
        Chauffeur chauffeur = chauffeurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chauffeur introuvable avec l'ID: " + id));
        var disponibilites = disponibiliteRepository.findByChauffeurId(id);
        return chauffeurMapper.toDetailResponseDTO(chauffeur, disponibilites);
    }

    @Override
    @Transactional(readOnly = true)
    public ChauffeurDetailResponseDTO getChauffeurByKeycloakId(String keycloakId) {
        log.info("Recherche du chauffeur avec Keycloak ID: {}", keycloakId);
        Chauffeur chauffeur = chauffeurRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException("Chauffeur introuvable avec le Keycloak ID: " + keycloakId));
        var disponibilites = disponibiliteRepository.findByChauffeurId(chauffeur.getId());
        return chauffeurMapper.toDetailResponseDTO(chauffeur, disponibilites);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChauffeurResponseDTO> getAllChauffeurs(Pageable pageable) {
        log.info("Récupération paginée des chauffeurs : page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());
        return chauffeurRepository.findAll(pageable)
                .map(chauffeurMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChauffeurResponseDTO> getAllChauffeurs() {
        log.info("Récupération de la liste de tous les chauffeurs");
        return chauffeurRepository.findAll().stream()
                .map(chauffeurMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public ChauffeurResponseDTO updateChauffeur(Long id, ChauffeurRequestDTO dto) {
        log.info("Mise à jour du chauffeur avec l'ID: {}", id);

        Chauffeur existingChauffeur = chauffeurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chauffeur introuvable avec l'ID: " + id));

        if (!existingChauffeur.getKeycloakId().equals(dto.getKeycloakId())
                && chauffeurRepository.existsByKeycloakId(dto.getKeycloakId())) {
            throw new DuplicateResourceException("Un autre chauffeur utilise déjà le Keycloak ID: " + dto.getKeycloakId());
        }

        if (!existingChauffeur.getNumeroPermis().equals(dto.getNumeroPermis())
                && chauffeurRepository.existsByNumeroPermis(dto.getNumeroPermis())) {
            throw new DuplicateResourceException("Un autre chauffeur utilise déjà le numéro de permis: " + dto.getNumeroPermis());
        }

        chauffeurMapper.updateEntityFromDTO(dto, existingChauffeur);
        Chauffeur updatedChauffeur = chauffeurRepository.save(existingChauffeur);
        log.info("Chauffeur mis à jour avec succès : {}", updatedChauffeur.getId());

        return chauffeurMapper.toResponseDTO(updatedChauffeur);
    }

    @Override
    public void deleteChauffeur(Long id) {
        log.info("Suppression du chauffeur avec l'ID: {}", id);
        Chauffeur chauffeur = chauffeurRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Chauffeur introuvable avec l'ID: " + id));
        chauffeurRepository.delete(chauffeur);
        log.info("Chauffeur supprimé avec succès avec ID: {}", id);
    }
}
