package com.cooplogistc.controller;

import com.cooplogistc.dto.VehiculeRequestDTO;
import com.cooplogistc.dto.VehiculeResponseDTO;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import com.cooplogistc.exception.GlobalExceptionHandler;
import com.cooplogistc.exception.ResourceNotFoundException;
import com.cooplogistc.service.AffectationVehiculeService;
import com.cooplogistc.service.MaintenanceService;
import com.cooplogistc.service.VehiculeService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VehiculeControllerTest {

    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private VehiculeService vehiculeService;

    @Mock
    private MaintenanceService maintenanceService;

    @Mock
    private AffectationVehiculeService affectationVehiculeService;

    @InjectMocks
    private VehiculeController vehiculeController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(vehiculeController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("POST /api/vehicules - Devrait créer un véhicule et retourner 201 Created")
    void shouldCreateVehicule() throws Exception {
        VehiculeRequestDTO requestDTO = VehiculeRequestDTO.builder()
                .immatriculation("12345-B-26")
                .type(VehiculeType.FOURGON)
                .capaciteKg(BigDecimal.valueOf(1500.0))
                .capaciteM3(BigDecimal.valueOf(12.0))
                .statut(VehiculeStatut.DISPONIBLE)
                .consommation(BigDecimal.valueOf(8.5))
                .build();

        VehiculeResponseDTO responseDTO = VehiculeResponseDTO.builder()
                .id(1L)
                .immatriculation("12345-B-26")
                .type(VehiculeType.FOURGON)
                .capaciteKg(BigDecimal.valueOf(1500.0))
                .capaciteM3(BigDecimal.valueOf(12.0))
                .statut(VehiculeStatut.DISPONIBLE)
                .consommation(BigDecimal.valueOf(8.5))
                .build();

        when(vehiculeService.createVehicule(any(VehiculeRequestDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestDTO)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/vehicules/1"))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.immatriculation").value("12345-B-26"))
                .andExpect(jsonPath("$.type").value("FOURGON"));
    }

    @Test
    @DisplayName("GET /api/vehicules/{id} - Devrait retourner 200 OK")
    void shouldGetVehiculeById() throws Exception {
        VehiculeResponseDTO responseDTO = VehiculeResponseDTO.builder()
                .id(1L)
                .immatriculation("12345-B-26")
                .type(VehiculeType.FOURGON)
                .capaciteKg(BigDecimal.valueOf(1500.0))
                .capaciteM3(BigDecimal.valueOf(12.0))
                .statut(VehiculeStatut.DISPONIBLE)
                .consommation(BigDecimal.valueOf(8.5))
                .build();

        when(vehiculeService.getVehiculeById(1L)).thenReturn(responseDTO);

        mockMvc.perform(get("/api/vehicules/{id}", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.immatriculation").value("12345-B-26"));
    }

    @Test
    @DisplayName("GET /api/vehicules/{id} - Devrait retourner 404 NOT FOUND si inexistant")
    void shouldReturn404WhenNotFound() throws Exception {
        when(vehiculeService.getVehiculeById(99L))
                .thenThrow(new ResourceNotFoundException("Véhicule introuvable avec l'ID : 99"));

        mockMvc.perform(get("/api/vehicules/{id}", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Véhicule introuvable avec l'ID : 99"));
    }

    @Test
    @DisplayName("DELETE /api/vehicules/{id} - Devrait retourner 204 No Content")
    void shouldDeleteVehicule() throws Exception {
        doNothing().when(vehiculeService).deleteVehicule(1L);

        mockMvc.perform(delete("/api/vehicules/{id}", 1L))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("POST /api/vehicules - Validation d'erreur avec champs obligatoires manquants")
    void shouldReturn400WhenValidationFails() throws Exception {
        VehiculeRequestDTO invalidDTO = new VehiculeRequestDTO();

        mockMvc.perform(post("/api/vehicules")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").isMap());
    }
}
