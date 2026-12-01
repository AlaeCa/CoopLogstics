package com.cooplogistic.simulation.controller;

import com.cooplogistic.simulation.client.dto.TourneeSummaryDTO;
import com.cooplogistic.simulation.dto.*;
import com.cooplogistic.simulation.enums.StatutSimulation;
import com.cooplogistic.simulation.service.SimulationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SimulationController.class)
class SimulationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SimulationService simulationService;

    @Test
    @DisplayName("POST /api/simulations - Devrait exécuter une simulation et retourner 201 Created")
    void shouldCreateSimulation() throws Exception {
        SimulationCommandeRequestDTO cmd = SimulationCommandeRequestDTO.builder()
                .commandeId(1L)
                .cooperativeId(10L)
                .poidsCharge(new BigDecimal("250.000"))
                .volumeCharge(new BigDecimal("1.500"))
                .origineLatitude(new BigDecimal("33.5731000"))
                .origineLongitude(new BigDecimal("-7.5898000"))
                .destinationLatitude(new BigDecimal("34.0209000"))
                .destinationLongitude(new BigDecimal("-6.8416000"))
                .build();

        SimulationRequestDTO request = SimulationRequestDTO.builder()
                .reference("SIM-MVC-001")
                .commandes(List.of(cmd))
                .build();

        SimulationDetailResponseDTO response = SimulationDetailResponseDTO.builder()
                .id(1L)
                .reference("SIM-MVC-001")
                .statut(StatutSimulation.SIMULEE)
                .coutIsole(new BigDecimal("600.00"))
                .coutMutualise(new BigDecimal("450.00"))
                .economieEstimee(new BigDecimal("150.00"))
                .tauxEconomiePct(new BigDecimal("25.00"))
                .commandes(List.of())
                .build();

        when(simulationService.createAndRunSimulation(any(SimulationRequestDTO.class))).thenReturn(response);

        mockMvc.perform(post("/api/simulations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.reference").value("SIM-MVC-001"))
                .andExpect(jsonPath("$.economieEstimee").value(150.00));
    }

    @Test
    @DisplayName("GET /api/simulations - Devrait retourner une page de simulations")
    void shouldGetAllSimulations() throws Exception {
        SimulationResponseDTO dto = SimulationResponseDTO.builder()
                .id(1L)
                .reference("SIM-MVC-001")
                .statut(StatutSimulation.SIMULEE)
                .build();

        when(simulationService.getAllSimulations(any(), any())).thenReturn(new PageImpl<>(List.of(dto)));

        mockMvc.perform(get("/api/simulations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].reference").value("SIM-MVC-001"));
    }

    @Test
    @DisplayName("POST /api/simulations/{id}/convertir-tournee - Devrait convertir en tournée")
    void shouldConvertToTournee() throws Exception {
        ConvertSimulationTourneeRequestDTO req = ConvertSimulationTourneeRequestDTO.builder()
                .dateDepart(LocalDateTime.now().plusDays(1))
                .build();

        TourneeSummaryDTO tournee = TourneeSummaryDTO.builder()
                .id(10L)
                .reference("TRN-SIM-MVC-001")
                .statut("BROUILLON")
                .build();

        when(simulationService.convertToTournee(eq(1L), any(ConvertSimulationTourneeRequestDTO.class)))
                .thenReturn(tournee);

        mockMvc.perform(post("/api/simulations/1/convertir-tournee")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.statut").value("BROUILLON"));
    }

    @Test
    @DisplayName("DELETE /api/simulations/{id} - Devrait retourner 204 No Content")
    void shouldDeleteSimulation() throws Exception {
        mockMvc.perform(delete("/api/simulations/1"))
                .andExpect(status().isNoContent());
    }
}
