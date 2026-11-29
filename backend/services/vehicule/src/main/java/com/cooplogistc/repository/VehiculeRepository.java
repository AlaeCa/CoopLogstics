package com.cooplogistc.repository;

import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface VehiculeRepository extends JpaRepository<Vehicule, Long> {

    Optional<Vehicule> findByImmatriculation(String immatriculation);

    boolean existsByImmatriculation(String immatriculation);

    boolean existsByImmatriculationAndIdNot(String immatriculation, Long id);

    Page<Vehicule> findByStatut(VehiculeStatut statut, Pageable pageable);

    Page<Vehicule> findByType(VehiculeType type, Pageable pageable);

    Page<Vehicule> findByStatutAndType(VehiculeStatut statut, VehiculeType type, Pageable pageable);
}
