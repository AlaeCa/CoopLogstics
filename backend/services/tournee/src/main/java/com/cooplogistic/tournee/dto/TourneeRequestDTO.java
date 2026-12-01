package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.enums.StatutTournee;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeRequestDTO {

    @NotBlank(message = "La référence de la tournée est obligatoire")
    private String reference;

    private Long vehiculeId;

    private Long affectationId;

    @NotNull(message = "La date de départ est obligatoire")
    private LocalDateTime dateDepart;

    private LocalDateTime dateFin;

    private StatutTournee statut;

    @DecimalMin(value = "0.0", message = "La distance totale ne peut pas être négative")
    private BigDecimal distanceTotale;

    @DecimalMin(value = "0.0", message = "Le coût total ne peut pas être négatif")
    private BigDecimal coutTotal;
}
