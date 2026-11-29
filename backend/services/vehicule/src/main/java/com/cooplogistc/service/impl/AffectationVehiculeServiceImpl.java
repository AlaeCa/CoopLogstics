package com.cooplogistc.service.impl;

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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AffectationVehiculeServiceImpl implements AffectationVehiculeService {

    private final AffectationVehiculeRepository affectationVehiculeRepository;
    private final VehiculeRepository vehiculeRepository;
    private final AffectationVehiculeMapper affectationVehiculeMapper;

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

        AffectationVehicule affectation = affectationVehiculeMapper.toEntity(requestDTO, vehicule);

        if (requestDTO.getStatut() == AffectationStatut.ACTIVE) {
            vehicule.setStatut(VehiculeStatut.EN_COURSE);
            vehiculeRepository.save(vehicule);
        }

        AffectationVehicule saved = affectationVehiculeRepository.save(affectation);
        return affectationVehiculeMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AffectationVehiculeResponseDTO getAffectationById(Long id) {
        AffectationVehicule affectation = affectationVehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Affectation introuvable avec l'ID : " + id));
        return affectationVehiculeMapper.toDTO(affectation);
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
        return affectationVehiculeMapper.toDTO(updated);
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
