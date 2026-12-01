package com.cooplogistic.simulation.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationCommandeResponseDTO {

    private Long id;
    private Long commandeId;
    private Long cooperativeId;
    private BigDecimal poidsCharge;
    private BigDecimal volumeCharge;
    private BigDecimal origineLatitude;
    private BigDecimal origineLongitude;
    private BigDecimal destinationLatitude;
    private BigDecimal destinationLongitude;
    private BigDecimal coutIsoleEstime;
}
