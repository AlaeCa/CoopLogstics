package com.cooplogistic.tournee.repository;

import com.cooplogistic.tournee.entity.Tournee;
import com.cooplogistic.tournee.enums.StatutTournee;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TourneeRepository extends JpaRepository<Tournee, Long> {

    Optional<Tournee> findByReference(String reference);

    boolean existsByReference(String reference);

    Page<Tournee> findByStatut(StatutTournee statut, Pageable pageable);

    List<Tournee> findByVehiculeIdAndStatutIn(Long vehiculeId, Collection<StatutTournee> statuts);
}
