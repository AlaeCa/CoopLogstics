package com.cooplogistic.chauffeur.service;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import com.cooplogistic.chauffeur.entity.Chauffeur;
import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import com.cooplogistic.chauffeur.exception.DuplicateResourceException;
import com.cooplogistic.chauffeur.exception.ResourceNotFoundException;
import com.cooplogistic.chauffeur.mapper.ChauffeurMapper;
import com.cooplogistic.chauffeur.repository.ChauffeurRepository;
import com.cooplogistic.chauffeur.service.impl.ChauffeurServiceImpl;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChauffeurServiceTest {

    @Mock
    private ChauffeurRepository chauffeurRepository;

    @Mock
    private com.cooplogistic.chauffeur.repository.DisponibiliteRepository disponibiliteRepository;

    @Mock
    private ChauffeurMapper chauffeurMapper;

    @InjectMocks
    private ChauffeurServiceImpl chauffeurService;

    private ChauffeurRequestDTO requestDTO;
    private ChauffeurResponseDTO responseDTO;
    private ChauffeurDetailResponseDTO detailResponseDTO;
    private Chauffeur chauffeurEntity;

    @BeforeEach
    void setUp() {
        requestDTO = ChauffeurRequestDTO.builder()
                .keycloakId("kc-uuid-12345")
                .nom("Ahmed Benali")
                .telephone("+212600112233")
                .numeroPermis("PERMIS-MA-998877")
                .statut(StatutChauffeur.ACTIF)
                .build();

        chauffeurEntity = Chauffeur.builder()
                .id(1L)
                .keycloakId("kc-uuid-12345")
                .nom("Ahmed Benali")
                .telephone("+212600112233")
                .numeroPermis("PERMIS-MA-998877")
                .statut(StatutChauffeur.ACTIF)
                .disponibilites(new ArrayList<>())
                .build();

        responseDTO = ChauffeurResponseDTO.builder()
                .id(1L)
                .keycloakId("kc-uuid-12345")
                .nom("Ahmed Benali")
                .telephone("+212600112233")
                .numeroPermis("PERMIS-MA-998877")
                .statut(StatutChauffeur.ACTIF)
                .build();

        detailResponseDTO = ChauffeurDetailResponseDTO.builder()
                .id(1L)
                .keycloakId("kc-uuid-12345")
                .nom("Ahmed Benali")
                .telephone("+212600112233")
                .numeroPermis("PERMIS-MA-998877")
                .statut(StatutChauffeur.ACTIF)
                .disponibilites(new ArrayList<>())
                .build();
    }

    @Test
    @DisplayName("Devrait créer un chauffeur avec succès")
    void shouldCreateChauffeurSuccessfully() {
        when(chauffeurRepository.existsByKeycloakId(requestDTO.getKeycloakId())).thenReturn(false);
        when(chauffeurRepository.existsByNumeroPermis(requestDTO.getNumeroPermis())).thenReturn(false);
        when(chauffeurMapper.toEntity(requestDTO)).thenReturn(chauffeurEntity);
        when(chauffeurRepository.save(chauffeurEntity)).thenReturn(chauffeurEntity);
        when(chauffeurMapper.toResponseDTO(chauffeurEntity)).thenReturn(responseDTO);

        ChauffeurResponseDTO result = chauffeurService.createChauffeur(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getNom()).isEqualTo("Ahmed Benali");
        verify(chauffeurRepository).save(any(Chauffeur.class));
    }

    @Test
    @DisplayName("Devrait lancer DuplicateResourceException si Keycloak ID existe déjà")
    void shouldThrowDuplicateExceptionWhenKeycloakIdExists() {
        when(chauffeurRepository.existsByKeycloakId(requestDTO.getKeycloakId())).thenReturn(true);

        assertThatThrownBy(() -> chauffeurService.createChauffeur(requestDTO))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Keycloak ID");

        verify(chauffeurRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait lancer DuplicateResourceException si le numéro de permis existe déjà")
    void shouldThrowDuplicateExceptionWhenNumeroPermisExists() {
        when(chauffeurRepository.existsByKeycloakId(requestDTO.getKeycloakId())).thenReturn(false);
        when(chauffeurRepository.existsByNumeroPermis(requestDTO.getNumeroPermis())).thenReturn(true);

        assertThatThrownBy(() -> chauffeurService.createChauffeur(requestDTO))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("numéro de permis");

        verify(chauffeurRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait récupérer un chauffeur par son ID")
    void shouldGetChauffeurById() {
        when(chauffeurRepository.findById(1L)).thenReturn(Optional.of(chauffeurEntity));
        when(disponibiliteRepository.findByChauffeurId(1L)).thenReturn(Collections.emptyList());
        when(chauffeurMapper.toDetailResponseDTO(chauffeurEntity, Collections.emptyList())).thenReturn(detailResponseDTO);

        ChauffeurDetailResponseDTO result = chauffeurService.getChauffeurById(1L);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(1L);
        verify(chauffeurRepository).findById(1L);
    }

    @Test
    @DisplayName("Devrait lancer ResourceNotFoundException si l'ID n'existe pas")
    void shouldThrowNotFoundWhenChauffeurDoesNotExist() {
        when(chauffeurRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> chauffeurService.getChauffeurById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    @DisplayName("Devrait récupérer tous les chauffeurs avec pagination")
    void shouldGetAllChauffeursPaginated() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Chauffeur> chauffeurPage = new PageImpl<>(List.of(chauffeurEntity));
        when(chauffeurRepository.findAll(pageable)).thenReturn(chauffeurPage);
        when(chauffeurMapper.toResponseDTO(chauffeurEntity)).thenReturn(responseDTO);

        Page<ChauffeurResponseDTO> result = chauffeurService.getAllChauffeurs(pageable);

        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        verify(chauffeurRepository).findAll(pageable);
    }

    @Test
    @DisplayName("Devrait mettre à jour un chauffeur existant")
    void shouldUpdateChauffeurSuccessfully() {
        when(chauffeurRepository.findById(1L)).thenReturn(Optional.of(chauffeurEntity));
        doNothing().when(chauffeurMapper).updateEntityFromDTO(requestDTO, chauffeurEntity);
        when(chauffeurRepository.save(chauffeurEntity)).thenReturn(chauffeurEntity);
        when(chauffeurMapper.toResponseDTO(chauffeurEntity)).thenReturn(responseDTO);

        ChauffeurResponseDTO result = chauffeurService.updateChauffeur(1L, requestDTO);

        assertThat(result).isNotNull();
        verify(chauffeurRepository).save(chauffeurEntity);
    }

    @Test
    @DisplayName("Devrait supprimer un chauffeur existant")
    void shouldDeleteChauffeurSuccessfully() {
        when(chauffeurRepository.findById(1L)).thenReturn(Optional.of(chauffeurEntity));
        doNothing().when(chauffeurRepository).delete(chauffeurEntity);

        chauffeurService.deleteChauffeur(1L);

        verify(chauffeurRepository).delete(chauffeurEntity);
    }
}
