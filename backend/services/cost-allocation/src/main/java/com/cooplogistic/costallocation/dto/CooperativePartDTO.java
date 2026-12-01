package com.cooplogistic.costallocation.dto;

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
public class CooperativePartDTO {

    @NotNull(message = "L'identifiant de la coopérative est obligatoire")
    private Long cooperativeId;

    @NotNull(message = "Le pourcentage est obligatoire")
    @DecimalMin(value = "0.0", message = "Le pourcentage ne peut pas être négatif")
    @DecimalMax(value = "100.0", message = "Le pourcentage ne peut pas dépasser 100")
    private BigDecimal pourcentage;
}
