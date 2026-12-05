package com.cooplogistics.ordercoop.dto;
import java.math.BigDecimal;
public record AdresseResponse(Long id, String libelle, String ville, BigDecimal latitude,
                              BigDecimal longitude, String contact) {}
