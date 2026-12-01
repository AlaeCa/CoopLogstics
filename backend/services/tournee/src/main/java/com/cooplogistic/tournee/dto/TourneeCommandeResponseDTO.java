package com.cooplogistic.tournee.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeCommandeResponseDTO {

    private Long id;
    private Long tourneeId;
    private Long commandeId;
    private Long cooperativeId;
    private BigDecimal poidsCharge;
    private BigDecimal volumeCharge;
}
