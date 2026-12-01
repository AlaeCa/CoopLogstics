package com.cooplogistic.simulation.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationRequestDTO {

    private String reference;

    private Long vehiculeId;

    private Long tourneeId;

    @DecimalMin(value = "0.0", message = "Le prix du carburant ne peut pas être négatif")
    private BigDecimal prixCarburantParLitre;

    @DecimalMin(value = "0.0", message = "Le coût fixe par trajet ne peut pas être négatif")
    private BigDecimal coutFixeParTrajet;

    @NotEmpty(message = "La simulation doit contenir au moins une commande")
    @Valid
    private List<SimulationCommandeRequestDTO> commandes;
}
