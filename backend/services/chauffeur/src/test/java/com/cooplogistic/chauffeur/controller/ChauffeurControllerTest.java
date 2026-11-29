package com.cooplogistic.chauffeur.controller;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import com.cooplogistic.chauffeur.exception.DuplicateResourceException;
import com.cooplogistic.chauffeur.exception.ResourceNotFoundException;
import com.cooplogistic.chauffeur.service.ChauffeurService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ChauffeurController.class)
class ChauffeurControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ChauffeurService chauffeurService;

    private ChauffeurRequestDTO requestDTO;
    private ChauffeurResponseDTO responseDTO;
    private ChauffeurDetailResponseDTO detailResponseDTO;

    @BeforeEach
    void setUp() {
        requestDTO = ChauffeurRequestDTO.builder()
                .keycloakId("kc-uuid-999")
                .nom("Youssef Alami")
                .telephone("+212611223344")
                .numeroPermis("PERMIS-YA-123")
                .statut(StatutChauffeur.ACTIF)
                .build();

        responseDTO = ChauffeurResponseDTO.builder()
                .id(1L)
                .keycloakId("kc-uuid-999")
                .nom("Youssef Alami")
                .telephone("+212611223344")
                .numeroPermis("PERMIS-YA-123")
                .statut(StatutChauffeur.ACTIF)
                .build();

        detailResponseDTO = ChauffeurDetailResponseDTO.builder()
                .id(1L)
                .keycloakId("kc-uuid-999")
                .nom("Youssef Alami")
                .telephone("+212611223344")
                .numeroPermis("PERMIS-YA-123")
                .statut(StatutChauffeur.ACTIF)
                .disponibilites(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("POST /api/chauffeurs - Devrait créer un chauffeur (201 Created)")
    void shouldCreateChauffeur() throws Exception {
        when(chauffeurService.createChauffeur(any(ChauffeurRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/chauffeurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nom").value("Youssef Alami"))
                .andExpect(jsonPath("$.keycloakId").value("kc-uuid-999"));
    }

    @Test
    @DisplayName("POST /api/chauffeurs - Devrait retourner 400 si validation échoue")
    void shouldReturnBadRequestWhenValidationFails() throws Exception {
        ChauffeurRequestDTO invalidRequest = ChauffeurRequestDTO.builder()
                .keycloakId("") // blank
                .nom("") // blank
                .build();

        mockMvc.perform(post("/api/chauffeurs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").exists());
    }

    @Test
    @DisplayName("GET /api/chauffeurs - Devrait retourner la liste paginée (200 OK)")
    void shouldGetAllChauffeurs() throws Exception {
        Page<ChauffeurResponseDTO> page = new PageImpl<>(List.of(responseDTO));
        when(chauffeurService.getAllChauffeurs(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/chauffeurs")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].nom").value("Youssef Alami"));
    }

    @Test
    @DisplayName("GET /api/chauffeurs/{id} - Devrait retourner le détail d'un chauffeur (200 OK)")
    void shouldGetChauffeurById() throws Exception {
        when(chauffeurService.getChauffeurById(1L)).thenReturn(detailResponseDTO);

        mockMvc.perform(get("/api/chauffeurs/1")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.nom").value("Youssef Alami"));
    }

    @Test
    @DisplayName("GET /api/chauffeurs/{id} - Devrait retourner 404 si introuvable")
    void shouldReturnNotFoundWhenChauffeurDoesNotExist() throws Exception {
        when(chauffeurService.getChauffeurById(99L)).thenThrow(new ResourceNotFoundException("Chauffeur introuvable"));

        mockMvc.perform(get("/api/chauffeurs/99")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Chauffeur introuvable"));
    }

    @Test
    @DisplayName("PUT /api/chauffeurs/{id} - Devrait mettre à jour un chauffeur (200 OK)")
    void shouldUpdateChauffeur() throws Exception {
        when(chauffeurService.updateChauffeur(eq(1L), any(ChauffeurRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(put("/api/chauffeurs/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L));
    }

    @Test
    @DisplayName("DELETE /api/chauffeurs/{id} - Devrait supprimer un chauffeur (204 No Content)")
    void shouldDeleteChauffeur() throws Exception {
        doNothing().when(chauffeurService).deleteChauffeur(1L);

        mockMvc.perform(delete("/api/chauffeurs/1"))
                .andExpect(status().isNoContent());
    }
}
