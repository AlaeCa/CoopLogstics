package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Reclamation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReclamationRepository extends JpaRepository<Reclamation, Long> {
    Optional<Reclamation> findByIdAndCommande_Cooperative_Id(Long id, Long cooperativeId);
    Page<Reclamation> findByCommande_Cooperative_Id(Long cooperativeId, Pageable pageable);
    Page<Reclamation> findByCommande_IdAndCommande_Cooperative_Id(Long commandeId, Long cooperativeId, Pageable pageable);
    Page<Reclamation> findByCommande_Cooperative_IdAndStatut(Long cooperativeId, String statut, Pageable pageable);
}
