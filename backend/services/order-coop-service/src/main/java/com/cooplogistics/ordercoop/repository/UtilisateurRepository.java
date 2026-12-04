package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UtilisateurRepository
        extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByKeycloakId(String keycloakId);

    Optional<Utilisateur> findByKeycloakIdAndActifTrue(String keycloakId);

    List<Utilisateur> findByEmail(String email);

    List<Utilisateur> findByCooperative_Id(Long cooperativeId);

    List<Utilisateur> findByRole(String role);

    List<Utilisateur> findByActifTrue();

    boolean existsByKeycloakId(String keycloakId);


    Optional<Utilisateur> findByIdAndCooperative_Id(Long id, Long cooperativeId);
    Page<Utilisateur> findByCooperative_Id(Long cooperativeId, Pageable pageable);
    Page<Utilisateur> findByCooperative_IdAndActifTrue(Long cooperativeId, Pageable pageable);
}
