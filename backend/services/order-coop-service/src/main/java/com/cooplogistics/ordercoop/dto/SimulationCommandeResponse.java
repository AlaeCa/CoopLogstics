package com.cooplogistics.ordercoop.dto;
import java.math.BigDecimal;
/** Field names match simulation-service's SimulationCommandeRequestDTO. */
public record SimulationCommandeResponse(Long commandeId, Long cooperativeId,
        BigDecimal poidsCharge, BigDecimal volumeCharge, BigDecimal origineLatitude,
        BigDecimal origineLongitude, BigDecimal destinationLatitude, BigDecimal destinationLongitude) {}
