package com.cooplogistic.chauffeur.repository;

import com.cooplogistic.chauffeur.entity.Disponibilite;
import com.cooplogistic.chauffeur.enums.StatutDisponibilite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {

    List<Disponibilite> findByChauffeurId(Long chauffeurId);

    List<Disponibilite> findByChauffeurIdAndStatut(Long chauffeurId, StatutDisponibilite statut);

    @Query("SELECT d FROM Disponibilite d WHERE d.chauffeur.id = :chauffeurId " +
           "AND d.dateDebut < :dateFin AND d.dateFin > :dateDebut")
    List<Disponibilite> findOverlappingDisponibilites(
            @Param("chauffeurId") Long chauffeurId,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin
    );

    @Query("SELECT d FROM Disponibilite d WHERE d.chauffeur.id = :chauffeurId " +
           "AND d.id <> :excludeId AND d.dateDebut < :dateFin AND d.dateFin > :dateDebut")
    List<Disponibilite> findOverlappingDisponibilitesExcludingId(
            @Param("chauffeurId") Long chauffeurId,
            @Param("excludeId") Long excludeId,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin
    );
}
