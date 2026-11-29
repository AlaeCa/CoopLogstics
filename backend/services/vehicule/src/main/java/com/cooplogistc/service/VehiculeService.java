package com.cooplogistc.service;

import com.cooplogistc.dto.VehiculeRequestDTO;
import com.cooplogistc.dto.VehiculeResponseDTO;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface VehiculeService {

    VehiculeResponseDTO createVehicule(VehiculeRequestDTO requestDTO);

    VehiculeResponseDTO getVehiculeById(Long id);

    VehiculeResponseDTO getVehiculeByImmatriculation(String immatriculation);

    Page<VehiculeResponseDTO> getAllVehicules(VehiculeStatut statut, VehiculeType type, Pageable pageable);

    VehiculeResponseDTO updateVehicule(Long id, VehiculeRequestDTO requestDTO);

    void deleteVehicule(Long id);
}
