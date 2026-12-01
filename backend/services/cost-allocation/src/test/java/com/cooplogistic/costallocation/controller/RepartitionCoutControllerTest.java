package com.cooplogistic.costallocation.controller;

import com.cooplogistic.costallocation.dto.*;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import com.cooplogistic.costallocation.service.RepartitionCoutService;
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
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RepartitionCoutController.class)
class RepartitionCoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private RepartitionCoutService repartitionCoutService;

    @Test
    @DisplayName("POST /api/repartitions-cout/tournee/{id}/calculer - Devrait retourner 201 Created")
    void shouldCalculerRepartition() throws Exception {
        CalculRepartitionRequestDTO req = CalculRepartitionRequestDTO.builder()
                .methode(MethodeRepartition.PRORATA_POIDS)
                .build();

        TourneeRepartitionSummaryDTO summary = TourneeRepartitionSummaryDTO.builder()
                .tourneeId(1L)
                .referenceTournee("TRN-001")
                .coutTotal(new BigDecimal("1000.00"))
                .methode(MethodeRepartition.PRORATA_POIDS)
                .nombreCooperatives(2)
                .repartitions(List.of(
                        RepartitionCoutResponseDTO.builder()
                                .id(1L)
                                .tourneeId(1L)
                                .cooperativeId(10L)
                                .montant(new BigDecimal("600.00"))
                                .pourcentage(new BigDecimal("60.00"))
                                .methode(MethodeRepartition.PRORATA_POIDS)
                                .build()
                ))
                .build();

        when(repartitionCoutService.calculerRepartition(eq(1L), any(CalculRepartitionRequestDTO.class)))
                .thenReturn(summary);

        mockMvc.perform(post("/api/repartitions-cout/tournee/1/calculer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tourneeId").value(1L))
                .andExpect(jsonPath("$.coutTotal").value(1000.00))
                .andExpect(jsonPath("$.repartitions[0].montant").value(600.00));
    }

    @Test
    @DisplayName("GET /api/repartitions-cout/cooperative/{id} - Devrait retourner une page")
    void shouldGetByCooperative() throws Exception {
        RepartitionCoutResponseDTO dto = RepartitionCoutResponseDTO.builder()
                .id(1L)
                .tourneeId(1L)
                .cooperativeId(10L)
                .montant(new BigDecimal("600.00"))
                .pourcentage(new BigDecimal("60.00"))
                .methode(MethodeRepartition.PRORATA_POIDS)
                .build();

        when(repartitionCoutService.getRepartitionsByCooperative(eq(10L), any(), any()))
                .thenReturn(new PageImpl<>(List.of(dto)));

        mockMvc.perform(get("/api/repartitions-cout/cooperative/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].cooperativeId").value(10L));
    }

    @Test
    @DisplayName("DELETE /api/repartitions-cout/tournee/{id} - Devrait retourner 204 No Content")
    void shouldDeleteByTourneeId() throws Exception {
        mockMvc.perform(delete("/api/repartitions-cout/tournee/1"))
                .andExpect(status().isNoContent());
    }
}
