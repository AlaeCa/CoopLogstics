package com.cooplogistic.tournee.repository;

import com.cooplogistic.tournee.entity.Arret;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArretRepository extends JpaRepository<Arret, Long> {

    List<Arret> findByTourneeIdOrderByOrdreAsc(Long tourneeId);

    Optional<Arret> findByTourneeIdAndOrdre(Long tourneeId, Integer ordre);

    boolean existsByTourneeIdAndOrdre(Long tourneeId, Integer ordre);
}
