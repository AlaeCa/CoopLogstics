package com.cooplogistic.costallocation.dto;

import com.cooplogistic.costallocation.enums.MethodeRepartition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CalculRepartitionRequestDTO {

    @NotNull(message = "La méthode de répartition est obligatoire")
    private MethodeRepartition methode;

    @DecimalMin(value = "0.0", message = "Le coût total ne peut pas être négatif")
    private BigDecimal coutTotalOverride;

    @Builder.Default
    private boolean recalculer = false;
}
