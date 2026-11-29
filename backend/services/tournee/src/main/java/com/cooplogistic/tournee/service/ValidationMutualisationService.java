package com.cooplogistic.tournee.service;

import com.cooplogistic.tournee.dto.ValidationDecisionDTO;
import com.cooplogistic.tournee.dto.ValidationMutualisationResponseDTO;
import com.cooplogistic.tournee.enums.StatutValidation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ValidationMutualisationService {

    List<ValidationMutualisationResponseDTO> getValidationsByTourneeId(Long tourneeId);

    Page<ValidationMutualisationResponseDTO> getValidationsByCooperative(Long cooperativeId, StatutValidation statut, Pageable pageable);

    ValidationMutualisationResponseDTO deciderValidation(Long id, ValidationDecisionDTO decisionDTO);
}
