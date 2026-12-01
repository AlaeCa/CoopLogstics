package com.cooplogistic.tournee.repository;

import com.cooplogistic.tournee.entity.ValidationMutualisation;
import com.cooplogistic.tournee.enums.StatutValidation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ValidationMutualisationRepository extends JpaRepository<ValidationMutualisation, Long> {

    List<ValidationMutualisation> findByTourneeId(Long tourneeId);

    Optional<ValidationMutualisation> findByTourneeIdAndCooperativeId(Long tourneeId, Long cooperativeId);

    boolean existsByTourneeIdAndCooperativeId(Long tourneeId, Long cooperativeId);

    Page<ValidationMutualisation> findByCooperativeIdAndStatut(Long cooperativeId, StatutValidation statut, Pageable pageable);

    Page<ValidationMutualisation> findByCooperativeId(Long cooperativeId, Pageable pageable);
}
