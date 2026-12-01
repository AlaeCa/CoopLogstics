package com.cooplogistic.tournee.repository;

import com.cooplogistic.tournee.entity.TourneeCommande;
import com.cooplogistic.tournee.enums.StatutTournee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TourneeCommandeRepository extends JpaRepository<TourneeCommande, Long> {

    List<TourneeCommande> findByTourneeId(Long tourneeId);

    Optional<TourneeCommande> findByTourneeIdAndCommandeId(Long tourneeId, Long commandeId);

    boolean existsByTourneeIdAndCommandeId(Long tourneeId, Long commandeId);

    @Query("SELECT CASE WHEN COUNT(tc) > 0 THEN true ELSE false END FROM TourneeCommande tc " +
           "WHERE tc.commandeId = :commandeId " +
           "AND tc.tournee.statut IN :activeStatuts " +
           "AND (:excludeTourneeId IS NULL OR tc.tournee.id <> :excludeTourneeId)")
    boolean existsActiveAssignmentForCommande(@Param("commandeId") Long commandeId,
                                             @Param("activeStatuts") Collection<StatutTournee> activeStatuts,
                                             @Param("excludeTourneeId") Long excludeTourneeId);

    @Query("SELECT COALESCE(SUM(tc.poidsCharge), 0) FROM TourneeCommande tc WHERE tc.tournee.id = :tourneeId")
    BigDecimal sumPoidsChargeByTourneeId(@Param("tourneeId") Long tourneeId);

    @Query("SELECT COALESCE(SUM(tc.volumeCharge), 0) FROM TourneeCommande tc WHERE tc.tournee.id = :tourneeId")
    BigDecimal sumVolumeChargeByTourneeId(@Param("tourneeId") Long tourneeId);
}
