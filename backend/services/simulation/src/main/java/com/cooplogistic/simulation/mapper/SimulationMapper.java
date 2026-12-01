package com.cooplogistic.simulation.mapper;

import com.cooplogistic.simulation.client.dto.VehiculeDTO;
import com.cooplogistic.simulation.dto.SimulationCommandeResponseDTO;
import com.cooplogistic.simulation.dto.SimulationDetailResponseDTO;
import com.cooplogistic.simulation.dto.SimulationResponseDTO;
import com.cooplogistic.simulation.entity.Simulation;
import com.cooplogistic.simulation.entity.SimulationCommande;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.stream.Collectors;

@Component
public class SimulationMapper {

    public SimulationResponseDTO toDTO(Simulation entity) {
        if (entity == null) {
            return null;
        }
        return SimulationResponseDTO.builder()
                .id(entity.getId())
                .reference(entity.getReference())
                .tourneeId(entity.getTourneeId())
                .vehiculeId(entity.getVehiculeId())
                .dateSimulation(entity.getDateSimulation())
                .statut(entity.getStatut())
                .coutIsole(entity.getCoutIsole())
                .coutMutualise(entity.getCoutMutualise())
                .economieEstimee(entity.getEconomieEstimee())
                .tauxEconomiePct(computeSavingsPercentage(entity.getCoutIsole(), entity.getEconomieEstimee()))
                .distanceIsoleeTotale(entity.getDistanceIsoleeTotale())
                .distanceMutualisee(entity.getDistanceMutualisee())
                .poidsTotal(entity.getPoidsTotal())
                .volumeTotal(entity.getVolumeTotal())
                .nombreCooperatives(entity.getNombreCooperatives())
                .build();
    }

    public SimulationDetailResponseDTO toDetailDTO(Simulation entity, VehiculeDTO vehicule) {
        if (entity == null) {
            return null;
        }
        return SimulationDetailResponseDTO.builder()
                .id(entity.getId())
                .reference(entity.getReference())
                .tourneeId(entity.getTourneeId())
                .vehiculeId(entity.getVehiculeId())
                .dateSimulation(entity.getDateSimulation())
                .statut(entity.getStatut())
                .coutIsole(entity.getCoutIsole())
                .coutMutualise(entity.getCoutMutualise())
                .economieEstimee(entity.getEconomieEstimee())
                .tauxEconomiePct(computeSavingsPercentage(entity.getCoutIsole(), entity.getEconomieEstimee()))
                .distanceIsoleeTotale(entity.getDistanceIsoleeTotale())
                .distanceMutualisee(entity.getDistanceMutualisee())
                .poidsTotal(entity.getPoidsTotal())
                .volumeTotal(entity.getVolumeTotal())
                .nombreCooperatives(entity.getNombreCooperatives())
                .commandes(entity.getCommandes() != null ? entity.getCommandes().stream()
                        .map(this::toCommandeDTO)
                        .collect(Collectors.toList()) : Collections.emptyList())
                .vehicule(vehicule)
                .build();
    }

    public SimulationCommandeResponseDTO toCommandeDTO(SimulationCommande entity) {
        if (entity == null) {
            return null;
        }
        return SimulationCommandeResponseDTO.builder()
                .id(entity.getId())
                .commandeId(entity.getCommandeId())
                .cooperativeId(entity.getCooperativeId())
                .poidsCharge(entity.getPoidsCharge())
                .volumeCharge(entity.getVolumeCharge())
                .origineLatitude(entity.getOrigineLatitude())
                .origineLongitude(entity.getOrigineLongitude())
                .destinationLatitude(entity.getDestinationLatitude())
                .destinationLongitude(entity.getDestinationLongitude())
                .coutIsoleEstime(entity.getCoutIsoleEstime())
                .build();
    }

    private BigDecimal computeSavingsPercentage(BigDecimal coutIsole, BigDecimal economieEstimee) {
        if (coutIsole == null || coutIsole.compareTo(BigDecimal.ZERO) <= 0 || economieEstimee == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return economieEstimee
                .multiply(BigDecimal.valueOf(100))
                .divide(coutIsole, 2, RoundingMode.HALF_UP);
    }
}
