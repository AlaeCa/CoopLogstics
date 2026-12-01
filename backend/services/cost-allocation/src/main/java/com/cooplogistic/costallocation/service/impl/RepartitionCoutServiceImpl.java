package com.cooplogistic.costallocation.service.impl;

import com.cooplogistic.costallocation.client.TourneeClient;
import com.cooplogistic.costallocation.client.dto.TourneeDetailDTO;
import com.cooplogistic.costallocation.dto.*;
import com.cooplogistic.costallocation.entity.RepartitionCout;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import com.cooplogistic.costallocation.exception.BusinessValidationException;
import com.cooplogistic.costallocation.exception.ResourceConflictException;
import com.cooplogistic.costallocation.exception.ResourceNotFoundException;
import com.cooplogistic.costallocation.mapper.RepartitionCoutMapper;
import com.cooplogistic.costallocation.repository.RepartitionCoutRepository;
import com.cooplogistic.costallocation.service.RepartitionCalculator;
import com.cooplogistic.costallocation.service.RepartitionCalculator.AllocatedShare;
import com.cooplogistic.costallocation.service.RepartitionCoutService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class RepartitionCoutServiceImpl implements RepartitionCoutService {

    private final RepartitionCoutRepository repartitionCoutRepository;
    private final RepartitionCoutMapper repartitionCoutMapper;
    private final RepartitionCalculator repartitionCalculator;
    private final TourneeClient tourneeClient;

    @Override
    public TourneeRepartitionSummaryDTO calculerRepartition(Long tourneeId, CalculRepartitionRequestDTO requestDTO) {
        prepareRecalculationOrThrow(tourneeId, requestDTO.isRecalculer());

        TourneeDetailDTO tournee = fetchAndValidateTournee(tourneeId);
        BigDecimal coutTotal = resolveCoutTotal(tournee, requestDTO.getCoutTotalOverride());

        List<AllocatedShare> shares = repartitionCalculator.calculate(
                tournee.getCommandes(),
                coutTotal,
                requestDTO.getMethode()
        );

        return persistAndBuildSummary(tourneeId, tournee.getReference(), coutTotal, requestDTO.getMethode(), shares);
    }

    @Override
    public TourneeRepartitionSummaryDTO definirRepartitionPersonnalisee(
            Long tourneeId, RepartitionPersonnaliseeRequestDTO requestDTO) {
        prepareRecalculationOrThrow(tourneeId, requestDTO.isRecalculer());

        TourneeDetailDTO tournee = fetchAndValidateTournee(tourneeId);
        BigDecimal coutTotal = resolveCoutTotal(tournee, requestDTO.getCoutTotalOverride());

        List<AllocatedShare> shares = repartitionCalculator.calculateCustom(
                requestDTO.getRepartitions(),
                coutTotal
        );

        return persistAndBuildSummary(tourneeId, tournee.getReference(), coutTotal, MethodeRepartition.PERSONNALISEE, shares);
    }

    @Override
    @Transactional(readOnly = true)
    public RepartitionCoutResponseDTO getRepartitionById(Long id) {
        RepartitionCout entity = repartitionCoutRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Répartition de coût introuvable avec l'ID : " + id));
        return repartitionCoutMapper.toDTO(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public TourneeRepartitionSummaryDTO getRepartitionsByTourneeId(Long tourneeId) {
        List<RepartitionCout> rows = repartitionCoutRepository.findByTourneeIdOrderByMontantDesc(tourneeId);
        if (rows.isEmpty()) {
            throw new ResourceNotFoundException("Aucune répartition de coût trouvée pour la tournée : " + tourneeId);
        }

        RepartitionCout first = rows.get(0);
        return TourneeRepartitionSummaryDTO.builder()
                .tourneeId(tourneeId)
                .coutTotal(first.getCoutTotalTournee())
                .methode(first.getMethode())
                .nombreCooperatives(rows.size())
                .repartitions(rows.stream().map(repartitionCoutMapper::toDTO).collect(Collectors.toList()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RepartitionCoutResponseDTO> getRepartitionsByCooperative(
            Long cooperativeId, MethodeRepartition methode, Pageable pageable) {
        Page<RepartitionCout> page = (methode != null)
                ? repartitionCoutRepository.findByCooperativeIdAndMethode(cooperativeId, methode, pageable)
                : repartitionCoutRepository.findByCooperativeId(cooperativeId, pageable);
        return page.map(repartitionCoutMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RepartitionCoutResponseDTO> getAllRepartitions(MethodeRepartition methode, Pageable pageable) {
        Page<RepartitionCout> page = (methode != null)
                ? repartitionCoutRepository.findByMethode(methode, pageable)
                : repartitionCoutRepository.findAll(pageable);
        return page.map(repartitionCoutMapper::toDTO);
    }

    @Override
    public void deleteRepartitionsByTourneeId(Long tourneeId) {
        if (!repartitionCoutRepository.existsByTourneeId(tourneeId)) {
            throw new ResourceNotFoundException("Aucune répartition de coût trouvée pour la tournée : " + tourneeId);
        }
        repartitionCoutRepository.deleteByTourneeId(tourneeId);
    }

    private void prepareRecalculationOrThrow(Long tourneeId, boolean recalculer) {
        if (repartitionCoutRepository.existsByTourneeId(tourneeId)) {
            if (!recalculer) {
                throw new ResourceConflictException(
                        "Une répartition existe déjà pour la tournée " + tourneeId + ". Activez recalculer=true pour la remplacer."
                );
            }
            repartitionCoutRepository.deleteByTourneeId(tourneeId);
            repartitionCoutRepository.flush();
        }
    }

    private TourneeDetailDTO fetchAndValidateTournee(Long tourneeId) {
        TourneeDetailDTO tournee = tourneeClient.getTourneeById(tourneeId);
        if (tournee == null) {
            throw new ResourceNotFoundException("Tournée introuvable avec l'ID : " + tourneeId);
        }
        if ("ANNULEE".equalsIgnoreCase(tournee.getStatut())) {
            throw new BusinessValidationException("Impossible de ventiler le coût d'une tournée annulée");
        }
        return tournee;
    }

    private BigDecimal resolveCoutTotal(TourneeDetailDTO tournee, BigDecimal coutTotalOverride) {
        BigDecimal resolved = coutTotalOverride != null ? coutTotalOverride : tournee.getCoutTotal();
        if (resolved == null || resolved.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Le coût total de la tournée doit être supérieur à zéro");
        }
        return resolved.setScale(2, RoundingMode.HALF_UP);
    }

    private TourneeRepartitionSummaryDTO persistAndBuildSummary(
            Long tourneeId,
            String referenceTournee,
            BigDecimal coutTotal,
            MethodeRepartition methode,
            List<AllocatedShare> shares) {

        LocalDateTime now = LocalDateTime.now();
        List<RepartitionCout> entities = shares.stream()
                .map(share -> RepartitionCout.builder()
                        .tourneeId(tourneeId)
                        .cooperativeId(share.getCooperativeId())
                        .montant(share.getMontant())
                        .pourcentage(share.getPourcentage())
                        .methode(methode)
                        .coutTotalTournee(coutTotal)
                        .dateCalcul(now)
                        .build())
                .collect(Collectors.toList());

        List<RepartitionCout> saved = repartitionCoutRepository.saveAll(entities);
        List<RepartitionCoutResponseDTO> dtos = saved.stream()
                .map(repartitionCoutMapper::toDTO)
                .collect(Collectors.toList());

        return TourneeRepartitionSummaryDTO.builder()
                .tourneeId(tourneeId)
                .referenceTournee(referenceTournee)
                .coutTotal(coutTotal)
                .methode(methode)
                .nombreCooperatives(dtos.size())
                .repartitions(dtos)
                .build();
    }
}
