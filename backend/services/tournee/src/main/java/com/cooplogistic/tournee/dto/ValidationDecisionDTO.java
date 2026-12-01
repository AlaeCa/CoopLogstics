package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.enums.StatutValidation;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationDecisionDTO {

    @NotNull(message = "La décision est obligatoire (ACCEPTEE ou REFUSEE)")
    private StatutValidation decision;
}
