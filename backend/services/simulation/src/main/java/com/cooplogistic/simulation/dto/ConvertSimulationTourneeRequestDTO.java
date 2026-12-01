package com.cooplogistic.simulation.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConvertSimulationTourneeRequestDTO {

    private String referenceTournee;

    private Long vehiculeId;

    private Long affectationId;

    @NotNull(message = "La date de départ est obligatoire")
    private LocalDateTime dateDepart;

    private LocalDateTime dateFin;
}
