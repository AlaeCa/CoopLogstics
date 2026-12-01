package com.cooplogistic.simulation.service;

import com.cooplogistic.simulation.client.dto.VehiculeDTO;
import com.cooplogistic.simulation.dto.SimulationCommandeRequestDTO;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

public interface SimulationCalculator {

    SimulationCalculationResult calculate(
            List<SimulationCommandeRequestDTO> commandes,
            VehiculeDTO vehicule,
            BigDecimal fuelPriceOverride,
            BigDecimal fixedCostOverride
    );

    BigDecimal calculateSegmentDistanceKm(
            BigDecimal lat1, BigDecimal lon1,
            BigDecimal lat2, BigDecimal lon2
    );

    BigDecimal resolveCostPerKm(VehiculeDTO vehicule, BigDecimal fuelPriceOverride);

    @Getter
    @Builder
    class SimulationCalculationResult {
        private BigDecimal coutIsole;
        private BigDecimal coutMutualise;
        private BigDecimal economieEstimee;
        private BigDecimal distanceIsoleeTotale;
        private BigDecimal distanceMutualisee;
        private BigDecimal poidsTotal;
        private BigDecimal volumeTotal;
        private Integer nombreCooperatives;
        private List<BigDecimal> isolatedCostsPerCommande;
        private List<OrderedStop> orderedStops;
    }

    @Getter
    @Builder
    class OrderedStop {
        private int ordre;
        private String type; // COLLECTE or LIVRAISON
        private Long commandeId;
        private BigDecimal latitude;
        private BigDecimal longitude;
    }
}
