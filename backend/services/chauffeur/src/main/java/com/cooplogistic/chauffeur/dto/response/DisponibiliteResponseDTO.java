package com.cooplogistic.chauffeur.dto.response;

import com.cooplogistic.chauffeur.enums.StatutDisponibilite;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DisponibiliteResponseDTO {

    private Long id;
    private Long chauffeurId;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private StatutDisponibilite statut;
}
