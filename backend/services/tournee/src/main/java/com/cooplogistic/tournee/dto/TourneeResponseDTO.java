package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.enums.StatutTournee;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeResponseDTO {

    private Long id;
    private String reference;
    private Long vehiculeId;
    private Long affectationId;
    private LocalDateTime dateDepart;
    private LocalDateTime dateFin;
    private StatutTournee statut;
    private BigDecimal distanceTotale;
    private BigDecimal coutTotal;
}
