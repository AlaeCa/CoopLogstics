package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Commande;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface CommandeRepository extends JpaRepository<Commande, Long> {
    Optional<Commande> findByIdAndCooperative_Id(Long id, Long cooperativeId);
    Optional<Commande> findByReferenceAndCooperative_Id(String reference, Long cooperativeId);
    Page<Commande> findByCooperative_Id(Long cooperativeId, Pageable pageable);
    Page<Commande> findByCooperative_IdAndStatut(Long cooperativeId, String statut, Pageable pageable);
    @EntityGraph(attributePaths = {"adresseOrigine", "adresseDestination"})
    Optional<Commande> findDetailedByIdAndCooperative_Id(Long id, Long cooperativeId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commande c where c.id = :id and c.cooperative.id = :cooperativeId")
    Optional<Commande> findForStatusUpdate(@Param("id") Long id, @Param("cooperativeId") Long cooperativeId);

    @Query("select c.cooperative.id from Commande c where c.id = :id")
    Optional<Long> findCooperativeIdById(@Param("id") Long id);

    @Query("select c.cooperative.id from Colis p join p.commande c where p.id = :parcelId")
    Optional<Long> findCooperativeIdByColisId(@Param("parcelId") Long parcelId);

    boolean existsByReference(String reference);
}
