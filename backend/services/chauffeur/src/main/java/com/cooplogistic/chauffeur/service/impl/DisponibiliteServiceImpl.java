package com.cooplogistic.chauffeur.service.impl;

import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import com.cooplogistic.chauffeur.entity.Chauffeur;
import com.cooplogistic.chauffeur.entity.Disponibilite;
import com.cooplogistic.chauffeur.exception.DuplicateResourceException;
import com.cooplogistic.chauffeur.exception.InvalidDateRangeException;
import com.cooplogistic.chauffeur.exception.ResourceNotFoundException;
import com.cooplogistic.chauffeur.mapper.DisponibiliteMapper;
import com.cooplogistic.chauffeur.repository.ChauffeurRepository;
import com.cooplogistic.chauffeur.repository.DisponibiliteRepository;
import com.cooplogistic.chauffeur.service.DisponibiliteService;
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
public class DisponibiliteServiceImpl implements DisponibiliteService {

    private final DisponibiliteRepository disponibiliteRepository;
    private final ChauffeurRepository chauffeurRepository;
    private final DisponibiliteMapper disponibiliteMapper;

    @Override
    public DisponibiliteResponseDTO createDisponibilite(DisponibiliteRequestDTO dto) {
        log.info("Création d'une disponibilité pour le chauffeur ID: {}", dto.getChauffeurId());

        if (dto.getDateDebut().isAfter(dto.getDateFin()) || dto.getDateDebut().isEqual(dto.getDateFin())) {
            throw new InvalidDateRangeException("La date de début doit être strictement antérieure à la date de fin");
        }

        Chauffeur chauffeur = chauffeurRepository.findById(dto.getChauffeurId())
                .orElseThrow(() -> new ResourceNotFoundException("Chauffeur introuvable avec l'ID: " + dto.getChauffeurId()));

        List<Disponibilite> overlaps = disponibiliteRepository.findOverlappingDisponibilites(
                chauffeur.getId(), dto.getDateDebut(), dto.getDateFin());

        if (!overlaps.isEmpty()) {
            throw new DuplicateResourceException("Une disponibilité chevauche déjà cet intervalle de dates pour ce chauffeur");
        }

        Disponibilite disponibilite = disponibiliteMapper.toEntity(dto, chauffeur);
        chauffeur.addDisponibilite(disponibilite);
        Disponibilite savedDisponibilite = disponibiliteRepository.save(disponibilite);
        log.info("Disponibilité créée avec succès avec ID: {}", savedDisponibilite.getId());

        return disponibiliteMapper.toResponseDTO(savedDisponibilite);
    }

    @Override
    @Transactional(readOnly = true)
    public DisponibiliteResponseDTO getDisponibiliteById(Long id) {
        log.info("Recherche de la disponibilité avec l'ID: {}", id);
        Disponibilite disponibilite = disponibiliteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disponibilité introuvable avec l'ID: " + id));
        return disponibiliteMapper.toResponseDTO(disponibilite);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisponibiliteResponseDTO> getDisponibilitesByChauffeurId(Long chauffeurId) {
        log.info("Recherche des disponibilités pour le chauffeur ID: {}", chauffeurId);
        if (!chauffeurRepository.existsById(chauffeurId)) {
            throw new ResourceNotFoundException("Chauffeur introuvable avec l'ID: " + chauffeurId);
        }
        return disponibiliteRepository.findByChauffeurId(chauffeurId).stream()
                .map(disponibiliteMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DisponibiliteResponseDTO> getAllDisponibilites(Pageable pageable) {
        log.info("Récupération paginée des disponibilités : page={}, size={}", pageable.getPageNumber(), pageable.getPageSize());
        return disponibiliteRepository.findAll(pageable)
                .map(disponibiliteMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DisponibiliteResponseDTO> getAllDisponibilites() {
        log.info("Récupération de toutes les disponibilités");
        return disponibiliteRepository.findAll().stream()
                .map(disponibiliteMapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public DisponibiliteResponseDTO updateDisponibilite(Long id, DisponibiliteRequestDTO dto) {
        log.info("Mise à jour de la disponibilité avec l'ID: {}", id);

        if (dto.getDateDebut().isAfter(dto.getDateFin()) || dto.getDateDebut().isEqual(dto.getDateFin())) {
            throw new InvalidDateRangeException("La date de début doit être strictement antérieure à la date de fin");
        }

        Disponibilite existingDisponibilite = disponibiliteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disponibilité introuvable avec l'ID: " + id));

        Chauffeur chauffeur = chauffeurRepository.findById(dto.getChauffeurId())
                .orElseThrow(() -> new ResourceNotFoundException("Chauffeur introuvable avec l'ID: " + dto.getChauffeurId()));

        List<Disponibilite> overlaps = disponibiliteRepository.findOverlappingDisponibilitesExcludingId(
                chauffeur.getId(), id, dto.getDateDebut(), dto.getDateFin());

        if (!overlaps.isEmpty()) {
            throw new DuplicateResourceException("Une disponibilité chevauche déjà cet intervalle de dates pour ce chauffeur");
        }

        disponibiliteMapper.updateEntityFromDTO(dto, existingDisponibilite, chauffeur);
        Disponibilite updatedDisponibilite = disponibiliteRepository.save(existingDisponibilite);
        log.info("Disponibilité mise à jour avec succès : {}", updatedDisponibilite.getId());

        return disponibiliteMapper.toResponseDTO(updatedDisponibilite);
    }

    @Override
    public void deleteDisponibilite(Long id) {
        log.info("Suppression de la disponibilité avec l'ID: {}", id);
        Disponibilite disponibilite = disponibiliteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Disponibilité introuvable avec l'ID: " + id));
        if (disponibilite.getChauffeur() != null) {
            disponibilite.getChauffeur().removeDisponibilite(disponibilite);
        }
        disponibiliteRepository.delete(disponibilite);
        log.info("Disponibilité supprimée avec succès avec ID: {}", id);
    }
}
