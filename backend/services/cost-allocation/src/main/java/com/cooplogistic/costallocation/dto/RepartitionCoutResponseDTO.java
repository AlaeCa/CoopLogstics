package com.cooplogistic.costallocation.dto;

import com.cooplogistic.costallocation.enums.MethodeRepartition;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepartitionCoutResponseDTO {

    private Long id;
    private Long tourneeId;
    private Long cooperativeId;
    private BigDecimal montant;
    private BigDecimal pourcentage;
    private MethodeRepartition methode;
    private BigDecimal coutTotalTournee;
    private LocalDateTime dateCalcul;
}
