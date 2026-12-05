package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Facture;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FactureRepository extends JpaRepository<Facture, Long> {
    Optional<Facture> findByIdAndCooperative_IdAndCommande_Cooperative_Id(Long id, Long cooperativeId, Long ownerId);
    Page<Facture> findByCooperative_IdAndCommande_Cooperative_Id(Long cooperativeId, Long ownerId, Pageable pageable);
    Optional<Facture> findByIdAndCooperative_Id(Long id, Long cooperativeId);
    Optional<Facture> findByNumeroAndCooperative_Id(String numero, Long cooperativeId);
    Optional<Facture> findByCommande_IdAndCooperative_Id(Long commandeId, Long cooperativeId);
    Page<Facture> findByCooperative_Id(Long cooperativeId, Pageable pageable);
    boolean existsByNumero(String numero);
    boolean existsByCommande_Id(Long commandeId);
}
