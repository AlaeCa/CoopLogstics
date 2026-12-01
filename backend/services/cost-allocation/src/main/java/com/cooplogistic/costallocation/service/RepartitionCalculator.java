package com.cooplogistic.costallocation.service;

import com.cooplogistic.costallocation.client.dto.TourneeCommandeDTO;
import com.cooplogistic.costallocation.dto.CooperativePartDTO;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

public interface RepartitionCalculator {

    List<AllocatedShare> calculate(
            List<TourneeCommandeDTO> commandes,
            BigDecimal coutTotal,
            MethodeRepartition methode
    );

    List<AllocatedShare> calculateCustom(
            List<CooperativePartDTO> parts,
            BigDecimal coutTotal
    );

    @Getter
    @Builder
    class AllocatedShare {
        private Long cooperativeId;
        private BigDecimal pourcentage;
        private BigDecimal montant;
    }
}
