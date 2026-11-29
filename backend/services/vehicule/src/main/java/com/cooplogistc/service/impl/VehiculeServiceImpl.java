package com.cooplogistc.service.impl;

import com.cooplogistc.dto.VehiculeRequestDTO;
import com.cooplogistc.dto.VehiculeResponseDTO;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.AffectationStatut;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceConflictException;
import com.cooplogistc.exception.ResourceNotFoundException;
import com.cooplogistc.mapper.VehiculeMapper;
import com.cooplogistc.repository.AffectationVehiculeRepository;
import com.cooplogistc.repository.VehiculeRepository;
import com.cooplogistc.service.VehiculeService;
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
public class VehiculeServiceImpl implements VehiculeService {

    private final VehiculeRepository vehiculeRepository;
    private final AffectationVehiculeRepository affectationVehiculeRepository;
    private final VehiculeMapper vehiculeMapper;

    @Override
    public VehiculeResponseDTO createVehicule(VehiculeRequestDTO requestDTO) {
        String immatriculation = requestDTO.getImmatriculation().trim().toUpperCase();
        if (vehiculeRepository.existsByImmatriculation(immatriculation)) {
            throw new ResourceConflictException("Un véhicule existe déjà avec l'immatriculation : " + immatriculation);
        }

        Vehicule vehicule = vehiculeMapper.toEntity(requestDTO);
        Vehicule savedVehicule = vehiculeRepository.save(vehicule);
        return vehiculeMapper.toDTO(savedVehicule);
    }

    @Override
    @Transactional(readOnly = true)
    public VehiculeResponseDTO getVehiculeById(Long id) {
        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + id));
        return vehiculeMapper.toDTO(vehicule);
    }

    @Override
    @Transactional(readOnly = true)
    public VehiculeResponseDTO getVehiculeByImmatriculation(String immatriculation) {
        Vehicule vehicule = vehiculeRepository.findByImmatriculation(immatriculation.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'immatriculation : " + immatriculation));
        return vehiculeMapper.toDTO(vehicule);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VehiculeResponseDTO> getAllVehicules(VehiculeStatut statut, VehiculeType type, Pageable pageable) {
        Page<Vehicule> page;
        if (statut != null && type != null) {
            page = vehiculeRepository.findByStatutAndType(statut, type, pageable);
        } else if (statut != null) {
            page = vehiculeRepository.findByStatut(statut, pageable);
        } else if (type != null) {
            page = vehiculeRepository.findByType(type, pageable);
        } else {
            page = vehiculeRepository.findAll(pageable);
        }
        return page.map(vehiculeMapper::toDTO);
    }

    @Override
    public VehiculeResponseDTO updateVehicule(Long id, VehiculeRequestDTO requestDTO) {
        Vehicule existingVehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + id));

        String immatriculation = requestDTO.getImmatriculation().trim().toUpperCase();
        if (vehiculeRepository.existsByImmatriculationAndIdNot(immatriculation, id)) {
            throw new ResourceConflictException("L'immatriculation '" + immatriculation + "' est déjà utilisée par un autre véhicule");
        }

        vehiculeMapper.updateEntityFromDTO(requestDTO, existingVehicule);
        Vehicule updatedVehicule = vehiculeRepository.save(existingVehicule);
        return vehiculeMapper.toDTO(updatedVehicule);
    }

    @Override
    public void deleteVehicule(Long id) {
        Vehicule vehicule = vehiculeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + id));

        boolean hasActiveAffectation = affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                id,
                List.of(AffectationStatut.ACTIVE, AffectationStatut.PLANIFIEE),
                LocalDateTime.now(),
                null,
                null
        );

        if (hasActiveAffectation) {
            throw new BusinessValidationException("Impossible de supprimer un véhicule ayant des affectations actives ou planifiées");
        }

        vehiculeRepository.delete(vehicule);
    }
}
