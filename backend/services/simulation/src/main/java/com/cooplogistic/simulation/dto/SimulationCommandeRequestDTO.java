package com.cooplogistic.simulation.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationCommandeRequestDTO {

    @NotNull(message = "L'identifiant de la commande est obligatoire")
    private Long commandeId;

    @NotNull(message = "L'identifiant de la coopérative est obligatoire")
    private Long cooperativeId;

    @NotNull(message = "Le poids de charge est obligatoire")
    @DecimalMin(value = "0.0", message = "Le poids ne peut pas être négatif")
    private BigDecimal poidsCharge;

    @NotNull(message = "Le volume de charge est obligatoire")
    @DecimalMin(value = "0.0", message = "Le volume ne peut pas être négatif")
    private BigDecimal volumeCharge;

    @NotNull(message = "La latitude d'origine est obligatoire")
    @DecimalMin(value = "-90.0", message = "La latitude doit être comprise entre -90 et 90")
    @DecimalMax(value = "90.0", message = "La latitude doit être comprise entre -90 et 90")
    private BigDecimal origineLatitude;

    @NotNull(message = "La longitude d'origine est obligatoire")
    @DecimalMin(value = "-180.0", message = "La longitude doit être comprise entre -180 et 180")
    @DecimalMax(value = "180.0", message = "La longitude doit être comprise entre -180 et 180")
    private BigDecimal origineLongitude;

    @NotNull(message = "La latitude de destination est obligatoire")
    @DecimalMin(value = "-90.0", message = "La latitude doit être comprise entre -90 et 90")
    @DecimalMax(value = "90.0", message = "La latitude doit être comprise entre -90 et 90")
    private BigDecimal destinationLatitude;

    @NotNull(message = "La longitude de destination est obligatoire")
    @DecimalMin(value = "-180.0", message = "La longitude doit être comprise entre -180 et 180")
    @DecimalMax(value = "180.0", message = "La longitude doit être comprise entre -180 et 180")
    private BigDecimal destinationLongitude;
}
