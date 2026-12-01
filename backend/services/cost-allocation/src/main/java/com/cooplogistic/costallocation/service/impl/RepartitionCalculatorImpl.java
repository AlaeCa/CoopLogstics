package com.cooplogistic.costallocation.service.impl;

import com.cooplogistic.costallocation.client.dto.TourneeCommandeDTO;
import com.cooplogistic.costallocation.dto.CooperativePartDTO;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import com.cooplogistic.costallocation.exception.BusinessValidationException;
import com.cooplogistic.costallocation.service.RepartitionCalculator;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
public class RepartitionCalculatorImpl implements RepartitionCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100.00");

    @Override
    public List<AllocatedShare> calculate(
            List<TourneeCommandeDTO> commandes,
            BigDecimal coutTotal,
            MethodeRepartition methode) {

        if (commandes == null || commandes.isEmpty()) {
            throw new BusinessValidationException("La tournée ne contient aucune commande à ventiler");
        }
        if (coutTotal == null || coutTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Le coût total de la tournée doit être supérieur à zéro pour calculer la répartition");
        }
        if (methode == MethodeRepartition.PERSONNALISEE) {
            throw new BusinessValidationException("Utilisez l'endpoint /personnalisee pour une répartition personnalisée");
        }

        Map<Long, BigDecimal[]> coopTotals = new LinkedHashMap<>();
        BigDecimal totalPoids = BigDecimal.ZERO;
        BigDecimal totalVolume = BigDecimal.ZERO;

        for (TourneeCommandeDTO cmd : commandes) {
            BigDecimal poids = cmd.getPoidsCharge() != null ? cmd.getPoidsCharge() : BigDecimal.ZERO;
            BigDecimal volume = cmd.getVolumeCharge() != null ? cmd.getVolumeCharge() : BigDecimal.ZERO;

            coopTotals.compute(cmd.getCooperativeId(), (k, acc) -> {
                if (acc == null) {
                    return new BigDecimal[]{poids, volume};
                }
                acc[0] = acc[0].add(poids);
                acc[1] = acc[1].add(volume);
                return acc;
            });

            totalPoids = totalPoids.add(poids);
            totalVolume = totalVolume.add(volume);
        }

        List<Long> coopIds = new ArrayList<>(coopTotals.keySet());
        List<BigDecimal> ratios = computeRatios(coopIds, coopTotals, totalPoids, totalVolume, methode);

        return buildReconciledShares(coopIds, ratios, coutTotal);
    }

    @Override
    public List<AllocatedShare> calculateCustom(List<CooperativePartDTO> parts, BigDecimal coutTotal) {
        if (parts == null || parts.isEmpty()) {
            throw new BusinessValidationException("La liste des parts par coopérative ne peut pas être vide");
        }
        if (coutTotal == null || coutTotal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException("Le coût total de la tournée doit être supérieur à zéro");
        }

        Set<Long> seenCoops = new HashSet<>();
        BigDecimal sumPct = BigDecimal.ZERO;
        for (CooperativePartDTO part : parts) {
            if (!seenCoops.add(part.getCooperativeId())) {
                throw new BusinessValidationException("La coopérative " + part.getCooperativeId() + " est dupliquée dans la répartition");
            }
            sumPct = sumPct.add(part.getPourcentage());
        }

        if (sumPct.setScale(2, RoundingMode.HALF_UP).compareTo(HUNDRED) != 0) {
            throw new BusinessValidationException(
                    "La somme des pourcentages doit être exactement égale à 100.00% (actuel : " + sumPct + "%)"
            );
        }

        BigDecimal normalizedTotal = coutTotal.setScale(2, RoundingMode.HALF_UP);
        List<BigDecimal> montants = new ArrayList<>(parts.size());
        List<BigDecimal> pcts = new ArrayList<>(parts.size());

        BigDecimal sumMontant = BigDecimal.ZERO;
        int maxIdx = 0;

        for (int i = 0; i < parts.size(); i++) {
            CooperativePartDTO part = parts.get(i);
            BigDecimal pct = part.getPourcentage().setScale(2, RoundingMode.HALF_UP);
            BigDecimal montant = normalizedTotal.multiply(pct)
                    .divide(HUNDRED, 2, RoundingMode.HALF_UP);

            pcts.add(pct);
            montants.add(montant);
            sumMontant = sumMontant.add(montant);

            if (pct.compareTo(pcts.get(maxIdx)) > 0) {
                maxIdx = i;
            }
        }

        BigDecimal deltaMontant = normalizedTotal.subtract(sumMontant);
        if (deltaMontant.compareTo(BigDecimal.ZERO) != 0) {
            montants.set(maxIdx, montants.get(maxIdx).add(deltaMontant));
        }

        List<AllocatedShare> shares = new ArrayList<>(parts.size());
        for (int i = 0; i < parts.size(); i++) {
            shares.add(AllocatedShare.builder()
                    .cooperativeId(parts.get(i).getCooperativeId())
                    .pourcentage(pcts.get(i))
                    .montant(montants.get(i))
                    .build());
        }
        return shares;
    }

    private List<BigDecimal> computeRatios(
            List<Long> coopIds,
            Map<Long, BigDecimal[]> coopTotals,
            BigDecimal totalPoids,
            BigDecimal totalVolume,
            MethodeRepartition methode) {

        List<BigDecimal> ratios = new ArrayList<>(coopIds.size());
        int n = coopIds.size();

        switch (methode) {
            case EGALITAIRE -> {
                BigDecimal equalRatio = BigDecimal.ONE.divide(BigDecimal.valueOf(n), 8, RoundingMode.HALF_UP);
                for (int i = 0; i < n; i++) {
                    ratios.add(equalRatio);
                }
            }
            case PRORATA_POIDS -> {
                if (totalPoids.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessValidationException("Le poids total doit être supérieur à zéro pour une répartition PRORATA_POIDS");
                }
                for (Long coopId : coopIds) {
                    ratios.add(coopTotals.get(coopId)[0].divide(totalPoids, 8, RoundingMode.HALF_UP));
                }
            }
            case PRORATA_VOLUME -> {
                if (totalVolume.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new BusinessValidationException("Le volume total doit être supérieur à zéro pour une répartition PRORATA_VOLUME");
                }
                for (Long coopId : coopIds) {
                    ratios.add(coopTotals.get(coopId)[1].divide(totalVolume, 8, RoundingMode.HALF_UP));
                }
            }
            case PRORATA_MIXTE -> {
                boolean hasPoids = totalPoids.compareTo(BigDecimal.ZERO) > 0;
                boolean hasVolume = totalVolume.compareTo(BigDecimal.ZERO) > 0;
                if (!hasPoids && !hasVolume) {
                    throw new BusinessValidationException("Le poids ou le volume total doit être supérieur à zéro pour une répartition PRORATA_MIXTE");
                }
                for (Long coopId : coopIds) {
                    BigDecimal[] vals = coopTotals.get(coopId);
                    if (hasPoids && hasVolume) {
                        BigDecimal rPoids = vals[0].divide(totalPoids, 8, RoundingMode.HALF_UP);
                        BigDecimal rVol = vals[1].divide(totalVolume, 8, RoundingMode.HALF_UP);
                        ratios.add(rPoids.add(rVol).divide(BigDecimal.valueOf(2), 8, RoundingMode.HALF_UP));
                    } else if (hasPoids) {
                        ratios.add(vals[0].divide(totalPoids, 8, RoundingMode.HALF_UP));
                    } else {
                        ratios.add(vals[1].divide(totalVolume, 8, RoundingMode.HALF_UP));
                    }
                }
            }
            default -> throw new BusinessValidationException("Méthode de répartition non supportée : " + methode);
        }

        return ratios;
    }

    private List<AllocatedShare> buildReconciledShares(
            List<Long> coopIds,
            List<BigDecimal> ratios,
            BigDecimal coutTotal) {

        BigDecimal normalizedTotal = coutTotal.setScale(2, RoundingMode.HALF_UP);
        List<BigDecimal> pcts = new ArrayList<>(coopIds.size());
        List<BigDecimal> montants = new ArrayList<>(coopIds.size());

        BigDecimal sumPct = BigDecimal.ZERO;
        BigDecimal sumMontant = BigDecimal.ZERO;
        int maxIdx = 0;

        for (int i = 0; i < coopIds.size(); i++) {
            BigDecimal ratio = ratios.get(i);
            BigDecimal pct = ratio.multiply(HUNDRED).setScale(2, RoundingMode.HALF_UP);
            BigDecimal montant = normalizedTotal.multiply(ratio).setScale(2, RoundingMode.HALF_UP);

            pcts.add(pct);
            montants.add(montant);
            sumPct = sumPct.add(pct);
            sumMontant = sumMontant.add(montant);

            if (ratio.compareTo(ratios.get(maxIdx)) > 0) {
                maxIdx = i;
            }
        }

        BigDecimal deltaPct = HUNDRED.subtract(sumPct);
        if (deltaPct.compareTo(BigDecimal.ZERO) != 0) {
            pcts.set(maxIdx, pcts.get(maxIdx).add(deltaPct));
        }

        BigDecimal deltaMontant = normalizedTotal.subtract(sumMontant);
        if (deltaMontant.compareTo(BigDecimal.ZERO) != 0) {
            montants.set(maxIdx, montants.get(maxIdx).add(deltaMontant));
        }

        List<AllocatedShare> result = new ArrayList<>(coopIds.size());
        for (int i = 0; i < coopIds.size(); i++) {
            result.add(AllocatedShare.builder()
                    .cooperativeId(coopIds.get(i))
                    .pourcentage(pcts.get(i))
                    .montant(montants.get(i))
                    .build());
        }
        return result;
    }
}
