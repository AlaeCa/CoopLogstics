package com.cooplogistic.simulation.dto;

import com.cooplogistic.simulation.client.dto.VehiculeDTO;
import com.cooplogistic.simulation.enums.StatutSimulation;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationDetailResponseDTO {

    private Long id;
    private String reference;
    private Long tourneeId;
    private Long vehiculeId;
    private LocalDateTime dateSimulation;
    private StatutSimulation statut;
    private BigDecimal coutIsole;
    private BigDecimal coutMutualise;
    private BigDecimal economieEstimee;
    private BigDecimal tauxEconomiePct;
    private BigDecimal distanceIsoleeTotale;
    private BigDecimal distanceMutualisee;
    private BigDecimal poidsTotal;
    private BigDecimal volumeTotal;
    private Integer nombreCooperatives;
    private List<SimulationCommandeResponseDTO> commandes;
    private VehiculeDTO vehicule;
}
