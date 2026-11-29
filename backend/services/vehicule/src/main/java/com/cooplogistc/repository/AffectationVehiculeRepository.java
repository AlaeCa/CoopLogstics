package com.cooplogistc.repository;

import com.cooplogistc.entity.AffectationVehicule;
import com.cooplogistc.enums.AffectationStatut;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AffectationVehiculeRepository extends JpaRepository<AffectationVehicule, Long> {

    Page<AffectationVehicule> findByVehiculeId(Long vehiculeId, Pageable pageable);

    List<AffectationVehicule> findByVehiculeId(Long vehiculeId);

    Page<AffectationVehicule> findByChauffeurId(Long chauffeurId, Pageable pageable);

    List<AffectationVehicule> findByChauffeurId(Long chauffeurId);

    Page<AffectationVehicule> findByStatut(AffectationStatut statut, Pageable pageable);

    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END FROM AffectationVehicule a " +
           "WHERE a.vehicule.id = :vehiculeId " +
           "AND a.statut IN (:activeStatuts) " +
           "AND (:excludeId IS NULL OR a.id != :excludeId) " +
           "AND ((a.dateFin IS NULL OR a.dateFin >= :dateDebut) AND (:dateFin IS NULL OR a.dateDebut <= :dateFin))")
    boolean hasOverlappingAffectationForVehicule(
            @Param("vehiculeId") Long vehiculeId,
            @Param("activeStatuts") List<AffectationStatut> activeStatuts,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin,
            @Param("excludeId") Long excludeId);

    @Query("SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END FROM AffectationVehicule a " +
           "WHERE a.chauffeurId = :chauffeurId " +
           "AND a.statut IN (:activeStatuts) " +
           "AND (:excludeId IS NULL OR a.id != :excludeId) " +
           "AND ((a.dateFin IS NULL OR a.dateFin >= :dateDebut) AND (:dateFin IS NULL OR a.dateDebut <= :dateFin))")
    boolean hasOverlappingAffectationForChauffeur(
            @Param("chauffeurId") Long chauffeurId,
            @Param("activeStatuts") List<AffectationStatut> activeStatuts,
            @Param("dateDebut") LocalDateTime dateDebut,
            @Param("dateFin") LocalDateTime dateFin,
            @Param("excludeId") Long excludeId);
}
