package com.cooplogistic.costallocation.service;

import com.cooplogistic.costallocation.client.dto.TourneeCommandeDTO;
import com.cooplogistic.costallocation.dto.CooperativePartDTO;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import com.cooplogistic.costallocation.exception.BusinessValidationException;
import com.cooplogistic.costallocation.service.RepartitionCalculator.AllocatedShare;
import com.cooplogistic.costallocation.service.impl.RepartitionCalculatorImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RepartitionCalculatorTest {

    private RepartitionCalculatorImpl calculator;

    @BeforeEach
    void setUp() {
        calculator = new RepartitionCalculatorImpl();
    }

    @Test
    @DisplayName("PRORATA_POIDS - Devrait ventiler proportionnellement au poids avec somme exacte")
    void shouldCalculateProrataPoids() {
        List<TourneeCommandeDTO> commandes = List.of(
                TourneeCommandeDTO.builder().commandeId(1L).cooperativeId(10L).poidsCharge(new BigDecimal("300")).volumeCharge(new BigDecimal("2")).build(),
                TourneeCommandeDTO.builder().commandeId(2L).cooperativeId(10L).poidsCharge(new BigDecimal("300")).volumeCharge(new BigDecimal("2")).build(),
                TourneeCommandeDTO.builder().commandeId(3L).cooperativeId(20L).poidsCharge(new BigDecimal("400")).volumeCharge(new BigDecimal("6")).build()
        );

        List<AllocatedShare> shares = calculator.calculate(commandes, new BigDecimal("1000.00"), MethodeRepartition.PRORATA_POIDS);

        assertThat(shares).hasSize(2);
        assertThat(shares.get(0).getCooperativeId()).isEqualTo(10L);
        assertThat(shares.get(0).getPourcentage()).isEqualByComparingTo("60.00");
        assertThat(shares.get(0).getMontant()).isEqualByComparingTo("600.00");
        assertThat(shares.get(1).getCooperativeId()).isEqualTo(20L);
        assertThat(shares.get(1).getPourcentage()).isEqualByComparingTo("40.00");
        assertThat(shares.get(1).getMontant()).isEqualByComparingTo("400.00");
    }

    @Test
    @DisplayName("EGALITAIRE - Devrait réconcilier les arrondis sur 3 coopératives pour atteindre 100.00% et le coût exact")
    void shouldReconcileRoundingForEqualSplitAcrossThreeCoops() {
        List<TourneeCommandeDTO> commandes = List.of(
                TourneeCommandeDTO.builder().commandeId(1L).cooperativeId(10L).poidsCharge(new BigDecimal("100")).volumeCharge(new BigDecimal("1")).build(),
                TourneeCommandeDTO.builder().commandeId(2L).cooperativeId(20L).poidsCharge(new BigDecimal("200")).volumeCharge(new BigDecimal("2")).build(),
                TourneeCommandeDTO.builder().commandeId(3L).cooperativeId(30L).poidsCharge(new BigDecimal("300")).volumeCharge(new BigDecimal("3")).build()
        );

        List<AllocatedShare> shares = calculator.calculate(commandes, new BigDecimal("100.00"), MethodeRepartition.EGALITAIRE);

        BigDecimal totalPct = shares.stream().map(AllocatedShare::getPourcentage).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalMontant = shares.stream().map(AllocatedShare::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);

        assertThat(shares).hasSize(3);
        assertThat(totalPct).isEqualByComparingTo("100.00");
        assertThat(totalMontant).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("PRORATA_MIXTE - Devrait combiner poids et volume 50/50")
    void shouldCalculateProrataMixte() {
        List<TourneeCommandeDTO> commandes = List.of(
                TourneeCommandeDTO.builder().commandeId(1L).cooperativeId(10L).poidsCharge(new BigDecimal("800")).volumeCharge(new BigDecimal("2")).build(),
                TourneeCommandeDTO.builder().commandeId(2L).cooperativeId(20L).poidsCharge(new BigDecimal("200")).volumeCharge(new BigDecimal("8")).build()
        );

        // Coop 10: 80% weight, 20% volume -> 50% mixte; Coop 20: 20% weight, 80% volume -> 50% mixte
        List<AllocatedShare> shares = calculator.calculate(commandes, new BigDecimal("500.00"), MethodeRepartition.PRORATA_MIXTE);

        assertThat(shares.get(0).getPourcentage()).isEqualByComparingTo("50.00");
        assertThat(shares.get(0).getMontant()).isEqualByComparingTo("250.00");
        assertThat(shares.get(1).getPourcentage()).isEqualByComparingTo("50.00");
        assertThat(shares.get(1).getMontant()).isEqualByComparingTo("250.00");
    }

    @Test
    @DisplayName("PERSONNALISEE - Devrait rejeter des pourcentages dont la somme != 100.00")
    void shouldRejectCustomPercentagesNotSummingTo100() {
        List<CooperativePartDTO> parts = List.of(
                CooperativePartDTO.builder().cooperativeId(10L).pourcentage(new BigDecimal("60.00")).build(),
                CooperativePartDTO.builder().cooperativeId(20L).pourcentage(new BigDecimal("30.00")).build()
        );

        assertThatThrownBy(() -> calculator.calculateCustom(parts, new BigDecimal("1000.00")))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("100.00%");
    }
}
