package com.cooplogistc.dto;

import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehiculeRequestDTO {

    @NotBlank(message = "L'immatriculation est obligatoire")
    @Size(max = 50, message = "L'immatriculation ne peut excéder 50 caractères")
    private String immatriculation;

    @NotNull(message = "Le type de véhicule est obligatoire")
    private VehiculeType type;

    @NotNull(message = "La capacité en kg est obligatoire")
    @DecimalMin(value = "0.0", message = "La capacité en kg doit être positive ou nulle")
    private BigDecimal capaciteKg;

    @NotNull(message = "La capacité en m3 est obligatoire")
    @DecimalMin(value = "0.0", message = "La capacité en m3 doit être positive ou nulle")
    private BigDecimal capaciteM3;

    @NotNull(message = "Le statut est obligatoire")
    private VehiculeStatut statut;

    @NotNull(message = "La consommation est obligatoire")
    @DecimalMin(value = "0.0", message = "La consommation doit être positive ou nulle")
    private BigDecimal consommation;
}
