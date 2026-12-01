package com.cooplogistic.tournee.controller;

import com.cooplogistic.tournee.dto.*;
import com.cooplogistic.tournee.enums.StatutTournee;
import com.cooplogistic.tournee.enums.TypeArret;
import com.cooplogistic.tournee.service.TourneeService;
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

@WebMvcTest(TourneeController.class)
class TourneeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TourneeService tourneeService;

    @Test
    @DisplayName("POST /api/tournees - Devrait créer une tournée et retourner 201 Created")
    void shouldCreateTournee() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        TourneeRequestDTO requestDTO = TourneeRequestDTO.builder()
                .reference("TRN-TEST-001")
                .dateDepart(now.plusDays(1))
                .dateFin(now.plusDays(2))
                .distanceTotale(BigDecimal.valueOf(100.0))
                .coutTotal(BigDecimal.valueOf(1500.0))
                .build();

        TourneeResponseDTO responseDTO = TourneeResponseDTO.builder()
                .id(1L)
                .reference("TRN-TEST-001")
                .dateDepart(now.plusDays(1))
                .dateFin(now.plusDays(2))
                .statut(StatutTournee.BROUILLON)
                .distanceTotale(BigDecimal.valueOf(100.0))
                .coutTotal(BigDecimal.valueOf(1500.0))
                .build();

        when(tourneeService.createTournee(any(TourneeRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/tournees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.reference").value("TRN-TEST-001"))
                .andExpect(jsonPath("$.statut").value("BROUILLON"));
    }

    @Test
    @DisplayName("GET /api/tournees/{id} - Devrait retourner le détail d'une tournée")
    void shouldGetTourneeById() throws Exception {
        TourneeDetailResponseDTO detailDTO = TourneeDetailResponseDTO.builder()
                .id(1L)
                .reference("TRN-TEST-001")
                .statut(StatutTournee.BROUILLON)
                .poidsTotalCharge(BigDecimal.ZERO)
                .volumeTotalCharge(BigDecimal.ZERO)
                .arrets(List.of())
                .commandes(List.of())
                .validations(List.of())
                .build();

        when(tourneeService.getTourneeById(1L)).thenReturn(detailDTO);

        mockMvc.perform(get("/api/tournees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.reference").value("TRN-TEST-001"));
    }

    @Test
    @DisplayName("POST /api/tournees/{id}/commandes - Devrait ajouter une commande")
    void shouldAddCommande() throws Exception {
        TourneeCommandeRequestDTO requestDTO = TourneeCommandeRequestDTO.builder()
                .commandeId(10L)
                .cooperativeId(2L)
                .poidsCharge(new BigDecimal("250.0"))
                .volumeCharge(new BigDecimal("3.5"))
                .build();

        TourneeCommandeResponseDTO responseDTO = TourneeCommandeResponseDTO.builder()
                .id(1L)
                .tourneeId(1L)
                .commandeId(10L)
                .cooperativeId(2L)
                .poidsCharge(new BigDecimal("250.0"))
                .volumeCharge(new BigDecimal("3.5"))
                .build();

        when(tourneeService.addCommande(eq(1L), any(TourneeCommandeRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/tournees/1/commandes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.commandeId").value(10L));
    }

    @Test
    @DisplayName("POST /api/tournees/{id}/arrets - Devrait ajouter un arrêt")
    void shouldAddArret() throws Exception {
        ArretRequestDTO requestDTO = ArretRequestDTO.builder()
                .ordre(1)
                .type(TypeArret.COLLECTE)
                .latitude(new BigDecimal("33.5731"))
                .longitude(new BigDecimal("-7.5898"))
                .heurePrevue(LocalDateTime.now().plusDays(1))
                .build();

        ArretResponseDTO responseDTO = ArretResponseDTO.builder()
                .id(1L)
                .tourneeId(1L)
                .ordre(1)
                .type(TypeArret.COLLECTE)
                .latitude(new BigDecimal("33.5731"))
                .longitude(new BigDecimal("-7.5898"))
                .build();

        when(tourneeService.addArret(eq(1L), any(ArretRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/tournees/1/arrets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.ordre").value(1));
    }
}
