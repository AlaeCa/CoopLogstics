package com.cooplogistic.tournee.service;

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
import com.cooplogistic.tournee.service.impl.ValidationMutualisationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ValidationMutualisationServiceTest {

    @Mock
    private ValidationMutualisationRepository validationMutualisationRepository;

    @Mock
    private TourneeRepository tourneeRepository;

    @Mock
    private ValidationMutualisationMapper validationMutualisationMapper;

    @InjectMocks
    private ValidationMutualisationServiceImpl validationMutualisationService;

    private Tournee tournee;
    private ValidationMutualisation val1;
    private ValidationMutualisation val2;

    @BeforeEach
    void setUp() {
        tournee = Tournee.builder()
                .id(1L)
                .reference("TRN-2026-MUT")
                .statut(StatutTournee.EN_ATTENTE_VALIDATION)
                .build();

        val1 = ValidationMutualisation.builder()
                .id(10L)
                .tournee(tournee)
                .cooperativeId(100L)
                .statut(StatutValidation.EN_ATTENTE)
                .build();

        val2 = ValidationMutualisation.builder()
                .id(20L)
                .tournee(tournee)
                .cooperativeId(200L)
                .statut(StatutValidation.ACCEPTEE)
                .build();
    }

    @Test
    @DisplayName("Devrait accepter la validation et promouvoir la tournée en PLANIFIEE quand toutes sont acceptées")
    void shouldAcceptValidationAndPromoteTourneeToPlanifiee() {
        ValidationDecisionDTO decision = ValidationDecisionDTO.builder()
                .decision(StatutValidation.ACCEPTEE)
                .build();

        when(validationMutualisationRepository.findById(10L)).thenReturn(Optional.of(val1));
        when(validationMutualisationRepository.save(val1)).thenReturn(val1);

        // Après sauvegarde de val1, les deux validations (val1 et val2) sont ACCEPTEE
        val1.setStatut(StatutValidation.ACCEPTEE);
        when(validationMutualisationRepository.findByTourneeId(1L)).thenReturn(List.of(val1, val2));

        ValidationMutualisationResponseDTO responseDTO = ValidationMutualisationResponseDTO.builder()
                .id(10L)
                .statut(StatutValidation.ACCEPTEE)
                .build();
        when(validationMutualisationMapper.toDTO(val1)).thenReturn(responseDTO);

        ValidationMutualisationResponseDTO result = validationMutualisationService.deciderValidation(10L, decision);

        assertThat(result).isNotNull();
        assertThat(result.getStatut()).isEqualTo(StatutValidation.ACCEPTEE);
        assertThat(tournee.getStatut()).isEqualTo(StatutTournee.PLANIFIEE);
        verify(tourneeRepository).save(tournee);
    }

    @Test
    @DisplayName("Devrait refuser la validation sans promouvoir la tournée")
    void shouldRefuseValidationWithoutPromotingTournee() {
        ValidationDecisionDTO decision = ValidationDecisionDTO.builder()
                .decision(StatutValidation.REFUSEE)
                .build();

        when(validationMutualisationRepository.findById(10L)).thenReturn(Optional.of(val1));
        when(validationMutualisationRepository.save(val1)).thenReturn(val1);

        ValidationMutualisationResponseDTO responseDTO = ValidationMutualisationResponseDTO.builder()
                .id(10L)
                .statut(StatutValidation.REFUSEE)
                .build();
        when(validationMutualisationMapper.toDTO(val1)).thenReturn(responseDTO);

        ValidationMutualisationResponseDTO result = validationMutualisationService.deciderValidation(10L, decision);

        assertThat(result).isNotNull();
        assertThat(tournee.getStatut()).isEqualTo(StatutTournee.EN_ATTENTE_VALIDATION);
        verify(tourneeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait refuser une décision avec statut invalide (ex: EN_ATTENTE)")
    void shouldThrowExceptionWhenInvalidDecision() {
        ValidationDecisionDTO decision = ValidationDecisionDTO.builder()
                .decision(StatutValidation.EN_ATTENTE)
                .build();

        assertThatThrownBy(() -> validationMutualisationService.deciderValidation(10L, decision))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("soit ACCEPTEE soit REFUSEE");
    }

    @Test
    @DisplayName("Devrait lever une exception si la demande de validation est introuvable")
    void shouldThrowExceptionWhenValidationNotFound() {
        ValidationDecisionDTO decision = ValidationDecisionDTO.builder()
                .decision(StatutValidation.ACCEPTEE)
                .build();

        when(validationMutualisationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> validationMutualisationService.deciderValidation(999L, decision))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("introuvable");
    }
}
