package com.cooplogistic.chauffeur.service;

import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import com.cooplogistic.chauffeur.entity.Chauffeur;
import com.cooplogistic.chauffeur.entity.Disponibilite;
import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import com.cooplogistic.chauffeur.enums.StatutDisponibilite;
import com.cooplogistic.chauffeur.exception.DuplicateResourceException;
import com.cooplogistic.chauffeur.exception.InvalidDateRangeException;
import com.cooplogistic.chauffeur.exception.ResourceNotFoundException;
import com.cooplogistic.chauffeur.mapper.DisponibiliteMapper;
import com.cooplogistic.chauffeur.repository.ChauffeurRepository;
import com.cooplogistic.chauffeur.repository.DisponibiliteRepository;
import com.cooplogistic.chauffeur.service.impl.DisponibiliteServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DisponibiliteServiceTest {

    @Mock
    private DisponibiliteRepository disponibiliteRepository;

    @Mock
    private ChauffeurRepository chauffeurRepository;

    @Mock
    private DisponibiliteMapper disponibiliteMapper;

    @InjectMocks
    private DisponibiliteServiceImpl disponibiliteService;

    private Chauffeur chauffeur;
    private Disponibilite disponibilite;
    private DisponibiliteRequestDTO requestDTO;
    private DisponibiliteResponseDTO responseDTO;

    private LocalDateTime start;
    private LocalDateTime end;

    @BeforeEach
    void setUp() {
        start = LocalDateTime.of(2026, 12, 1, 8, 0);
        end = LocalDateTime.of(2026, 12, 1, 18, 0);

        chauffeur = Chauffeur.builder()
                .id(1L)
                .keycloakId("kc-1")
                .nom("Karim")
                .telephone("+212600000000")
                .numeroPermis("PERMIS-1")
                .statut(StatutChauffeur.ACTIF)
                .disponibilites(new ArrayList<>())
                .build();

        disponibilite = Disponibilite.builder()
                .id(10L)
                .chauffeur(chauffeur)
                .dateDebut(start)
                .dateFin(end)
                .statut(StatutDisponibilite.DISPONIBLE)
                .build();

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
    @DisplayName("Devrait créer une disponibilité avec succès")
    void shouldCreateDisponibiliteSuccessfully() {
        when(chauffeurRepository.findById(1L)).thenReturn(Optional.of(chauffeur));
        when(disponibiliteRepository.findOverlappingDisponibilites(1L, start, end)).thenReturn(Collections.emptyList());
        when(disponibiliteMapper.toEntity(requestDTO, chauffeur)).thenReturn(disponibilite);
        when(disponibiliteRepository.save(disponibilite)).thenReturn(disponibilite);
        when(disponibiliteMapper.toResponseDTO(disponibilite)).thenReturn(responseDTO);

        DisponibiliteResponseDTO result = disponibiliteService.createDisponibilite(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(10L);
        verify(disponibiliteRepository).save(disponibilite);
    }

    @Test
    @DisplayName("Devrait lancer InvalidDateRangeException si date début >= date fin")
    void shouldThrowInvalidDateRangeExceptionWhenDatesAreInvalid() {
        requestDTO.setDateDebut(end);
        requestDTO.setDateFin(start);

        assertThatThrownBy(() -> disponibiliteService.createDisponibilite(requestDTO))
                .isInstanceOf(InvalidDateRangeException.class);

        verify(disponibiliteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait lancer DuplicateResourceException si chevauchement détecté")
    void shouldThrowDuplicateWhenOverlappingExists() {
        when(chauffeurRepository.findById(1L)).thenReturn(Optional.of(chauffeur));
        when(disponibiliteRepository.findOverlappingDisponibilites(1L, start, end)).thenReturn(List.of(disponibilite));

        assertThatThrownBy(() -> disponibiliteService.createDisponibilite(requestDTO))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("chevauche");

        verify(disponibiliteRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait récupérer les disponibilités par Chauffeur ID")
    void shouldGetDisponibilitesByChauffeurId() {
        when(chauffeurRepository.existsById(1L)).thenReturn(true);
        when(disponibiliteRepository.findByChauffeurId(1L)).thenReturn(List.of(disponibilite));
        when(disponibiliteMapper.toResponseDTO(disponibilite)).thenReturn(responseDTO);

        List<DisponibiliteResponseDTO> result = disponibiliteService.getDisponibilitesByChauffeurId(1L);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(10L);
    }

    @Test
    @DisplayName("Devrait supprimer une disponibilité")
    void shouldDeleteDisponibilite() {
        when(disponibiliteRepository.findById(10L)).thenReturn(Optional.of(disponibilite));
        doNothing().when(disponibiliteRepository).delete(disponibilite);

        disponibiliteService.deleteDisponibilite(10L);

        verify(disponibiliteRepository).delete(disponibilite);
    }
}
