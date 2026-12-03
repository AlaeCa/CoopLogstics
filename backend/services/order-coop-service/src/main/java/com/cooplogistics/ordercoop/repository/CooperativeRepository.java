
package com.cooplogistics.ordercoop.repository;

import com.cooplogistics.ordercoop.entity.Cooperative;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CooperativeRepository
        extends JpaRepository<Cooperative, Long> {

    Optional<Cooperative> findByIce(String ice);

    List<Cooperative> findByVille(String ville);

    List<Cooperative> findByStatut(String statut);

    boolean existsByIce(String ice);


    Page<Cooperative> findByVille(String ville, Pageable pageable);
    Page<Cooperative> findByStatut(String statut, Pageable pageable);
}
