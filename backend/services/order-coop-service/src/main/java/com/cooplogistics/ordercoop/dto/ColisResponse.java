package com.cooplogistics.ordercoop.dto;
import java.math.BigDecimal;
public record ColisResponse(Long id, String codeSuivi, String designation, BigDecimal poids,
                           BigDecimal volume, Boolean fragile, Boolean perissable, String typeProduit) {}
