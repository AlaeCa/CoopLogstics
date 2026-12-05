package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Adresse;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AdresseRepository
        extends JpaRepository<Adresse, Long> {

    List<Adresse> findByVille(String ville);

    List<Adresse> findByLibelleContainingIgnoreCase(String libelle);


    Page<Adresse> findByVille(String ville, Pageable pageable);
    Page<Adresse> findByLibelleContainingIgnoreCase(String libelle, Pageable pageable);
}
