package com.cooplogistic.tournee.service.impl;

import com.cooplogistic.tournee.dto.ValidationDecisionDTO;
import com.cooplogistic.tournee.dto.ValidationMutualisationResponseDTO;
import com.cooplogistic.tournee.entity.Tournee;
import com.cooplogistic.tournee.entity.ValidationMutualisation;
import com.cooplogistic.tournee.enums.StatutTournee;
import com.cooplogistic.tournee.enums.StatutValidation;
import com.cooplogistic.tournee.exception.BusinessValidationException;
import com.cooplogistic.tournee.exception.ResourceNotFoundException;
import com.cooplogistic.tournee.mapper.ValidationMutualisationMapper;
import com.cooplogistic.tournee.repository.TourneeRepository;
import com.cooplogistic.tournee.repository.ValidationMutualisationRepository;
import com.cooplogistic.tournee.service.ValidationMutualisationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class ValidationMutualisationServiceImpl implements ValidationMutualisationService {

    private final ValidationMutualisationRepository validationMutualisationRepository;
    private final TourneeRepository tourneeRepository;
    private final ValidationMutualisationMapper validationMutualisationMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ValidationMutualisationResponseDTO> getValidationsByTourneeId(Long tourneeId) {
        return validationMutualisationRepository.findByTourneeId(tourneeId).stream()
                .map(validationMutualisationMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ValidationMutualisationResponseDTO> getValidationsByCooperative(
            Long cooperativeId, StatutValidation statut, Pageable pageable) {
        Page<ValidationMutualisation> page;
        if (statut != null) {
            page = validationMutualisationRepository.findByCooperativeIdAndStatut(cooperativeId, statut, pageable);
        } else {
            page = validationMutualisationRepository.findByCooperativeId(cooperativeId, pageable);
        }
        return page.map(validationMutualisationMapper::toDTO);
    }

    @Override
    public ValidationMutualisationResponseDTO deciderValidation(Long id, ValidationDecisionDTO decisionDTO) {
        if (decisionDTO.getDecision() != StatutValidation.ACCEPTEE && decisionDTO.getDecision() != StatutValidation.REFUSEE) {
            throw new BusinessValidationException("La décision doit être soit ACCEPTEE soit REFUSEE");
        }

        ValidationMutualisation validation = validationMutualisationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande de validation introuvable avec l'ID : " + id));

        validation.setStatut(decisionDTO.getDecision());
        validation.setDateValidation(LocalDateTime.now());
        ValidationMutualisation saved = validationMutualisationRepository.save(validation);

        Tournee tournee = validation.getTournee();

        // Si toutes les validations pour cette tournée sont acceptées, la tournée devient PLANIFIEE
        if (decisionDTO.getDecision() == StatutValidation.ACCEPTEE) {
            List<ValidationMutualisation> allValidations = validationMutualisationRepository.findByTourneeId(tournee.getId());
            boolean allAccepted = allValidations.stream()
                    .allMatch(v -> v.getStatut() == StatutValidation.ACCEPTEE);

            if (allAccepted && tournee.getStatut() == StatutTournee.EN_ATTENTE_VALIDATION) {
                tournee.setStatut(StatutTournee.PLANIFIEE);
                tourneeRepository.save(tournee);
                log.info("Tournée {} mutualisée validée par toutes les coopératives, statut passé à PLANIFIEE", tournee.getReference());
            }
        } else {
            log.warn("La coopérative {} a refusé la mutualisation pour la tournée {}",
                    validation.getCooperativeId(), tournee.getReference());
        }

        return validationMutualisationMapper.toDTO(saved);
    }
}
