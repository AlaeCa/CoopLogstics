package com.cooplogistic.simulation.repository;

import com.cooplogistic.simulation.entity.Simulation;
import com.cooplogistic.simulation.enums.StatutSimulation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SimulationRepository extends JpaRepository<Simulation, Long> {

    boolean existsByReference(String reference);

    Page<Simulation> findByStatut(StatutSimulation statut, Pageable pageable);

    List<Simulation> findByTourneeIdOrderByDateSimulationDesc(Long tourneeId);
}
