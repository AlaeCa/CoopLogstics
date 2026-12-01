package com.cooplogistic.simulation.client.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeArretDTO {

    private Long id;
    private Long tourneeId;
    private Integer ordre;
    private String type;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private LocalDateTime heurePrevue;
    private LocalDateTime heureReelle;
}
