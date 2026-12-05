package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Colis;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface ColisRepository extends JpaRepository<Colis, Long> {
    Optional<Colis> findByIdAndCommande_Cooperative_Id(Long id, Long cooperativeId);
    Optional<Colis> findByCodeSuiviAndCommande_Cooperative_Id(String codeSuivi, Long cooperativeId);
    Page<Colis> findByCommande_IdAndCommande_Cooperative_Id(Long commandeId, Long cooperativeId, Pageable pageable);
    List<Colis> findByCommande_IdAndCommande_Cooperative_IdOrderByIdAsc(Long commandeId, Long cooperativeId);
    boolean existsByCodeSuivi(String codeSuivi);
}
