package com.cooplogistic.simulation.service;

import com.cooplogistic.simulation.client.TourneeClient;
import com.cooplogistic.simulation.client.VehiculeClient;
import com.cooplogistic.simulation.client.dto.*;
import com.cooplogistic.simulation.config.SimulationProperties;
import com.cooplogistic.simulation.dto.*;
import com.cooplogistic.simulation.entity.Simulation;
import com.cooplogistic.simulation.entity.SimulationCommande;
import com.cooplogistic.simulation.enums.StatutSimulation;
import com.cooplogistic.simulation.exception.BusinessValidationException;
import com.cooplogistic.simulation.exception.ResourceConflictException;
import com.cooplogistic.simulation.mapper.SimulationMapper;
import com.cooplogistic.simulation.repository.SimulationRepository;
import com.cooplogistic.simulation.service.impl.HaversineSimulationCalculator;
import com.cooplogistic.simulation.service.impl.SimulationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SimulationServiceTest {

    @Mock
    private SimulationRepository simulationRepository;

    @Mock
    private VehiculeClient vehiculeClient;

    @Mock
    private TourneeClient tourneeClient;

    private SimulationServiceImpl simulationService;

    @BeforeEach
    void setUp() {
        SimulationProperties properties = new SimulationProperties();
        SimulationCalculator calculator = new HaversineSimulationCalculator(properties);
        SimulationMapper mapper = new SimulationMapper();
        simulationService = new SimulationServiceImpl(
                simulationRepository,
                mapper,
                calculator,
                properties,
                vehiculeClient,
                tourneeClient
        );
    }

    @Test
    @DisplayName("Devrait exécuter et sauvegarder une simulation avec un véhicule")
    void shouldCreateAndRunSimulation() {
        SimulationCommandeRequestDTO cmd1 = SimulationCommandeRequestDTO.builder()
                .commandeId(101L)
                .cooperativeId(1L)
                .poidsCharge(new BigDecimal("300.000"))
                .volumeCharge(new BigDecimal("2.000"))
                .origineLatitude(new BigDecimal("33.5731000"))
                .origineLongitude(new BigDecimal("-7.5898000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        SimulationRequestDTO request = SimulationRequestDTO.builder()
                .reference("SIM-TEST-001")
                .vehiculeId(5L)
                .commandes(List.of(cmd1))
                .build();

        VehiculeDTO vehicule = VehiculeDTO.builder()
                .id(5L)
                .immatriculation("AB-123-CD")
                .capaciteKg(new BigDecimal("1000.00"))
                .capaciteM3(new BigDecimal("10.00"))
                .consommation(new BigDecimal("15.00"))
                .build();

        when(simulationRepository.existsByReference("SIM-TEST-001")).thenReturn(false);
        when(vehiculeClient.getVehiculeById(5L)).thenReturn(vehicule);
        when(simulationRepository.save(any(Simulation.class))).thenAnswer(inv -> {
            Simulation s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        SimulationDetailResponseDTO result = simulationService.createAndRunSimulation(request);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getReference()).isEqualTo("SIM-TEST-001");
        assertThat(result.getStatut()).isEqualTo(StatutSimulation.SIMULEE);
        assertThat(result.getVehicule()).isNotNull();
        assertThat(result.getCommandes()).hasSize(1);
    }

    @Test
    @DisplayName("Devrait convertir une simulation en tournée BROUILLON via TourneeClient")
    void shouldConvertSimulationToTournee() {
        SimulationCommande sc = SimulationCommande.builder()
                .id(10L)
                .commandeId(101L)
                .cooperativeId(1L)
                .poidsCharge(new BigDecimal("300.000"))
                .volumeCharge(new BigDecimal("2.000"))
                .origineLatitude(new BigDecimal("33.5731000"))
                .origineLongitude(new BigDecimal("-7.5898000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        Simulation sim = Simulation.builder()
                .id(1L)
                .reference("SIM-001")
                .vehiculeId(5L)
                .statut(StatutSimulation.SIMULEE)
                .distanceMutualisee(new BigDecimal("104.50"))
                .coutMutualise(new BigDecimal("350.00"))
                .commandes(new ArrayList<>(List.of(sc)))
                .build();

        TourneeSummaryDTO createdTournee = TourneeSummaryDTO.builder()
                .id(99L)
                .reference("TRN-SIM-001")
                .statut("BROUILLON")
                .build();

        when(simulationRepository.findById(1L)).thenReturn(Optional.of(sim));
        when(tourneeClient.createTournee(any(TourneeCreateDTO.class))).thenReturn(createdTournee);
        when(simulationRepository.save(any(Simulation.class))).thenAnswer(inv -> inv.getArgument(0));

        ConvertSimulationTourneeRequestDTO convertReq = ConvertSimulationTourneeRequestDTO.builder()
                .dateDepart(LocalDateTime.now().plusDays(1))
                .build();

        TourneeSummaryDTO result = simulationService.convertToTournee(1L, convertReq);

        assertThat(result.getId()).isEqualTo(99L);
        assertThat(sim.getStatut()).isEqualTo(StatutSimulation.CONVERTIE);
        assertThat(sim.getTourneeId()).isEqualTo(99L);
        verify(tourneeClient, times(2)).addArret(eq(99L), any(TourneeArretDTO.class));
        verify(tourneeClient, times(1)).addCommande(eq(99L), any(TourneeCommandeDTO.class));
    }

    @Test
    @DisplayName("Devrait lever ResourceConflictException lors d'une double conversion")
    void shouldThrowOnDoubleConversion() {
        Simulation sim = Simulation.builder()
                .id(1L)
                .reference("SIM-001")
                .tourneeId(99L)
                .statut(StatutSimulation.CONVERTIE)
                .build();

        when(simulationRepository.findById(1L)).thenReturn(Optional.of(sim));

        ConvertSimulationTourneeRequestDTO convertReq = ConvertSimulationTourneeRequestDTO.builder()
                .dateDepart(LocalDateTime.now().plusDays(1))
                .build();

        assertThatThrownBy(() -> simulationService.convertToTournee(1L, convertReq))
                .isInstanceOf(ResourceConflictException.class);
    }

    @Test
    @DisplayName("Devrait simuler une tournée existante")
    void shouldSimulateExistingTournee() {
        TourneeDetailDTO tournee = TourneeDetailDTO.builder()
                .id(12L)
                .reference("TRN-12")
                .vehiculeId(5L)
                .distanceTotale(new BigDecimal("120.00"))
                .coutTotal(new BigDecimal("500.00"))
                .poidsTotalCharge(new BigDecimal("800.000"))
                .volumeTotalCharge(new BigDecimal("6.000"))
                .commandes(List.of(
                        TourneeCommandeDTO.builder().commandeId(1L).cooperativeId(10L).build(),
                        TourneeCommandeDTO.builder().commandeId(2L).cooperativeId(20L).build()
                ))
                .build();

        when(tourneeClient.getTourneeById(12L)).thenReturn(tournee);
        when(vehiculeClient.getVehiculeById(5L)).thenReturn(VehiculeDTO.builder().id(5L).build());
        when(simulationRepository.save(any(Simulation.class))).thenAnswer(inv -> {
            Simulation s = inv.getArgument(0);
            s.setId(7L);
            return s;
        });

        SimulationResponseDTO response = simulationService.simulateExistingTournee(12L);

        assertThat(response.getId()).isEqualTo(7L);
        assertThat(response.getTourneeId()).isEqualTo(12L);
        assertThat(response.getNombreCooperatives()).isEqualTo(2);
        assertThat(response.getCoutMutualise()).isEqualByComparingTo("500.00");
        assertThat(response.getEconomieEstimee()).isPositive();
    }

    @Test
    @DisplayName("Devrait empêcher la suppression d'une simulation convertie")
    void shouldForbidDeletingConvertedSimulation() {
        Simulation sim = Simulation.builder()
                .id(1L)
                .statut(StatutSimulation.CONVERTIE)
                .build();
        when(simulationRepository.findById(1L)).thenReturn(Optional.of(sim));

        assertThatThrownBy(() -> simulationService.deleteSimulation(1L))
                .isInstanceOf(BusinessValidationException.class);
    }
}
