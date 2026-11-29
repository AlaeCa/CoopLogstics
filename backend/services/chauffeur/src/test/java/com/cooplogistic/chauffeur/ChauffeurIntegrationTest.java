package com.cooplogistic.chauffeur;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import com.cooplogistic.chauffeur.enums.StatutDisponibilite;
import com.cooplogistic.chauffeur.exception.DuplicateResourceException;
import com.cooplogistic.chauffeur.exception.InvalidDateRangeException;
import com.cooplogistic.chauffeur.service.ChauffeurService;
import com.cooplogistic.chauffeur.service.DisponibiliteService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ChauffeurIntegrationTest {

    @Autowired
    private ChauffeurService chauffeurService;

    @Autowired
    private DisponibiliteService disponibiliteService;

    @Test
    @DisplayName("Test complet du cycle de vie CRUD Chauffeur & Disponibilite")
    void testFullCrudLifecycle() {
        // 1. Create Chauffeur
        ChauffeurRequestDTO chauffeurDTO = ChauffeurRequestDTO.builder()
                .keycloakId("kc-test-uuid-001")
                .nom("Tariq Mansouri")
                .telephone("+212661002233")
                .numeroPermis("PERMIS-MA-774411")
                .statut(StatutChauffeur.ACTIF)
                .build();

        ChauffeurResponseDTO createdChauffeur = chauffeurService.createChauffeur(chauffeurDTO);
        assertThat(createdChauffeur).isNotNull();
        assertThat(createdChauffeur.getId()).isNotNull();

        // 2. Read Chauffeur
        ChauffeurDetailResponseDTO foundChauffeur = chauffeurService.getChauffeurById(createdChauffeur.getId());
        assertThat(foundChauffeur.getNom()).isEqualTo("Tariq Mansouri");
        assertThat(foundChauffeur.getDisponibilites()).isEmpty();

        // 3. Create Disponibilites (Relation 0,N - declare - 1,1)
        LocalDateTime start1 = LocalDateTime.now().plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime end1 = LocalDateTime.now().plusDays(1).withHour(16).withMinute(0).withSecond(0).withNano(0);

        DisponibiliteRequestDTO dispDTO1 = DisponibiliteRequestDTO.builder()
                .chauffeurId(createdChauffeur.getId())
                .dateDebut(start1)
                .dateFin(end1)
                .statut(StatutDisponibilite.DISPONIBLE)
                .build();

        DisponibiliteResponseDTO createdDisp1 = disponibiliteService.createDisponibilite(dispDTO1);
        assertThat(createdDisp1).isNotNull();
        assertThat(createdDisp1.getId()).isNotNull();
        assertThat(createdDisp1.getChauffeurId()).isEqualTo(createdChauffeur.getId());

        // 4. Overlapping availability should be rejected
        DisponibiliteRequestDTO overlappingDisp = DisponibiliteRequestDTO.builder()
                .chauffeurId(createdChauffeur.getId())
                .dateDebut(start1.plusHours(1))
                .dateFin(end1.plusHours(2))
                .statut(StatutDisponibilite.DISPONIBLE)
                .build();

        assertThatThrownBy(() -> disponibiliteService.createDisponibilite(overlappingDisp))
                .isInstanceOf(DuplicateResourceException.class);

        // 5. Invalid date range (dateDebut >= dateFin) should be rejected
        DisponibiliteRequestDTO invalidRangeDisp = DisponibiliteRequestDTO.builder()
                .chauffeurId(createdChauffeur.getId())
                .dateDebut(end1)
                .dateFin(start1)
                .statut(StatutDisponibilite.DISPONIBLE)
                .build();

        assertThatThrownBy(() -> disponibiliteService.createDisponibilite(invalidRangeDisp))
                .isInstanceOf(InvalidDateRangeException.class);

        // 6. Get Disponibilites by Chauffeur ID
        List<DisponibiliteResponseDTO> disponibilites = disponibiliteService.getDisponibilitesByChauffeurId(createdChauffeur.getId());
        assertThat(disponibilites).hasSize(1);

        // 7. Detail response includes availability
        ChauffeurDetailResponseDTO chauffeurWithDisp = chauffeurService.getChauffeurById(createdChauffeur.getId());
        assertThat(chauffeurWithDisp.getDisponibilites()).hasSize(1);

        // 8. Update Chauffeur
        chauffeurDTO.setNom("Tariq Mansouri Modifié");
        chauffeurDTO.setStatut(StatutChauffeur.INACTIF);
        ChauffeurResponseDTO updatedChauffeur = chauffeurService.updateChauffeur(createdChauffeur.getId(), chauffeurDTO);
        assertThat(updatedChauffeur.getNom()).isEqualTo("Tariq Mansouri Modifié");
        assertThat(updatedChauffeur.getStatut()).isEqualTo(StatutChauffeur.INACTIF);

        // 9. Delete Disponibilite
        disponibiliteService.deleteDisponibilite(createdDisp1.getId());
        assertThat(disponibiliteService.getDisponibilitesByChauffeurId(createdChauffeur.getId())).isEmpty();

        // 10. Delete Chauffeur
        chauffeurService.deleteChauffeur(createdChauffeur.getId());
        assertThatThrownBy(() -> chauffeurService.getChauffeurById(createdChauffeur.getId()))
                .isInstanceOf(com.cooplogistic.chauffeur.exception.ResourceNotFoundException.class);
    }
}
