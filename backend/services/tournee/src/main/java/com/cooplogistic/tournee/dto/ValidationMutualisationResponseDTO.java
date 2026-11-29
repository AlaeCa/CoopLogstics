package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.enums.StatutValidation;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationMutualisationResponseDTO {

    private Long id;
    private Long tourneeId;
    private Long cooperativeId;
    private StatutValidation statut;
    private LocalDateTime dateValidation;
}
