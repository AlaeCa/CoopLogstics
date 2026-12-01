package com.cooplogistc.service.impl;

import com.cooplogistc.client.ChauffeurClient;
import com.cooplogistc.client.dto.ChauffeurDTO;
import com.cooplogistc.client.dto.DisponibiliteDTO;
import com.cooplogistc.dto.AffectationVehiculeRequestDTO;
import com.cooplogistc.dto.AffectationVehiculeResponseDTO;
import com.cooplogistc.entity.AffectationVehicule;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.AffectationStatut;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceConflictException;
import com.cooplogistc.exception.ResourceNotFoundException;
import com.cooplogistc.mapper.AffectationVehiculeMapper;
import com.cooplogistc.repository.AffectationVehiculeRepository;
import com.cooplogistc.repository.VehiculeRepository;
import com.cooplogistc.service.AffectationVehiculeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class AffectationVehiculeServiceImpl implements AffectationVehiculeService {

    private final AffectationVehiculeRepository affectationVehiculeRepository;
    private final VehiculeRepository vehiculeRepository;
    private final AffectationVehiculeMapper affectationVehiculeMapper;
    private final ChauffeurClient chauffeurClient;

    @Override
    public AffectationVehiculeResponseDTO createAffectation(AffectationVehiculeRequestDTO requestDTO) {
        validateDates(requestDTO.getDateDebut(), requestDTO.getDateFin());

        Vehicule vehicule = vehiculeRepository.findById(requestDTO.getVehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + requestDTO.getVehiculeId()));

        if (vehicule.getStatut() == VehiculeStatut.HORS_SERVICE) {
            throw new BusinessValidationException("Impossible d'affecter un véhicule hors service");
        }

        if (vehicule.getStatut() == VehiculeStatut.EN_MAINTENANCE && requestDTO.getStatut() == AffectationStatut.ACTIVE) {
            throw new BusinessValidationException("Impossible d'activer une affectation pour un véhicule en cours de maintenance");
        }

        validateOverlaps(requestDTO, null);

        ChauffeurDTO chauffeur = validateChauffeur(requestDTO.getChauffeurId(), requestDTO.getDateDebut(), requestDTO.getDateFin());

        AffectationVehicule affectation = affectationVehiculeMapper.toEntity(requestDTO, vehicule);

        if (requestDTO.getStatut() == AffectationStatut.ACTIVE) {
            vehicule.setStatut(VehiculeStatut.EN_COURSE);
            vehiculeRepository.save(vehicule);
        }

        AffectationVehicule saved = affectationVehiculeRepository.save(affectation);
        return affectationVehiculeMapper.toDTO(saved, chauffeur);
    }

    @Override
    @Transactional(readOnly = true)
    public AffectationVehiculeResponseDTO getAffectationById(Long id) {
        AffectationVehicule affectation = affectationVehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Affectation introuvable avec l'ID : " + id));

        ChauffeurDTO chauffeur = null;
        if (affectation.getChauffeurId() != null) {
            try {
                chauffeur = chauffeurClient.getChauffeurById(affectation.getChauffeurId());
            } catch (Exception e) {
                log.warn("Impossible de récupérer les détails du chauffeur {} depuis chauffeur-service: {}",
                        affectation.getChauffeurId(), e.getMessage());
            }
        }

        return affectationVehiculeMapper.toDTO(affectation, chauffeur);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AffectationVehiculeResponseDTO> getAllAffectations(AffectationStatut statut, Pageable pageable) {
        Page<AffectationVehicule> page;
        if (statut != null) {
            page = affectationVehiculeRepository.findByStatut(statut, pageable);
        } else {
            page = affectationVehiculeRepository.findAll(pageable);
        }
        return page.map(affectationVehiculeMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AffectationVehiculeResponseDTO> getAffectationsByVehiculeId(Long vehiculeId, Pageable pageable) {
        if (!vehiculeRepository.existsById(vehiculeId)) {
            throw new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + vehiculeId);
        }
        return affectationVehiculeRepository.findByVehiculeId(vehiculeId, pageable)
                .map(affectationVehiculeMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AffectationVehiculeResponseDTO> getAffectationsByChauffeurId(Long chauffeurId, Pageable pageable) {
        return affectationVehiculeRepository.findByChauffeurId(chauffeurId, pageable)
                .map(affectationVehiculeMapper::toDTO);
    }

    @Override
    public AffectationVehiculeResponseDTO updateAffectation(Long id, AffectationVehiculeRequestDTO requestDTO) {
        validateDates(requestDTO.getDateDebut(), requestDTO.getDateFin());

        AffectationVehicule existing = affectationVehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Affectation introuvable avec l'ID : " + id));

        Vehicule vehicule = existing.getVehicule();
        if (!vehicule.getId().equals(requestDTO.getVehiculeId())) {
            vehicule = vehiculeRepository.findById(requestDTO.getVehiculeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + requestDTO.getVehiculeId()));
        }

        validateOverlaps(requestDTO, id);

        ChauffeurDTO chauffeur = validateChauffeur(requestDTO.getChauffeurId(), requestDTO.getDateDebut(), requestDTO.getDateFin());

        AffectationStatut oldStatut = existing.getStatut();
        affectationVehiculeMapper.updateEntityFromDTO(requestDTO, existing, vehicule);

        if (requestDTO.getStatut() == AffectationStatut.ACTIVE) {
            vehicule.setStatut(VehiculeStatut.EN_COURSE);
            vehiculeRepository.save(vehicule);
        } else if (oldStatut == AffectationStatut.ACTIVE &&
                (requestDTO.getStatut() == AffectationStatut.TERMINEE || requestDTO.getStatut() == AffectationStatut.ANNULEE)) {
            boolean hasOtherActive = affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                    vehicule.getId(), List.of(AffectationStatut.ACTIVE), LocalDateTime.now(), null, id);
            if (!hasOtherActive && vehicule.getStatut() == VehiculeStatut.EN_COURSE) {
                vehicule.setStatut(VehiculeStatut.DISPONIBLE);
                vehiculeRepository.save(vehicule);
            }
        }

        AffectationVehicule updated = affectationVehiculeRepository.save(existing);
        return affectationVehiculeMapper.toDTO(updated, chauffeur);
    }

    @Override
    public void deleteAffectation(Long id) {
        AffectationVehicule affectation = affectationVehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Affectation introuvable avec l'ID : " + id));

        Vehicule vehicule = affectation.getVehicule();
        affectationVehiculeRepository.delete(affectation);

        if (affectation.getStatut() == AffectationStatut.ACTIVE && vehicule.getStatut() == VehiculeStatut.EN_COURSE) {
            boolean hasOtherActive = affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                    vehicule.getId(), List.of(AffectationStatut.ACTIVE), LocalDateTime.now(), null, null);
            if (!hasOtherActive) {
                vehicule.setStatut(VehiculeStatut.DISPONIBLE);
                vehiculeRepository.save(vehicule);
            }
        }
    }

    private ChauffeurDTO validateChauffeur(Long chauffeurId, LocalDateTime dateDebut, LocalDateTime dateFin) {
        if (chauffeurId == null) {
            return null;
        }

        ChauffeurDTO chauffeur;
        try {
            chauffeur = chauffeurClient.getChauffeurById(chauffeurId);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (BusinessValidationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Erreur lors de l'appel OpenFeign vers chauffeur-service pour l'ID {} : {}", chauffeurId, e.getMessage());
            throw new BusinessValidationException("Impossible de vérifier le chauffeur : le service Chauffeur est temporairement indisponible.");
        }

        if (chauffeur == null) {
            throw new ResourceNotFoundException("Chauffeur introuvable avec l'ID : " + chauffeurId);
        }

        if (chauffeur.getStatut() == null || !"ACTIF".equalsIgnoreCase(chauffeur.getStatut())) {
            throw new BusinessValidationException(
                    String.format("Impossible d'affecter le véhicule : le chauffeur '%s' n'est pas actif (statut: %s)",
                            chauffeur.getNom() != null ? chauffeur.getNom() : chauffeurId,
                            chauffeur.getStatut())
            );
        }

        if (chauffeur.getDisponibilites() != null && !chauffeur.getDisponibilites().isEmpty()) {
            for (DisponibiliteDTO dispo : chauffeur.getDisponibilites()) {
                if ("INDISPONIBLE".equalsIgnoreCase(dispo.getStatut()) || "EN_CONGE".equalsIgnoreCase(dispo.getStatut())) {
                    if (datesOverlap(dateDebut, dateFin, dispo.getDateDebut(), dispo.getDateFin())) {
                        throw new BusinessValidationException(
                                String.format("Le chauffeur '%s' n'est pas disponible sur la période demandée (période de %s du %s au %s)",
                                        chauffeur.getNom(),
                                        dispo.getStatut(),
                                        dispo.getDateDebut(),
                                        dispo.getDateFin() != null ? dispo.getDateFin() : "indéterminée")
                        );
                    }
                }
            }
        }

        return chauffeur;
    }

    private boolean datesOverlap(LocalDateTime start1, LocalDateTime end1, LocalDateTime start2, LocalDateTime end2) {
        LocalDateTime actualEnd1 = end1 != null ? end1 : LocalDateTime.MAX;
        LocalDateTime actualEnd2 = end2 != null ? end2 : LocalDateTime.MAX;
        return !start1.isAfter(actualEnd2) && !actualEnd1.isBefore(start2);
    }

    private void validateDates(LocalDateTime dateDebut, LocalDateTime dateFin) {
        if (dateDebut != null && dateFin != null && dateFin.isBefore(dateDebut)) {
            throw new BusinessValidationException("La date de fin d'affectation ne peut pas être antérieure à la date de début");
        }
    }

    private void validateOverlaps(AffectationVehiculeRequestDTO requestDTO, Long excludeId) {
        if (requestDTO.getStatut() == AffectationStatut.ACTIVE || requestDTO.getStatut() == AffectationStatut.PLANIFIEE) {
            List<AffectationStatut> conflictStatuts = List.of(AffectationStatut.ACTIVE, AffectationStatut.PLANIFIEE);

            boolean vehiculeOverlap = affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                    requestDTO.getVehiculeId(),
                    conflictStatuts,
                    requestDTO.getDateDebut(),
                    requestDTO.getDateFin(),
                    excludeId
            );
            if (vehiculeOverlap) {
                throw new ResourceConflictException("Le véhicule a déjà une affectation active ou planifiée sur la période demandée");
            }

            if (requestDTO.getChauffeurId() != null) {
                boolean chauffeurOverlap = affectationVehiculeRepository.hasOverlappingAffectationForChauffeur(
                        requestDTO.getChauffeurId(),
                        conflictStatuts,
                        requestDTO.getDateDebut(),
                        requestDTO.getDateFin(),
                        excludeId
                );
                if (chauffeurOverlap) {
                    throw new ResourceConflictException("Le chauffeur a déjà une affectation active ou planifiée sur la période demandée");
                }
            }
        }
    }
}
