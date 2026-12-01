package com.cooplogistic.costallocation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepartitionPersonnaliseeRequestDTO {

    @DecimalMin(value = "0.0", message = "Le coût total ne peut pas être négatif")
    private BigDecimal coutTotalOverride;

    @Builder.Default
    private boolean recalculer = false;

    @NotEmpty(message = "La liste des parts par coopérative est obligatoire")
    @Valid
    private List<CooperativePartDTO> repartitions;
}
