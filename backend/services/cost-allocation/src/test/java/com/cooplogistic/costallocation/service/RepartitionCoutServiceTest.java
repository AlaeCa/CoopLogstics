package com.cooplogistic.costallocation.service;

import com.cooplogistic.costallocation.client.TourneeClient;
import com.cooplogistic.costallocation.client.dto.TourneeCommandeDTO;
import com.cooplogistic.costallocation.client.dto.TourneeDetailDTO;
import com.cooplogistic.costallocation.dto.CalculRepartitionRequestDTO;
import com.cooplogistic.costallocation.dto.CooperativePartDTO;
import com.cooplogistic.costallocation.dto.RepartitionPersonnaliseeRequestDTO;
import com.cooplogistic.costallocation.dto.TourneeRepartitionSummaryDTO;
import com.cooplogistic.costallocation.entity.RepartitionCout;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import com.cooplogistic.costallocation.exception.BusinessValidationException;
import com.cooplogistic.costallocation.exception.ResourceConflictException;
import com.cooplogistic.costallocation.mapper.RepartitionCoutMapper;
import com.cooplogistic.costallocation.repository.RepartitionCoutRepository;
import com.cooplogistic.costallocation.service.impl.RepartitionCalculatorImpl;
import com.cooplogistic.costallocation.service.impl.RepartitionCoutServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepartitionCoutServiceTest {

    @Mock
    private RepartitionCoutRepository repartitionCoutRepository;

    @Mock
    private TourneeClient tourneeClient;

    private RepartitionCoutServiceImpl service;

    @BeforeEach
    void setUp() {
        RepartitionCalculator calculator = new RepartitionCalculatorImpl();
        RepartitionCoutMapper mapper = new RepartitionCoutMapper();
        service = new RepartitionCoutServiceImpl(repartitionCoutRepository, mapper, calculator, tourneeClient);
    }

    @Test
    @DisplayName("Devrait calculer et sauvegarder la répartition d'une tournée")
    void shouldCalculateAndPersistRepartition() {
        TourneeDetailDTO tournee = TourneeDetailDTO.builder()
                .id(1L)
                .reference("TRN-001")
                .statut("PLANIFIEE")
                .coutTotal(new BigDecimal("1000.00"))
                .commandes(List.of(
                        TourneeCommandeDTO.builder().commandeId(1L).cooperativeId(10L).poidsCharge(new BigDecimal("700")).volumeCharge(new BigDecimal("5")).build(),
                        TourneeCommandeDTO.builder().commandeId(2L).cooperativeId(20L).poidsCharge(new BigDecimal("300")).volumeCharge(new BigDecimal("5")).build()
                ))
                .build();

        when(repartitionCoutRepository.existsByTourneeId(1L)).thenReturn(false);
        when(tourneeClient.getTourneeById(1L)).thenReturn(tournee);
        when(repartitionCoutRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CalculRepartitionRequestDTO req = CalculRepartitionRequestDTO.builder()
                .methode(MethodeRepartition.PRORATA_POIDS)
                .build();

        TourneeRepartitionSummaryDTO result = service.calculerRepartition(1L, req);

        assertThat(result.getTourneeId()).isEqualTo(1L);
        assertThat(result.getNombreCooperatives()).isEqualTo(2);
        assertThat(result.getRepartitions().get(0).getMontant()).isEqualByComparingTo("700.00");
        assertThat(result.getRepartitions().get(1).getMontant()).isEqualByComparingTo("300.00");
    }

    @Test
    @DisplayName("Devrait lever ResourceConflictException si une répartition existe déjà sans recalculer=true")
    void shouldThrowConflictWhenAlreadyExistsAndNotRecalculer() {
        when(repartitionCoutRepository.existsByTourneeId(1L)).thenReturn(true);

        CalculRepartitionRequestDTO req = CalculRepartitionRequestDTO.builder()
                .methode(MethodeRepartition.EGALITAIRE)
                .recalculer(false)
                .build();

        assertThatThrownBy(() -> service.calculerRepartition(1L, req))
                .isInstanceOf(ResourceConflictException.class);
    }

    @Test
    @DisplayName("Devrait rejeter la ventilation d'une tournée ANNULEE")
    void shouldRejectCancelledTournee() {
        TourneeDetailDTO tournee = TourneeDetailDTO.builder()
                .id(1L)
                .statut("ANNULEE")
                .coutTotal(new BigDecimal("500.00"))
                .build();

        when(repartitionCoutRepository.existsByTourneeId(1L)).thenReturn(false);
        when(tourneeClient.getTourneeById(1L)).thenReturn(tournee);

        CalculRepartitionRequestDTO req = CalculRepartitionRequestDTO.builder()
                .methode(MethodeRepartition.EGALITAIRE)
                .build();

        assertThatThrownBy(() -> service.calculerRepartition(1L, req))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("annulée");
    }

    @Test
    @DisplayName("Devrait enregistrer une répartition personnalisée valide")
    void shouldDefineCustomRepartition() {
        TourneeDetailDTO tournee = TourneeDetailDTO.builder()
                .id(2L)
                .reference("TRN-002")
                .statut("TERMINEE")
                .coutTotal(new BigDecimal("800.00"))
                .build();

        when(repartitionCoutRepository.existsByTourneeId(2L)).thenReturn(false);
        when(tourneeClient.getTourneeById(2L)).thenReturn(tournee);
        when(repartitionCoutRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        RepartitionPersonnaliseeRequestDTO req = RepartitionPersonnaliseeRequestDTO.builder()
                .repartitions(List.of(
                        CooperativePartDTO.builder().cooperativeId(10L).pourcentage(new BigDecimal("75.00")).build(),
                        CooperativePartDTO.builder().cooperativeId(20L).pourcentage(new BigDecimal("25.00")).build()
                ))
                .build();

        TourneeRepartitionSummaryDTO result = service.definirRepartitionPersonnalisee(2L, req);

        assertThat(result.getMethode()).isEqualTo(MethodeRepartition.PERSONNALISEE);
        assertThat(result.getRepartitions().get(0).getMontant()).isEqualByComparingTo("600.00");
        assertThat(result.getRepartitions().get(1).getMontant()).isEqualByComparingTo("200.00");
    }

    @Test
    @DisplayName("Devrait supprimer les répartitions d'une tournée")
    void shouldDeleteByTourneeId() {
        when(repartitionCoutRepository.existsByTourneeId(1L)).thenReturn(true);
        service.deleteRepartitionsByTourneeId(1L);
        verify(repartitionCoutRepository).deleteByTourneeId(1L);
    }
}
