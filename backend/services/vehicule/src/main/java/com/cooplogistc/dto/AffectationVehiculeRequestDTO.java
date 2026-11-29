package com.cooplogistc.dto;

import com.cooplogistc.enums.AffectationStatut;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AffectationVehiculeRequestDTO {

    @NotNull(message = "L'ID du véhicule est obligatoire")
    private Long vehiculeId;

    private Long chauffeurId;

    @NotNull(message = "La date de début est obligatoire")
    private LocalDateTime dateDebut;

    private LocalDateTime dateFin;

    @NotNull(message = "Le statut d'affectation est obligatoire")
    private AffectationStatut statut;
}
