package com.cooplogistic.simulation.client.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeDetailDTO {

    private Long id;
    private String reference;
    private Long vehiculeId;
    private Long affectationId;
    private LocalDateTime dateDepart;
    private LocalDateTime dateFin;
    private String statut;
    private BigDecimal distanceTotale;
    private BigDecimal coutTotal;
    private BigDecimal poidsTotalCharge;
    private BigDecimal volumeTotalCharge;
    private List<TourneeArretDTO> arrets;
    private List<TourneeCommandeDTO> commandes;
    private VehiculeDTO vehicule;
}
