package com.cooplogistic.chauffeur.service;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ChauffeurService {

    ChauffeurResponseDTO createChauffeur(ChauffeurRequestDTO dto);

    ChauffeurDetailResponseDTO getChauffeurById(Long id);

    ChauffeurDetailResponseDTO getChauffeurByKeycloakId(String keycloakId);

    Page<ChauffeurResponseDTO> getAllChauffeurs(Pageable pageable);

    List<ChauffeurResponseDTO> getAllChauffeurs();

    ChauffeurResponseDTO updateChauffeur(Long id, ChauffeurRequestDTO dto);

    void deleteChauffeur(Long id);
}
