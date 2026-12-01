package com.cooplogistic.tournee.service;

import com.cooplogistic.tournee.client.VehiculeClient;
import com.cooplogistic.tournee.client.dto.VehiculeDTO;
import com.cooplogistic.tournee.dto.*;
import com.cooplogistic.tournee.entity.Arret;
import com.cooplogistic.tournee.entity.Tournee;
import com.cooplogistic.tournee.entity.TourneeCommande;
import com.cooplogistic.tournee.entity.ValidationMutualisation;
import com.cooplogistic.tournee.enums.StatutTournee;
import com.cooplogistic.tournee.enums.StatutValidation;
import com.cooplogistic.tournee.enums.TypeArret;
import com.cooplogistic.tournee.exception.BusinessValidationException;
import com.cooplogistic.tournee.exception.ResourceConflictException;
import com.cooplogistic.tournee.exception.ResourceNotFoundException;
import com.cooplogistic.tournee.mapper.ArretMapper;
import com.cooplogistic.tournee.mapper.TourneeCommandeMapper;
import com.cooplogistic.tournee.mapper.TourneeMapper;
import com.cooplogistic.tournee.mapper.ValidationMutualisationMapper;
import com.cooplogistic.tournee.repository.ArretRepository;
import com.cooplogistic.tournee.repository.TourneeCommandeRepository;
import com.cooplogistic.tournee.repository.TourneeRepository;
import com.cooplogistic.tournee.repository.ValidationMutualisationRepository;
import com.cooplogistic.tournee.service.impl.TourneeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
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
class TourneeServiceTest {

    @Mock
    private TourneeRepository tourneeRepository;

    @Mock
    private ArretRepository arretRepository;

    @Mock
    private TourneeCommandeRepository tourneeCommandeRepository;

    @Mock
    private ValidationMutualisationRepository validationMutualisationRepository;

    @Mock
    private TourneeMapper tourneeMapper;

    @Mock
    private ArretMapper arretMapper;

    @Mock
    private TourneeCommandeMapper tourneeCommandeMapper;

    @Mock
    private ValidationMutualisationMapper validationMutualisationMapper;

    @Mock
    private VehiculeClient vehiculeClient;

    @InjectMocks
    private TourneeServiceImpl tourneeService;

    private Tournee tournee;
    private TourneeRequestDTO requestDTO;
    private TourneeResponseDTO responseDTO;

    @BeforeEach
    void setUp() {
        LocalDateTime now = LocalDateTime.now();

        tournee = Tournee.builder()
                .id(1L)
                .reference("TRN-2026-001")
                .vehiculeId(10L)
                .affectationId(20L)
                .dateDepart(now.plusDays(1))
                .dateFin(now.plusDays(2))
                .statut(StatutTournee.BROUILLON)
                .distanceTotale(BigDecimal.valueOf(150.5))
                .coutTotal(BigDecimal.valueOf(2500.0))
                .arrets(new ArrayList<>())
                .commandes(new ArrayList<>())
                .validations(new ArrayList<>())
                .build();

        requestDTO = TourneeRequestDTO.builder()
                .reference("TRN-2026-001")
                .vehiculeId(10L)
                .affectationId(20L)
                .dateDepart(now.plusDays(1))
                .dateFin(now.plusDays(2))
                .distanceTotale(BigDecimal.valueOf(150.5))
                .coutTotal(BigDecimal.valueOf(2500.0))
                .build();

        responseDTO = TourneeResponseDTO.builder()
                .id(1L)
                .reference("TRN-2026-001")
                .vehiculeId(10L)
                .affectationId(20L)
                .dateDepart(now.plusDays(1))
                .dateFin(now.plusDays(2))
                .statut(StatutTournee.BROUILLON)
                .distanceTotale(BigDecimal.valueOf(150.5))
                .coutTotal(BigDecimal.valueOf(2500.0))
                .build();
    }

    @Test
    @DisplayName("Devrait créer une tournée avec succès")
    void shouldCreateTourneeSuccessfully() {
        when(tourneeRepository.existsByReference("TRN-2026-001")).thenReturn(false);
        when(tourneeMapper.toEntity(requestDTO)).thenReturn(tournee);
        when(tourneeRepository.save(tournee)).thenReturn(tournee);
        when(tourneeMapper.toDTO(tournee)).thenReturn(responseDTO);

        TourneeResponseDTO result = tourneeService.createTournee(requestDTO);

        assertThat(result).isNotNull();
        assertThat(result.getReference()).isEqualTo("TRN-2026-001");
        verify(tourneeRepository).save(tournee);
    }

