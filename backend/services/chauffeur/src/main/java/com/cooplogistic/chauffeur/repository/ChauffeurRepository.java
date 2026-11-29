package com.cooplogistic.chauffeur.repository;

import com.cooplogistic.chauffeur.entity.Chauffeur;
import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChauffeurRepository extends JpaRepository<Chauffeur, Long> {

    Optional<Chauffeur> findByKeycloakId(String keycloakId);

    Optional<Chauffeur> findByNumeroPermis(String numeroPermis);

    boolean existsByKeycloakId(String keycloakId);

    boolean existsByNumeroPermis(String numeroPermis);

    List<Chauffeur> findByStatut(StatutChauffeur statut);
}
