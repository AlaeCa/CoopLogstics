package com.cooplogistc.dto;

import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehiculeResponseDTO {

    private Long id;
    private String immatriculation;
    private VehiculeType type;
    private BigDecimal capaciteKg;
    private BigDecimal capaciteM3;
    private VehiculeStatut statut;
    private BigDecimal consommation;
}