    @Test
    @DisplayName("Devrait refuser la création si la référence existe déjà")
    void shouldThrowExceptionWhenReferenceAlreadyExists() {
        when(tourneeRepository.existsByReference("TRN-2026-001")).thenReturn(true);

        assertThatThrownBy(() -> tourneeService.createTournee(requestDTO))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("existe déjà");

        verify(tourneeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait refuser la création si dateFin < dateDepart")
    void shouldThrowExceptionWhenDateFinBeforeDateDepart() {
        requestDTO.setDateFin(requestDTO.getDateDepart().minusDays(1));

        assertThatThrownBy(() -> tourneeService.createTournee(requestDTO))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("date de fin ne peut pas être antérieure");

        verify(tourneeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait ajouter un arrêt à une tournée avec succès")
    void shouldAddArretSuccessfully() {
        ArretRequestDTO arretDTO = ArretRequestDTO.builder()
                .ordre(1)
                .type(TypeArret.COLLECTE)
                .latitude(new BigDecimal("33.5731"))
                .longitude(new BigDecimal("-7.5898"))
                .heurePrevue(LocalDateTime.now().plusDays(1))
                .build();

        Arret arret = Arret.builder()
                .id(100L)
                .tournee(tournee)
                .ordre(1)
                .type(TypeArret.COLLECTE)
                .latitude(new BigDecimal("33.5731"))
                .longitude(new BigDecimal("-7.5898"))
                .heurePrevue(LocalDateTime.now().plusDays(1))
                .build();

        ArretResponseDTO arretResponseDTO = ArretResponseDTO.builder()
                .id(100L)
                .tourneeId(1L)
                .ordre(1)
                .type(TypeArret.COLLECTE)
                .build();

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(arretRepository.existsByTourneeIdAndOrdre(1L, 1)).thenReturn(false);
        when(arretMapper.toEntity(arretDTO, tournee)).thenReturn(arret);
        when(arretRepository.save(arret)).thenReturn(arret);
        when(arretMapper.toDTO(arret)).thenReturn(arretResponseDTO);

        ArretResponseDTO result = tourneeService.addArret(1L, arretDTO);

        assertThat(result).isNotNull();
        assertThat(result.getOrdre()).isEqualTo(1);
        verify(arretRepository).save(arret);
    }

    @Test
    @DisplayName("Devrait refuser un arrêt si l'ordre est déjà utilisé")
    void shouldThrowExceptionWhenArretOrdreConflict() {
        ArretRequestDTO arretDTO = ArretRequestDTO.builder()
                .ordre(1)
                .type(TypeArret.COLLECTE)
                .latitude(new BigDecimal("33.5731"))
                .longitude(new BigDecimal("-7.5898"))
                .heurePrevue(LocalDateTime.now().plusDays(1))
                .build();

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(arretRepository.existsByTourneeIdAndOrdre(1L, 1)).thenReturn(true);

        assertThatThrownBy(() -> tourneeService.addArret(1L, arretDTO))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("Un arrêt avec l'ordre 1 existe déjà");

        verify(arretRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait ajouter une commande à une tournée avec succès")
    void shouldAddCommandeSuccessfully() {
        TourneeCommandeRequestDTO commandeDTO = TourneeCommandeRequestDTO.builder()
                .commandeId(500L)
                .cooperativeId(2L)
                .poidsCharge(new BigDecimal("100.0"))
                .volumeCharge(new BigDecimal("2.5"))
                .build();

        TourneeCommande commande = TourneeCommande.builder()
                .id(10L)
                .tournee(tournee)
                .commandeId(500L)
                .cooperativeId(2L)
                .poidsCharge(new BigDecimal("100.0"))
                .volumeCharge(new BigDecimal("2.5"))
                .build();

        TourneeCommandeResponseDTO cmdResponseDTO = TourneeCommandeResponseDTO.builder()
                .id(10L)
                .tourneeId(1L)
                .commandeId(500L)
                .cooperativeId(2L)
                .build();

        VehiculeDTO vehiculeDTO = VehiculeDTO.builder()
                .id(10L)
                .immatriculation("12345-A-1")
                .capaciteKg(new BigDecimal("1000.0"))
                .capaciteM3(new BigDecimal("15.0"))
                .build();

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(tourneeCommandeRepository.existsByTourneeIdAndCommandeId(1L, 500L)).thenReturn(false);
        when(tourneeCommandeRepository.existsActiveAssignmentForCommande(eq(500L), any(), eq(1L))).thenReturn(false);
        when(vehiculeClient.getVehiculeById(10L)).thenReturn(vehiculeDTO);
        when(tourneeCommandeRepository.sumPoidsChargeByTourneeId(1L)).thenReturn(BigDecimal.ZERO);
        when(tourneeCommandeRepository.sumVolumeChargeByTourneeId(1L)).thenReturn(BigDecimal.ZERO);
        when(tourneeCommandeMapper.toEntity(commandeDTO, tournee)).thenReturn(commande);
        when(tourneeCommandeRepository.save(commande)).thenReturn(commande);
        when(tourneeCommandeMapper.toDTO(commande)).thenReturn(cmdResponseDTO);

        TourneeCommandeResponseDTO result = tourneeService.addCommande(1L, commandeDTO);

        assertThat(result).isNotNull();
        assertThat(result.getCommandeId()).isEqualTo(500L);
        verify(tourneeCommandeRepository).save(commande);
    }

    @Test
    @DisplayName("Invariant MVP : Devrait refuser d'ajouter une commande déjà affectée à une autre tournée active")
    void shouldThrowExceptionWhenCommandeAlreadyActiveInAnotherTournee() {
        TourneeCommandeRequestDTO commandeDTO = TourneeCommandeRequestDTO.builder()
                .commandeId(500L)
                .cooperativeId(2L)
                .poidsCharge(new BigDecimal("100.0"))
                .volumeCharge(new BigDecimal("2.5"))
                .build();

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(tourneeCommandeRepository.existsByTourneeIdAndCommandeId(1L, 500L)).thenReturn(false);
        when(tourneeCommandeRepository.existsActiveAssignmentForCommande(eq(500L), any(), eq(1L))).thenReturn(true);

        assertThatThrownBy(() -> tourneeService.addCommande(1L, commandeDTO))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("déjà affectée à une autre tournée active");

        verify(tourneeCommandeRepository, never()).save(any());
    }

    @Test
    @DisplayName("OpenFeign : Devrait refuser d'ajouter une commande si la capacité du véhicule est dépassée")
    void shouldThrowExceptionWhenVehiculeCapacityExceeded() {
        TourneeCommandeRequestDTO commandeDTO = TourneeCommandeRequestDTO.builder()
                .commandeId(500L)
                .cooperativeId(2L)
                .poidsCharge(new BigDecimal("1200.0"))
                .volumeCharge(new BigDecimal("2.5"))
                .build();

        VehiculeDTO vehiculeDTO = VehiculeDTO.builder()
                .id(10L)
                .immatriculation("12345-A-1")
                .capaciteKg(new BigDecimal("1000.0"))
                .capaciteM3(new BigDecimal("15.0"))
                .build();

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(tourneeCommandeRepository.existsByTourneeIdAndCommandeId(1L, 500L)).thenReturn(false);
        when(tourneeCommandeRepository.existsActiveAssignmentForCommande(eq(500L), any(), eq(1L))).thenReturn(false);
        when(vehiculeClient.getVehiculeById(10L)).thenReturn(vehiculeDTO);
        when(tourneeCommandeRepository.sumPoidsChargeByTourneeId(1L)).thenReturn(BigDecimal.ZERO);
        when(tourneeCommandeRepository.sumVolumeChargeByTourneeId(1L)).thenReturn(BigDecimal.ZERO);

        assertThatThrownBy(() -> tourneeService.addCommande(1L, commandeDTO))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("Capacité en poids dépassée");

        verify(tourneeCommandeRepository, never()).save(any());
    }

    @Test
    @DisplayName("Mutualisation : Devrait soumettre une tournée mutualisée à validation pour chaque coopérative distincte")
    void shouldSoumettreAValidationForMutualizedTournee() {
        TourneeCommande cmd1 = TourneeCommande.builder().id(1L).cooperativeId(100L).commandeId(10L).build();
        TourneeCommande cmd2 = TourneeCommande.builder().id(2L).cooperativeId(200L).commandeId(20L).build();
        tournee.getCommandes().add(cmd1);
        tournee.getCommandes().add(cmd2);

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(validationMutualisationRepository.existsByTourneeIdAndCooperativeId(1L, 100L)).thenReturn(false);
        when(validationMutualisationRepository.existsByTourneeIdAndCooperativeId(1L, 200L)).thenReturn(false);

        ValidationMutualisation val1 = ValidationMutualisation.builder().id(1L).tournee(tournee).cooperativeId(100L).statut(StatutValidation.EN_ATTENTE).build();
        ValidationMutualisation val2 = ValidationMutualisation.builder().id(2L).tournee(tournee).cooperativeId(200L).statut(StatutValidation.EN_ATTENTE).build();
        when(validationMutualisationRepository.findByTourneeId(1L)).thenReturn(List.of(val1, val2));
        when(validationMutualisationMapper.toDTO(val1)).thenReturn(ValidationMutualisationResponseDTO.builder().id(1L).cooperativeId(100L).statut(StatutValidation.EN_ATTENTE).build());
        when(validationMutualisationMapper.toDTO(val2)).thenReturn(ValidationMutualisationResponseDTO.builder().id(2L).cooperativeId(200L).statut(StatutValidation.EN_ATTENTE).build());

        List<ValidationMutualisationResponseDTO> result = tourneeService.soumettreAValidation(1L);

        assertThat(result).hasSize(2);
        assertThat(tournee.getStatut()).isEqualTo(StatutTournee.EN_ATTENTE_VALIDATION);
        verify(validationMutualisationRepository, times(2)).save(any());
        verify(tourneeRepository).save(tournee);
    }

    @Test
    @DisplayName("Mono-coopérative : Devrait passer directement en PLANIFIEE sans créer de validations")
    void shouldAutoPlanForMonoCooperativeTournee() {
        TourneeCommande cmd1 = TourneeCommande.builder().id(1L).cooperativeId(100L).commandeId(10L).build();
        tournee.getCommandes().add(cmd1);

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));

        List<ValidationMutualisationResponseDTO> result = tourneeService.soumettreAValidation(1L);

        assertThat(result).isEmpty();
        assertThat(tournee.getStatut()).isEqualTo(StatutTournee.PLANIFIEE);
        verify(validationMutualisationRepository, never()).save(any());
        verify(tourneeRepository).save(tournee);
    }

    @Test
    @DisplayName("Devrait refuser le passage à EN_COURS si la tournée n'a aucun arrêt ou commande")
    void shouldThrowExceptionWhenStartingEmptyTournee() {
        tournee.setStatut(StatutTournee.PLANIFIEE);
        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));

        assertThatThrownBy(() -> tourneeService.changeStatut(1L, StatutTournee.EN_COURS))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("doit comporter au moins un arrêt");
    }

    @Test
    @DisplayName("Devrait enregistrer le passage réel sur un arrêt")
    void shouldRecordArretPassage() {
        LocalDateTime heureReelle = LocalDateTime.now();
        Arret arret = Arret.builder().id(50L).tournee(tournee).ordre(1).type(TypeArret.COLLECTE).build();
        ArretPassageDTO passageDTO = ArretPassageDTO.builder().heureReelle(heureReelle).build();

        when(tourneeRepository.findById(1L)).thenReturn(Optional.of(tournee));
        when(arretRepository.findById(50L)).thenReturn(Optional.of(arret));
        when(arretRepository.save(arret)).thenReturn(arret);
        when(arretMapper.toDTO(arret)).thenReturn(ArretResponseDTO.builder().id(50L).heureReelle(heureReelle).build());

        ArretResponseDTO result = tourneeService.recordArretPassage(1L, 50L, passageDTO);

        assertThat(result).isNotNull();
        assertThat(result.getHeureReelle()).isEqualTo(heureReelle);
        assertThat(arret.getHeureReelle()).isEqualTo(heureReelle);
        verify(arretRepository).save(arret);
    }
}
