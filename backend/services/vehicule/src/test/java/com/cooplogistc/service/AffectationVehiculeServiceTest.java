package com.cooplogistc.service;

import com.cooplogistc.client.ChauffeurClient;
import com.cooplogistc.client.dto.ChauffeurDTO;
import com.cooplogistc.client.dto.DisponibiliteDTO;
import com.cooplogistc.dto.AffectationVehiculeRequestDTO;
import com.cooplogistc.dto.AffectationVehiculeResponseDTO;
import com.cooplogistc.entity.AffectationVehicule;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.AffectationStatut;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceConflictException;
import com.cooplogistc.exception.ResourceNotFoundException;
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
import java.util.ArrayList;
import java.util.List;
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

    @Mock
    private ChauffeurClient chauffeurClient;

    @InjectMocks
    private AffectationVehiculeServiceImpl affectationVehiculeService;

    private Vehicule vehicule;
    private AffectationVehicule affectation;
    private AffectationVehiculeRequestDTO requestDTO;
    private AffectationVehiculeResponseDTO responseDTO;
    private ChauffeurDTO chauffeurDTO;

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

        chauffeurDTO = ChauffeurDTO.builder()
                .id(5L)
                .keycloakId("usr-5")
                .nom("Hassan Alami")
                .telephone("+212611223344")
                .numeroPermis("PERMIS-B-1234")
                .statut("ACTIF")
                .disponibilites(new ArrayList<>())
                .build();

        responseDTO = AffectationVehiculeResponseDTO.builder()
                .id(100L)
                .vehiculeId(1L)
                .vehiculeImmatriculation("12345-A-1")
                .chauffeurId(5L)
                .chauffeur(chauffeurDTO)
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
        when(chauffeurClient.getChauffeurById(5L)).thenReturn(chauffeurDTO);
        when(affectationVehiculeMapper.toEntity(requestDTO, vehicule)).thenReturn(affectation);
        when(affectationVehiculeRepository.save(affectation)).thenReturn(affectation);
        when(affectationVehiculeMapper.toDTO(affectation, chauffeurDTO)).thenReturn(responseDTO);

        AffectationVehiculeResponseDTO result = affectationVehiculeService.createAffectation(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getChauffeur()).isNotNull();
        assertThat(result.getChauffeur().getNom()).isEqualTo("Hassan Alami");
        assertThat(vehicule.getStatut()).isEqualTo(VehiculeStatut.EN_COURSE);
        verify(chauffeurClient).getChauffeurById(5L);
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
        verify(chauffeurClient, never()).getChauffeurById(any());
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
        verify(chauffeurClient, never()).getChauffeurById(any());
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
        verify(chauffeurClient, never()).getChauffeurById(any());
    }

    @Test
    @DisplayName("Devrait refuser l'affectation si le chauffeur est introuvable via OpenFeign")
    void shouldThrowExceptionWhenChauffeurNotFound() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), any(), isNull())).thenReturn(false);
        when(affectationVehiculeRepository.hasOverlappingAffectationForChauffeur(
                eq(5L), any(), any(), any(), isNull())).thenReturn(false);
        when(chauffeurClient.getChauffeurById(5L))
                .thenThrow(new ResourceNotFoundException("Chauffeur introuvable dans le service Chauffeur"));

        assertThatThrownBy(() -> affectationVehiculeService.createAffectation(requestDTO))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Chauffeur introuvable");

        verify(affectationVehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait refuser l'affectation si le chauffeur n'est pas actif (statut SUSPENDU ou INACTIF)")
    void shouldThrowExceptionWhenChauffeurNotActive() {
        chauffeurDTO.setStatut("SUSPENDU");
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), any(), isNull())).thenReturn(false);
        when(affectationVehiculeRepository.hasOverlappingAffectationForChauffeur(
                eq(5L), any(), any(), any(), isNull())).thenReturn(false);
        when(chauffeurClient.getChauffeurById(5L)).thenReturn(chauffeurDTO);

        assertThatThrownBy(() -> affectationVehiculeService.createAffectation(requestDTO))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("n'est pas actif");

        verify(affectationVehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait refuser l'affectation si le chauffeur a une indisponibilité ou congé sur la période")
    void shouldThrowExceptionWhenChauffeurIndisponible() {
        LocalDateTime now = requestDTO.getDateDebut();
        chauffeurDTO.getDisponibilites().add(DisponibiliteDTO.builder()
                .id(1L)
                .chauffeurId(5L)
                .dateDebut(now.minusHours(2))
                .dateFin(now.plusDays(1))
                .statut("EN_CONGE")
                .build());

        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(affectationVehiculeRepository.hasOverlappingAffectationForVehicule(
                eq(1L), any(), any(), any(), isNull())).thenReturn(false);
        when(affectationVehiculeRepository.hasOverlappingAffectationForChauffeur(
                eq(5L), any(), any(), any(), isNull())).thenReturn(false);
        when(chauffeurClient.getChauffeurById(5L)).thenReturn(chauffeurDTO);

        assertThatThrownBy(() -> affectationVehiculeService.createAffectation(requestDTO))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("n'est pas disponible sur la période demandée");

        verify(affectationVehiculeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait récupérer l'affectation par ID et l'enrichir avec les détails du chauffeur")
    void shouldGetAffectationByIdAndEnrichWithChauffeurDetails() {
        when(affectationVehiculeRepository.findById(100L)).thenReturn(Optional.of(affectation));
        when(chauffeurClient.getChauffeurById(5L)).thenReturn(chauffeurDTO);
        when(affectationVehiculeMapper.toDTO(affectation, chauffeurDTO)).thenReturn(responseDTO);

        AffectationVehiculeResponseDTO result = affectationVehiculeService.getAffectationById(100L);

        assertThat(result).isNotNull();
        assertThat(result.getChauffeur()).isNotNull();
        assertThat(result.getChauffeur().getNom()).isEqualTo("Hassan Alami");
        verify(chauffeurClient).getChauffeurById(5L);
    }

    @Test
    @DisplayName("Devrait récupérer l'affectation par ID même si chauffeur-service est indisponible (dégradation gracieuse)")
    void shouldGetAffectationByIdEvenWhenChauffeurServiceDown() {
        when(affectationVehiculeRepository.findById(100L)).thenReturn(Optional.of(affectation));
        when(chauffeurClient.getChauffeurById(5L)).thenThrow(new RuntimeException("Connection refused"));

        AffectationVehiculeResponseDTO responseWithoutChauffeur = AffectationVehiculeResponseDTO.builder()
                .id(100L)
                .vehiculeId(1L)
                .vehiculeImmatriculation("12345-A-1")
                .chauffeurId(5L)
                .chauffeur(null)
                .dateDebut(affectation.getDateDebut())
                .dateFin(affectation.getDateFin())
                .statut(AffectationStatut.ACTIVE)
                .build();
        when(affectationVehiculeMapper.toDTO(affectation, null)).thenReturn(responseWithoutChauffeur);

        AffectationVehiculeResponseDTO result = affectationVehiculeService.getAffectationById(100L);

        assertThat(result).isNotNull();
        assertThat(result.getChauffeur()).isNull();
        assertThat(result.getChauffeurId()).isEqualTo(5L);
        verify(chauffeurClient).getChauffeurById(5L);
    }
}
