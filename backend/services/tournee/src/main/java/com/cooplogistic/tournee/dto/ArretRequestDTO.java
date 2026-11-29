package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.enums.TypeArret;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArretRequestDTO {

    @NotNull(message = "L'ordre de l'arrêt est obligatoire")
    @Min(value = 1, message = "L'ordre doit être supérieur ou égal à 1")
    private Integer ordre;

    @NotNull(message = "Le type d'arrêt est obligatoire")
    private TypeArret type;

    @NotNull(message = "La latitude est obligatoire")
    @DecimalMin(value = "-90.0", message = "La latitude doit être comprise entre -90 et 90")
    @DecimalMax(value = "90.0", message = "La latitude doit être comprise entre -90 et 90")
    private BigDecimal latitude;

    @NotNull(message = "La longitude est obligatoire")
    @DecimalMin(value = "-180.0", message = "La longitude doit être comprise entre -180 et 180")
    @DecimalMax(value = "180.0", message = "La longitude doit être comprise entre -180 et 180")
    private BigDecimal longitude;

    @NotNull(message = "L'heure prévue est obligatoire")
    private LocalDateTime heurePrevue;

    private LocalDateTime heureReelle;
}
