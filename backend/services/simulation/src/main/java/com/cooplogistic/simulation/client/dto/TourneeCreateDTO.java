package com.cooplogistic.simulation.client.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeCreateDTO {

    private String reference;
    private Long vehiculeId;
    private Long affectationId;
    private LocalDateTime dateDepart;
    private LocalDateTime dateFin;
    private String statut;
    private BigDecimal distanceTotale;
    private BigDecimal coutTotal;
}
