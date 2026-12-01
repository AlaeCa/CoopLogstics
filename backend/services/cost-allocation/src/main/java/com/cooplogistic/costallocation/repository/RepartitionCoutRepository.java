package com.cooplogistic.costallocation.repository;

import com.cooplogistic.costallocation.entity.RepartitionCout;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RepartitionCoutRepository extends JpaRepository<RepartitionCout, Long> {

    List<RepartitionCout> findByTourneeIdOrderByMontantDesc(Long tourneeId);

    boolean existsByTourneeId(Long tourneeId);

    void deleteByTourneeId(Long tourneeId);

    Page<RepartitionCout> findByCooperativeId(Long cooperativeId, Pageable pageable);

    Page<RepartitionCout> findByCooperativeIdAndMethode(Long cooperativeId, MethodeRepartition methode, Pageable pageable);

    Page<RepartitionCout> findByMethode(MethodeRepartition methode, Pageable pageable);
}
