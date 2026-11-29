package com.cooplogistic.chauffeur.service;

import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface DisponibiliteService {

    DisponibiliteResponseDTO createDisponibilite(DisponibiliteRequestDTO dto);

    DisponibiliteResponseDTO getDisponibiliteById(Long id);

    List<DisponibiliteResponseDTO> getDisponibilitesByChauffeurId(Long chauffeurId);

    Page<DisponibiliteResponseDTO> getAllDisponibilites(Pageable pageable);

    List<DisponibiliteResponseDTO> getAllDisponibilites();

    DisponibiliteResponseDTO updateDisponibilite(Long id, DisponibiliteRequestDTO dto);

    void deleteDisponibilite(Long id);
}
