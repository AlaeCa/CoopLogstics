package com.cooplogistic.costallocation.dto;

import com.cooplogistic.costallocation.enums.MethodeRepartition;
import lombok.*;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeRepartitionSummaryDTO {

    private Long tourneeId;
    private String referenceTournee;
    private BigDecimal coutTotal;
    private MethodeRepartition methode;
    private Integer nombreCooperatives;
    private List<RepartitionCoutResponseDTO> repartitions;
}
