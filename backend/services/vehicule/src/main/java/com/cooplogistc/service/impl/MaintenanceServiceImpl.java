package com.cooplogistc.service.impl;

import com.cooplogistc.dto.MaintenanceRequestDTO;
import com.cooplogistc.dto.MaintenanceResponseDTO;
import com.cooplogistc.entity.Maintenance;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.MaintenanceStatut;
import com.cooplogistc.enums.MaintenanceType;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceNotFoundException;
import com.cooplogistc.mapper.MaintenanceMapper;
import com.cooplogistc.repository.MaintenanceRepository;
import com.cooplogistc.repository.VehiculeRepository;
import com.cooplogistc.service.MaintenanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MaintenanceServiceImpl implements MaintenanceService {

    private final MaintenanceRepository maintenanceRepository;
    private final VehiculeRepository vehiculeRepository;
    private final MaintenanceMapper maintenanceMapper;

    @Override
    public MaintenanceResponseDTO createMaintenance(MaintenanceRequestDTO requestDTO) {
        validateDates(requestDTO.getDateDebut(), requestDTO.getDateFin());

        Vehicule vehicule = vehiculeRepository.findById(requestDTO.getVehiculeId())
                .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + requestDTO.getVehiculeId()));

        Maintenance maintenance = maintenanceMapper.toEntity(requestDTO, vehicule);

        if (requestDTO.getStatut() == MaintenanceStatut.EN_COURS) {
            vehicule.setStatut(VehiculeStatut.EN_MAINTENANCE);
            vehiculeRepository.save(vehicule);
        }

        Maintenance savedMaintenance = maintenanceRepository.save(maintenance);
        return maintenanceMapper.toDTO(savedMaintenance);
    }

    @Override
    @Transactional(readOnly = true)
    public MaintenanceResponseDTO getMaintenanceById(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance introuvable avec l'ID : " + id));
        return maintenanceMapper.toDTO(maintenance);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MaintenanceResponseDTO> getAllMaintenances(MaintenanceStatut statut, MaintenanceType type, Pageable pageable) {
        Page<Maintenance> page;
        if (statut != null) {
            page = maintenanceRepository.findByStatut(statut, pageable);
        } else if (type != null) {
            page = maintenanceRepository.findByType(type, pageable);
        } else {
            page = maintenanceRepository.findAll(pageable);
        }
        return page.map(maintenanceMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<MaintenanceResponseDTO> getMaintenancesByVehiculeId(Long vehiculeId, Pageable pageable) {
        if (!vehiculeRepository.existsById(vehiculeId)) {
            throw new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + vehiculeId);
        }
        return maintenanceRepository.findByVehiculeId(vehiculeId, pageable)
                .map(maintenanceMapper::toDTO);
    }

    @Override
    public MaintenanceResponseDTO updateMaintenance(Long id, MaintenanceRequestDTO requestDTO) {
        validateDates(requestDTO.getDateDebut(), requestDTO.getDateFin());

        Maintenance existingMaintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance introuvable avec l'ID : " + id));

        Vehicule vehicule = existingMaintenance.getVehicule();
        if (!vehicule.getId().equals(requestDTO.getVehiculeId())) {
            vehicule = vehiculeRepository.findById(requestDTO.getVehiculeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Véhicule introuvable avec l'ID : " + requestDTO.getVehiculeId()));
        }

        MaintenanceStatut oldStatut = existingMaintenance.getStatut();
        maintenanceMapper.updateEntityFromDTO(requestDTO, existingMaintenance, vehicule);

        if (requestDTO.getStatut() == MaintenanceStatut.EN_COURS) {
            vehicule.setStatut(VehiculeStatut.EN_MAINTENANCE);
            vehiculeRepository.save(vehicule);
        } else if (oldStatut == MaintenanceStatut.EN_COURS &&
                (requestDTO.getStatut() == MaintenanceStatut.TERMINEE || requestDTO.getStatut() == MaintenanceStatut.ANNULEE)) {
            boolean hasOtherInProgress = maintenanceRepository.existsByVehiculeIdAndStatutIn(
                    vehicule.getId(), List.of(MaintenanceStatut.EN_COURS));
            if (!hasOtherInProgress && vehicule.getStatut() == VehiculeStatut.EN_MAINTENANCE) {
                vehicule.setStatut(VehiculeStatut.DISPONIBLE);
                vehiculeRepository.save(vehicule);
            }
        }

        Maintenance updatedMaintenance = maintenanceRepository.save(existingMaintenance);
        return maintenanceMapper.toDTO(updatedMaintenance);
    }

    @Override
    public void deleteMaintenance(Long id) {
        Maintenance maintenance = maintenanceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Maintenance introuvable avec l'ID : " + id));

        Vehicule vehicule = maintenance.getVehicule();
        maintenanceRepository.delete(maintenance);

        if (maintenance.getStatut() == MaintenanceStatut.EN_COURS && vehicule.getStatut() == VehiculeStatut.EN_MAINTENANCE) {
            boolean hasOtherInProgress = maintenanceRepository.existsByVehiculeIdAndStatutIn(
                    vehicule.getId(), List.of(MaintenanceStatut.EN_COURS));
            if (!hasOtherInProgress) {
                vehicule.setStatut(VehiculeStatut.DISPONIBLE);
                vehiculeRepository.save(vehicule);
            }
        }
    }

    private void validateDates(java.time.LocalDateTime dateDebut, java.time.LocalDateTime dateFin) {
        if (dateDebut != null && dateFin != null && dateFin.isBefore(dateDebut)) {
            throw new BusinessValidationException("La date de fin de maintenance ne peut pas être antérieure à la date de début");
        }
    }
}
