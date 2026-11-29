package com.cooplogistc.service;

import com.cooplogistc.dto.MaintenanceRequestDTO;
import com.cooplogistc.dto.MaintenanceResponseDTO;
import com.cooplogistc.enums.MaintenanceStatut;
import com.cooplogistc.enums.MaintenanceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MaintenanceService {

    MaintenanceResponseDTO createMaintenance(MaintenanceRequestDTO requestDTO);

    MaintenanceResponseDTO getMaintenanceById(Long id);

    Page<MaintenanceResponseDTO> getAllMaintenances(MaintenanceStatut statut, MaintenanceType type, Pageable pageable);

    Page<MaintenanceResponseDTO> getMaintenancesByVehiculeId(Long vehiculeId, Pageable pageable);

    MaintenanceResponseDTO updateMaintenance(Long id, MaintenanceRequestDTO requestDTO);

    void deleteMaintenance(Long id);
}
