package com.cooplogistic.simulation.client.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehiculeDTO {

    private Long id;
    private String immatriculation;
    private String type;
    private BigDecimal capaciteKg;
    private BigDecimal capaciteM3;
    private String statut;
    private BigDecimal consommation;
}
