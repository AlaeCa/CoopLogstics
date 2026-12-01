package com.cooplogistic.tournee.service;

import com.cooplogistic.tournee.dto.*;
import com.cooplogistic.tournee.enums.StatutTournee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TourneeService {

    TourneeResponseDTO createTournee(TourneeRequestDTO requestDTO);

    TourneeDetailResponseDTO getTourneeById(Long id);

    Page<TourneeResponseDTO> getAllTournees(StatutTournee statut, Pageable pageable);

    TourneeResponseDTO updateTournee(Long id, TourneeRequestDTO requestDTO);

    void deleteTournee(Long id);

    TourneeResponseDTO changeStatut(Long id, StatutTournee newStatut);

    ArretResponseDTO addArret(Long tourneeId, ArretRequestDTO arretDTO);

    void deleteArret(Long tourneeId, Long arretId);

    ArretResponseDTO recordArretPassage(Long tourneeId, Long arretId, ArretPassageDTO passageDTO);

    TourneeCommandeResponseDTO addCommande(Long tourneeId, TourneeCommandeRequestDTO commandeDTO);

    void removeCommande(Long tourneeId, Long commandeId);

    List<ValidationMutualisationResponseDTO> soumettreAValidation(Long tourneeId);
}
