package com.cooplogistc.dto;

import com.cooplogistc.enums.AffectationStatut;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AffectationVehiculeResponseDTO {

    private Long id;
    private Long vehiculeId;
    private String vehiculeImmatriculation;
    private Long chauffeurId;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private AffectationStatut statut;
}
