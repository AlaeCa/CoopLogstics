package com.cooplogistic.costallocation.client.dto;

import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeCommandeDTO {

    private Long id;
    private Long tourneeId;
    private Long commandeId;
    private Long cooperativeId;
    private BigDecimal poidsCharge;
    private BigDecimal volumeCharge;
}
