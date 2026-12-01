package com.cooplogistic.simulation.service;

import com.cooplogistic.simulation.client.dto.VehiculeDTO;
import com.cooplogistic.simulation.config.SimulationProperties;
import com.cooplogistic.simulation.dto.SimulationCommandeRequestDTO;
import com.cooplogistic.simulation.exception.BusinessValidationException;
import com.cooplogistic.simulation.service.SimulationCalculator.SimulationCalculationResult;
import com.cooplogistic.simulation.service.impl.HaversineSimulationCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HaversineSimulationCalculatorTest {

    private HaversineSimulationCalculator calculator;

    @BeforeEach
    void setUp() {
        SimulationProperties properties = new SimulationProperties();
        properties.setDefaultFuelPricePerLiter(new BigDecimal("12.50"));
        properties.setDefaultCostPerKm(new BigDecimal("4.50"));
        properties.setDefaultFixedCostPerTrip(new BigDecimal("150.00"));
        properties.setRoadTortuosityFactor(new BigDecimal("1.20"));
        calculator = new HaversineSimulationCalculator(properties);
    }

    @Test
    @DisplayName("Devrait calculer des économies positives pour deux commandes mutualisées sur un corridor commun")
    void shouldCalculatePositiveSavingsForPooledOrders() {
        // Casablanca -> Rabat (~87 km) and Mohammedia -> Rabat (~65 km)
        SimulationCommandeRequestDTO cmd1 = SimulationCommandeRequestDTO.builder()
                .commandeId(1L)
                .cooperativeId(10L)
                .poidsCharge(new BigDecimal("500.000"))
                .volumeCharge(new BigDecimal("4.000"))
                .origineLatitude(new BigDecimal("33.5731000"))
                .origineLongitude(new BigDecimal("-7.5898000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        SimulationCommandeRequestDTO cmd2 = SimulationCommandeRequestDTO.builder()
                .commandeId(2L)
                .cooperativeId(20L)
                .poidsCharge(new BigDecimal("400.000"))
                .volumeCharge(new BigDecimal("3.000"))
                .origineLatitude(new BigDecimal("33.6861000"))
                .origineLongitude(new BigDecimal("-7.3829000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        VehiculeDTO vehicule = VehiculeDTO.builder()
                .id(5L)
                .immatriculation("12345-A-1")
                .capaciteKg(new BigDecimal("2000.00"))
                .capaciteM3(new BigDecimal("15.00"))
                .consommation(new BigDecimal("18.00"))
                .build();

        SimulationCalculationResult result = calculator.calculate(List.of(cmd1, cmd2), vehicule, null, null);

        assertThat(result.getNombreCooperatives()).isEqualTo(2);
        assertThat(result.getPoidsTotal()).isEqualByComparingTo("900.000");
        assertThat(result.getVolumeTotal()).isEqualByComparingTo("7.000");
        assertThat(result.getCoutIsole()).isGreaterThan(result.getCoutMutualise());
        assertThat(result.getEconomieEstimee()).isEqualByComparingTo(result.getCoutIsole().subtract(result.getCoutMutualise()));
        assertThat(result.getOrderedStops()).hasSize(4);
        assertThat(result.getOrderedStops().get(0).getType()).isEqualTo("COLLECTE");
    }

    @Test
    @DisplayName("Devrait rejeter une simulation si la capacité en poids du véhicule est dépassée")
    void shouldThrowWhenVehiculeWeightCapacityExceeded() {
        SimulationCommandeRequestDTO cmd = SimulationCommandeRequestDTO.builder()
                .commandeId(1L)
                .cooperativeId(10L)
                .poidsCharge(new BigDecimal("1500.000"))
                .volumeCharge(new BigDecimal("2.000"))
                .origineLatitude(new BigDecimal("33.5731000"))
                .origineLongitude(new BigDecimal("-7.5898000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        VehiculeDTO vehicule = VehiculeDTO.builder()
                .id(5L)
                .immatriculation("SMALL-01")
                .capaciteKg(new BigDecimal("1000.00"))
                .capaciteM3(new BigDecimal("10.00"))
                .build();

        assertThatThrownBy(() -> calculator.calculate(List.of(cmd), vehicule, null, null))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Capacité en poids dépassée");
    }

    @Test
    @DisplayName("Devrait rejeter une simulation contenant des commandes en double")
    void shouldThrowWhenDuplicateCommandeId() {
        SimulationCommandeRequestDTO cmd = SimulationCommandeRequestDTO.builder()
                .commandeId(1L)
                .cooperativeId(10L)
                .poidsCharge(new BigDecimal("100.000"))
                .volumeCharge(new BigDecimal("1.000"))
                .origineLatitude(new BigDecimal("33.5731000"))
                .origineLongitude(new BigDecimal("-7.5898000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        assertThatThrownBy(() -> calculator.calculate(List.of(cmd, cmd), null, null, null))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("dupliquée");
    }
}
