package com.cooplogistic.tournee.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeCommandeRequestDTO {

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
}
