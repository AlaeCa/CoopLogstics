package com.cooplogistic.costallocation.service;

import com.cooplogistic.costallocation.dto.CalculRepartitionRequestDTO;
import com.cooplogistic.costallocation.dto.RepartitionCoutResponseDTO;
import com.cooplogistic.costallocation.dto.RepartitionPersonnaliseeRequestDTO;
import com.cooplogistic.costallocation.dto.TourneeRepartitionSummaryDTO;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface RepartitionCoutService {

    TourneeRepartitionSummaryDTO calculerRepartition(Long tourneeId, CalculRepartitionRequestDTO requestDTO);

    TourneeRepartitionSummaryDTO definirRepartitionPersonnalisee(Long tourneeId, RepartitionPersonnaliseeRequestDTO requestDTO);

    RepartitionCoutResponseDTO getRepartitionById(Long id);

    TourneeRepartitionSummaryDTO getRepartitionsByTourneeId(Long tourneeId);

    Page<RepartitionCoutResponseDTO> getRepartitionsByCooperative(Long cooperativeId, MethodeRepartition methode, Pageable pageable);

    Page<RepartitionCoutResponseDTO> getAllRepartitions(MethodeRepartition methode, Pageable pageable);

    void deleteRepartitionsByTourneeId(Long tourneeId);
}
