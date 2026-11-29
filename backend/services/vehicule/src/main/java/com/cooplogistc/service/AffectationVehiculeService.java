package com.cooplogistc.service;

import com.cooplogistc.dto.AffectationVehiculeRequestDTO;
import com.cooplogistc.dto.AffectationVehiculeResponseDTO;
import com.cooplogistc.enums.AffectationStatut;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AffectationVehiculeService {

    AffectationVehiculeResponseDTO createAffectation(AffectationVehiculeRequestDTO requestDTO);

    AffectationVehiculeResponseDTO getAffectationById(Long id);

    Page<AffectationVehiculeResponseDTO> getAllAffectations(AffectationStatut statut, Pageable pageable);

    Page<AffectationVehiculeResponseDTO> getAffectationsByVehiculeId(Long vehiculeId, Pageable pageable);

    Page<AffectationVehiculeResponseDTO> getAffectationsByChauffeurId(Long chauffeurId, Pageable pageable);

    AffectationVehiculeResponseDTO updateAffectation(Long id, AffectationVehiculeRequestDTO requestDTO);

    void deleteAffectation(Long id);
}
