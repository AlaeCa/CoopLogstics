package com.cooplogistc.service;

import com.cooplogistc.dto.VehiculeRequestDTO;
import com.cooplogistc.dto.VehiculeResponseDTO;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceConflictException;
import com.cooplogistc.exception.ResourceNotFoundException;
import com.cooplogistc.mapper.VehiculeMapper;
import com.cooplogistc.repository.AffectationVehiculeRepository;
import com.cooplogistc.repository.VehiculeRepository;
import com.cooplogistc.service.impl.VehiculeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehiculeServiceTest {

    @Mock
    private VehiculeRepository vehiculeRepository;

    @Mock
    private AffectationVehiculeRepository affectationVehiculeRepository;

    @Mock
    private VehiculeMapper vehiculeMapper;

    @InjectMocks
    private VehiculeServiceImpl vehiculeService;

    private Vehicule vehicule;
    private VehiculeRequestDTO requestDTO;
    private VehiculeResponseDTO responseDTO;

    @BeforeEach
    void setUp() {
        vehicule = Vehicule.builder()
                .id(1L)
                .immatriculation("12345-A-1")
                .type(VehiculeType.CAMION)
                .capaciteKg(BigDecimal.valueOf(5000.0))
                .capaciteM3(BigDecimal.valueOf(25.0))
                .statut(VehiculeStatut.DISPONIBLE)
                .consommation(BigDecimal.valueOf(18.5))
                .build();

        requestDTO = VehiculeRequestDTO.builder()
                .immatriculation("12345-A-1")
                .type(VehiculeType.CAMION)
                .capaciteKg(BigDecimal.valueOf(5000.0))
                .capaciteM3(BigDecimal.valueOf(25.0))
                .statut(VehiculeStatut.DISPONIBLE)
                .consommation(BigDecimal.valueOf(18.5))
                .build();

        responseDTO = VehiculeResponseDTO.builder()
                .id(1L)
                .immatriculation("12345-A-1")
                .type(VehiculeType.CAMION)
                .capaciteKg(BigDecimal.valueOf(5000.0))
                .capaciteM3(BigDecimal.valueOf(25.0))
                .statut(VehiculeStatut.DISPONIBLE)
                .consommation(BigDecimal.valueOf(18.5))
                .build();
    }

    @Test
    @DisplayName("Devrait créer un véhicule avec succès")
    void shouldCreateVehiculeSuccessfully() {
        when(vehiculeRepository.existsByImmatriculation("12345-A-1")).thenReturn(false);
        when(vehiculeMapper.toEntity(requestDTO)).thenReturn(vehicule);
        when(vehiculeRepository.save(vehicule)).thenReturn(vehicule);
        when(vehiculeMapper.toDTO(vehicule)).thenReturn(responseDTO);

        VehiculeResponseDTO result = vehiculeService.createVehicule(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getImmatriculation()).isEqualTo("12345-A-1");
        verify(vehiculeRepository).save(vehicule);
    }

    @Test
    @DisplayName("Devrait lancer ResourceConflictException si l'immatriculation existe déjà")
    void shouldThrowExceptionWhenImmatriculationExistsOnCreate() {
        when(vehiculeRepository.existsByImmatriculation("12345-A-1")).thenReturn(true);

        assertThatThrownBy(() -> vehiculeService.createVehicule(requestDTO))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("existe déjà");

        verify(vehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait récupérer un véhicule par son ID")
    void shouldGetVehiculeById() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(vehiculeMapper.toDTO(vehicule)).thenReturn(responseDTO);

        VehiculeResponseDTO result = vehiculeService.getVehiculeById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("Devrait lancer ResourceNotFoundException si le véhicule n'existe pas")
    void shouldThrowExceptionWhenVehiculeNotFoundById() {
        when(vehiculeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehiculeService.getVehiculeById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    @DisplayName("Devrait lister les véhicules avec pagination")
    void shouldGetAllVehiculesWithPagination() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Vehicule> page = new PageImpl<>(List.of(vehicule), pageable, 1);

        when(vehiculeRepository.findAll(pageable)).thenReturn(page);
        when(vehiculeMapper.toDTO(vehicule)).thenReturn(responseDTO);

        Page<VehiculeResponseDTO> result = vehiculeService.getAllVehicules(null, null, pageable);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getImmatriculation()).isEqualTo("12345-A-1");
    }

    @Test
    @DisplayName("Devrait mettre à jour un véhicule existant")
    void shouldUpdateVehiculeSuccessfully() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(vehiculeRepository.existsByImmatriculationAndIdNot("12345-A-1", 1L)).thenReturn(false);
        when(vehiculeRepository.save(vehicule)).thenReturn(vehicule);
        when(vehiculeMapper.toDTO(vehicule)).thenReturn(responseDTO);

        VehiculeResponseDTO result = vehiculeService.updateVehicule(1L, requestDTO);

        assertThat(result).isNotNull();
        verify(vehiculeMapper).updateEntityFromDTO(requestDTO, vehicule);
        verify(vehiculeRepository).save(vehicule);
    }

    @Test
    @DisplayName("Devrait supprimer un véhicule sans affectations actives")
    void shouldDeleteVehiculeSuccessfully() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), isNull(), isNull())).thenReturn(false);

        vehiculeService.deleteVehicule(1L);

        verify(vehiculeRepository).delete(vehicule);
    }

    @Test
    @DisplayName("Devrait refuser la suppression si des affectations actives existent")
    void shouldThrowExceptionWhenDeletingVehiculeWithActiveAffectations() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), isNull(), isNull())).thenReturn(true);

        assertThatThrownBy(() -> vehiculeService.deleteVehicule(1L))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Impossible de supprimer");

        verify(vehiculeRepository, never()).delete(any());
    }
}
