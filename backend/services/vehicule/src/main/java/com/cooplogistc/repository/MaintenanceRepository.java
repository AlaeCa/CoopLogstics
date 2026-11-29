package com.cooplogistc.repository;

import com.cooplogistc.entity.Maintenance;
import com.cooplogistc.enums.MaintenanceStatut;
import com.cooplogistc.enums.MaintenanceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MaintenanceRepository extends JpaRepository<Maintenance, Long> {

    Page<Maintenance> findByVehiculeId(Long vehiculeId, Pageable pageable);

    List<Maintenance> findByVehiculeId(Long vehiculeId);

    Page<Maintenance> findByStatut(MaintenanceStatut statut, Pageable pageable);

    Page<Maintenance> findByType(MaintenanceType type, Pageable pageable);

    boolean existsByVehiculeIdAndStatutIn(Long vehiculeId, List<MaintenanceStatut> statuts);
}
