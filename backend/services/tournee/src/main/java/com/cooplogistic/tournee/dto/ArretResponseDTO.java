package com.cooplogistic.tournee.dto;

import com.cooplogistic.tournee.enums.TypeArret;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArretResponseDTO {

    private Long id;
    private Long tourneeId;
    private Integer ordre;
    private TypeArret type;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private LocalDateTime heurePrevue;
    private LocalDateTime heureReelle;
}
