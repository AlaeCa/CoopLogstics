package com.cooplogistic.chauffeur.dto.request;

import com.cooplogistic.chauffeur.enums.StatutDisponibilite;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DisponibiliteRequestDTO {

    @NotNull(message = "L'identifiant du chauffeur est obligatoire")
    private Long chauffeurId;

    @NotNull(message = "La date de début est obligatoire")
    private LocalDateTime dateDebut;

    @NotNull(message = "La date de fin est obligatoire")
    private LocalDateTime dateFin;

    @NotNull(message = "Le statut est obligatoire")
    private StatutDisponibilite statut;
}
