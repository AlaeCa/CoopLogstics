package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.client.dto.VehiculeDTO;
import com.cooplogistic.tournee.enums.StatutTournee;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeDetailResponseDTO {

    private Long id;
    private String reference;
    private Long vehiculeId;
    private Long affectationId;
    private LocalDateTime dateDepart;
    private LocalDateTime dateFin;
    private StatutTournee statut;
    private BigDecimal distanceTotale;
    private BigDecimal coutTotal;
    private BigDecimal poidsTotalCharge;
    private BigDecimal volumeTotalCharge;
    private List<ArretResponseDTO> arrets;
    private List<TourneeCommandeResponseDTO> commandes;
    private List<ValidationMutualisationResponseDTO> validations;
    private VehiculeDTO vehicule;
}
