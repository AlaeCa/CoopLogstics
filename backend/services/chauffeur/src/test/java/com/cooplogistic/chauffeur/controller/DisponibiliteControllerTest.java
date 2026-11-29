package com.cooplogistic.chauffeur.controller;

import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import com.cooplogistic.chauffeur.enums.StatutDisponibilite;
import com.cooplogistic.chauffeur.service.DisponibiliteService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DisponibiliteController.class)
class DisponibiliteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DisponibiliteService disponibiliteService;

    private DisponibiliteRequestDTO requestDTO;
    private DisponibiliteResponseDTO responseDTO;

    @BeforeEach
    void setUp() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 1, 9, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 1, 17, 0);

        requestDTO = DisponibiliteRequestDTO.builder()
                .chauffeurId(1L)
                .dateDebut(start)
                .dateFin(end)
                .statut(StatutDisponibilite.DISPONIBLE)
                .build();

        responseDTO = DisponibiliteResponseDTO.builder()
                .id(10L)
                .chauffeurId(1L)
                .dateDebut(start)
                .dateFin(end)
                .statut(StatutDisponibilite.DISPONIBLE)
                .build();
    }

    @Test
    @DisplayName("POST /api/disponibilites - Devrait créer une disponibilité (201 Created)")
    void shouldCreateDisponibilite() throws Exception {
        when(disponibiliteService.createDisponibilite(any(DisponibiliteRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/disponibilites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10L))
                .andExpect(jsonPath("$.chauffeurId").value(1L))
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
    }

    @Test
    @DisplayName("GET /api/disponibilites/chauffeur/{chauffeurId} - Devrait retourner la liste (200 OK)")
    void shouldGetByChauffeurId() throws Exception {
        when(disponibiliteService.getDisponibilitesByChauffeurId(1L)).thenReturn(List.of(responseDTO));

        mockMvc.perform(get("/api/disponibilites/chauffeur/1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].chauffeurId").value(1L));
    }

    @Test
    @DisplayName("DELETE /api/disponibilites/{id} - Devrait supprimer (204 No Content)")
    void shouldDeleteDisponibilite() throws Exception {
        doNothing().when(disponibiliteService).deleteDisponibilite(10L);

        mockMvc.perform(delete("/api/disponibilites/10"))
                .andExpect(status().isNoContent());
    }
}
