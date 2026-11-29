package com.cooplogistc.service;

import com.cooplogistc.dto.AffectationVehiculeRequestDTO;
import com.cooplogistc.dto.AffectationVehiculeResponseDTO;
import com.cooplogistc.entity.AffectationVehicule;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.AffectationStatut;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceConflictException;
import com.cooplogistc.mapper.AffectationVehiculeMapper;
import com.cooplogistc.repository.AffectationVehiculeRepository;
import com.cooplogistc.repository.VehiculeRepository;
import com.cooplogistc.service.impl.AffectationVehiculeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AffectationVehiculeServiceTest {

    @Mock
    private AffectationVehiculeRepository affectationVehiculeRepository;

    @Mock
    private VehiculeRepository vehiculeRepository;

    @Mock
    private AffectationVehiculeMapper affectationVehiculeMapper;

    @InjectMocks
    private AffectationVehiculeServiceImpl affectationVehiculeService;

    private Vehicule vehicule;
    private AffectationVehicule affectation;
    private AffectationVehiculeRequestDTO requestDTO;
    private AffectationVehiculeResponseDTO responseDTO;

    @BeforeEach
    void setUp() {
        vehicule = Vehicule.builder()
                .id(1L)
                .immatriculation("12345-A-1")
                .statut(VehiculeStatut.DISPONIBLE)
                .build();

        LocalDateTime now = LocalDateTime.now();
        affectation = AffectationVehicule.builder()
                .id(100L)
                .vehicule(vehicule)
                .chauffeurId(5L)
                .dateDebut(now)
                .dateFin(now.plusDays(2))
                .statut(AffectationStatut.ACTIVE)
                .build();

        requestDTO = AffectationVehiculeRequestDTO.builder()
                .vehiculeId(1L)
                .chauffeurId(5L)
                .dateDebut(now)
                .dateFin(now.plusDays(2))
                .statut(AffectationStatut.ACTIVE)
                .build();

        responseDTO = AffectationVehiculeResponseDTO.builder()
                .id(100L)
                .vehiculeId(1L)
                .vehiculeImmatriculation("12345-A-1")
                .chauffeurId(5L)
                .dateDebut(now)
                .dateFin(now.plusDays(2))
                .statut(AffectationStatut.ACTIVE)
                .build();
    }

    @Test
    @DisplayName("Devrait créer une affectation avec succès et passer le véhicule en EN_COURSE")
    void shouldCreateAffectationSuccessfully() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), any(), isNull())).thenReturn(false);
        when(affectationVehiculeRepository.hasOverlappingAffectationForChauffeur(
                eq(5L), any(), any(), any(), isNull())).thenReturn(false);
        when(affectationVehiculeMapper.toEntity(requestDTO, vehicule)).thenReturn(affectation);
        when(affectationVehiculeRepository.save(affectation)).thenReturn(affectation);
        when(affectationVehiculeMapper.toDTO(affectation)).thenReturn(responseDTO);

        AffectationVehiculeResponseDTO result = affectationVehiculeService.createAffectation(requestDTO);

        assertThat(result).isNotNull();
        assertThat(vehicule.getStatut()).isEqualTo(VehiculeStatut.EN_COURSE);
        verify(vehiculeRepository).save(vehicule);
        verify(affectationVehiculeRepository).save(affectation);
    }

    @Test
    @DisplayName("Devrait refuser l'affectation si le véhicule est hors service")
    void shouldThrowExceptionWhenVehiculeHorsService() {
        vehicule.setStatut(VehiculeStatut.HORS_SERVICE);
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));

        assertThatThrownBy(() -> affectationVehiculeService.createAffectation(requestDTO))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("hors service");

        verify(affectationVehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait rejeter l'affectation si chevauchement détecté pour le véhicule")
    void shouldThrowExceptionWhenVehiculeHasOverlappingAffectation() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), any(), isNull())).thenReturn(true);

        assertThatThrownBy(() -> affectationVehiculeService.createAffectation(requestDTO))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("véhicule a déjà une affectation");

        verify(affectationVehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait rejeter l'affectation si chevauchement détecté pour le chauffeur")
    void shouldThrowExceptionWhenChauffeurHasOverlappingAffectation() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), any(), isNull())).thenReturn(false);
        when(affectationVehiculeRepository.hasOverlappingAffectationForChauffeur(
                eq(5L), any(), any(), any(), isNull())).thenReturn(true);

        assertThatThrownBy(() -> affectationVehiculeService.createAffectation(requestDTO))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("chauffeur a déjà une affectation");

        verify(affectationVehiculeRepository, never()).save(any());
    }
}
