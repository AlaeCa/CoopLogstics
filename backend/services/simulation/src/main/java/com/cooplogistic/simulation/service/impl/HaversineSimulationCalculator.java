package com.cooplogistic.simulation.service.impl;

import com.cooplogistic.simulation.client.dto.VehiculeDTO;
import com.cooplogistic.simulation.config.SimulationProperties;
import com.cooplogistic.simulation.dto.SimulationCommandeRequestDTO;
import com.cooplogistic.simulation.exception.BusinessValidationException;
import com.cooplogistic.simulation.service.SimulationCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
@RequiredArgsConstructor
public class HaversineSimulationCalculator implements SimulationCalculator {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private final SimulationProperties properties;

    @Override
    public SimulationCalculationResult calculate(
            List<SimulationCommandeRequestDTO> commandes,
            VehiculeDTO vehicule,
            BigDecimal fuelPriceOverride,
            BigDecimal fixedCostOverride) {

        if (commandes == null || commandes.isEmpty()) {
            throw new BusinessValidationException("La simulation doit contenir au moins une commande");
        }

        BigDecimal poidsTotal = BigDecimal.ZERO;
        BigDecimal volumeTotal = BigDecimal.ZERO;
        Set<Long> uniqueCommandeIds = new HashSet<>();
        Set<Long> cooperativeIds = new HashSet<>();

        for (SimulationCommandeRequestDTO cmd : commandes) {
            if (!uniqueCommandeIds.add(cmd.getCommandeId())) {
                throw new BusinessValidationException("La commande " + cmd.getCommandeId() + " est dupliquée dans la simulation");
            }
            cooperativeIds.add(cmd.getCooperativeId());
            poidsTotal = poidsTotal.add(cmd.getPoidsCharge());
            volumeTotal = volumeTotal.add(cmd.getVolumeCharge());
        }

        validateVehiculeCapacity(vehicule, poidsTotal, volumeTotal);

        BigDecimal fixedCost = fixedCostOverride != null ? fixedCostOverride : properties.getDefaultFixedCostPerTrip();
        BigDecimal costPerKm = resolveCostPerKm(vehicule, fuelPriceOverride);
        BigDecimal isolatedCostPerKm = properties.getDefaultCostPerKm();

        BigDecimal distanceIsoleeTotale = BigDecimal.ZERO;
        BigDecimal coutIsole = BigDecimal.ZERO;
        List<BigDecimal> isolatedCosts = new ArrayList<>(commandes.size());

        for (SimulationCommandeRequestDTO cmd : commandes) {
            BigDecimal dist = calculateSegmentDistanceKm(
                    cmd.getOrigineLatitude(), cmd.getOrigineLongitude(),
                    cmd.getDestinationLatitude(), cmd.getDestinationLongitude()
            );
            BigDecimal cmdCost = fixedCost.add(dist.multiply(isolatedCostPerKm)).setScale(2, RoundingMode.HALF_UP);
            distanceIsoleeTotale = distanceIsoleeTotale.add(dist);
            coutIsole = coutIsole.add(cmdCost);
            isolatedCosts.add(cmdCost);
        }

        List<OrderedStop> orderedStops = buildPrecedenceAwareNearestNeighborRoute(commandes);
        BigDecimal distanceMutualisee = BigDecimal.ZERO;
        for (int i = 1; i < orderedStops.size(); i++) {
            OrderedStop prev = orderedStops.get(i - 1);
            OrderedStop curr = orderedStops.get(i);
            distanceMutualisee = distanceMutualisee.add(
                    calculateSegmentDistanceKm(prev.getLatitude(), prev.getLongitude(), curr.getLatitude(), curr.getLongitude())
            );
        }

        BigDecimal coutMutualise = fixedCost.add(distanceMutualisee.multiply(costPerKm)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal economieEstimee = coutIsole.subtract(coutMutualise).setScale(2, RoundingMode.HALF_UP);

        return SimulationCalculationResult.builder()
                .coutIsole(coutIsole.setScale(2, RoundingMode.HALF_UP))
                .coutMutualise(coutMutualise)
                .economieEstimee(economieEstimee)
                .distanceIsoleeTotale(distanceIsoleeTotale.setScale(2, RoundingMode.HALF_UP))
                .distanceMutualisee(distanceMutualisee.setScale(2, RoundingMode.HALF_UP))
                .poidsTotal(poidsTotal.setScale(3, RoundingMode.HALF_UP))
                .volumeTotal(volumeTotal.setScale(3, RoundingMode.HALF_UP))
                .nombreCooperatives(cooperativeIds.size())
                .isolatedCostsPerCommande(isolatedCosts)
                .orderedStops(orderedStops)
                .build();
    }

    @Override
    public BigDecimal calculateSegmentDistanceKm(BigDecimal lat1, BigDecimal lon1, BigDecimal lat2, BigDecimal lon2) {
        if (lat1 == null || lon1 == null || lat2 == null || lon2 == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        double dLat = Math.toRadians(lat2.doubleValue() - lat1.doubleValue());
        double dLon = Math.toRadians(lon2.doubleValue() - lon1.doubleValue());
        double rLat1 = Math.toRadians(lat1.doubleValue());
        double rLat2 = Math.toRadians(lat2.doubleValue());

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(rLat1) * Math.cos(rLat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        double straightKm = EARTH_RADIUS_KM * c;

        return BigDecimal.valueOf(straightKm)
                .multiply(properties.getRoadTortuosityFactor())
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    public BigDecimal resolveCostPerKm(VehiculeDTO vehicule, BigDecimal fuelPriceOverride) {
        if (vehicule != null && vehicule.getConsommation() != null
                && vehicule.getConsommation().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal fuelPrice = fuelPriceOverride != null
                    ? fuelPriceOverride
                    : properties.getDefaultFuelPricePerLiter();
            return vehicule.getConsommation()
                    .divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
                    .multiply(fuelPrice);
        }
        return properties.getDefaultCostPerKm();
    }

    private void validateVehiculeCapacity(VehiculeDTO vehicule, BigDecimal totalPoids, BigDecimal totalVolume) {
        if (vehicule == null) {
            return;
        }
        if (vehicule.getCapaciteKg() != null && totalPoids.compareTo(vehicule.getCapaciteKg()) > 0) {
            throw new BusinessValidationException(String.format(
                    "Capacité en poids dépassée pour le véhicule %s (max: %s kg, requis: %s kg)",
                    vehicule.getImmatriculation(), vehicule.getCapaciteKg(), totalPoids
            ));
        }
        if (vehicule.getCapaciteM3() != null && totalVolume.compareTo(vehicule.getCapaciteM3()) > 0) {
            throw new BusinessValidationException(String.format(
                    "Capacité en volume dépassée pour le véhicule %s (max: %s m3, requis: %s m3)",
                    vehicule.getImmatriculation(), vehicule.getCapaciteM3(), totalVolume
            ));
        }
    }

    private List<OrderedStop> buildPrecedenceAwareNearestNeighborRoute(List<SimulationCommandeRequestDTO> commandes) {
        List<StopCandidate> pickups = new ArrayList<>();
        Map<Long, StopCandidate> deliveriesByCmd = new LinkedHashMap<>();

        for (SimulationCommandeRequestDTO cmd : commandes) {
            pickups.add(new StopCandidate("COLLECTE", cmd.getCommandeId(), cmd.getOrigineLatitude(), cmd.getOrigineLongitude()));
            deliveriesByCmd.put(cmd.getCommandeId(),
                    new StopCandidate("LIVRAISON", cmd.getCommandeId(), cmd.getDestinationLatitude(), cmd.getDestinationLongitude()));
        }

        List<StopCandidate> available = new ArrayList<>(pickups);
        List<OrderedStop> result = new ArrayList<>(commandes.size() * 2);

        StopCandidate current = available.remove(0);
        int ordre = 1;
        result.add(toOrderedStop(ordre++, current));
        if ("COLLECTE".equals(current.type)) {
            available.add(deliveriesByCmd.get(current.commandeId));
        }

        while (!available.isEmpty()) {
            StopCandidate next = findNearest(current, available);
            available.remove(next);
            result.add(toOrderedStop(ordre++, next));
            if ("COLLECTE".equals(next.type)) {
                available.add(deliveriesByCmd.get(next.commandeId));
            }
            current = next;
        }

        return result;
    }

    private StopCandidate findNearest(StopCandidate from, List<StopCandidate> candidates) {
        StopCandidate best = candidates.get(0);
        BigDecimal bestDist = calculateSegmentDistanceKm(from.lat, from.lon, best.lat, best.lon);
        for (int i = 1; i < candidates.size(); i++) {
            StopCandidate candidate = candidates.get(i);
            BigDecimal dist = calculateSegmentDistanceKm(from.lat, from.lon, candidate.lat, candidate.lon);
            if (dist.compareTo(bestDist) < 0) {
                bestDist = dist;
                best = candidate;
            }
        }
        return best;
    }

    private OrderedStop toOrderedStop(int ordre, StopCandidate candidate) {
        return OrderedStop.builder()
                .ordre(ordre)
                .type(candidate.type)
                .commandeId(candidate.commandeId)
                .latitude(candidate.lat)
                .longitude(candidate.lon)
                .build();
    }

    private record StopCandidate(String type, Long commandeId, BigDecimal lat, BigDecimal lon) {
    }
}
