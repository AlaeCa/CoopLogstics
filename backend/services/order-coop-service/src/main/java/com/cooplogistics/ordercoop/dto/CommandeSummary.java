package com.cooplogistics.ordercoop.dto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
public record CommandeSummary(Long id, String reference, Long cooperativeId, String statut,
                              BigDecimal poidsTotal, BigDecimal volumeTotal,
                              LocalDateTime dateCreation, LocalDateTime livraisonSouhaitee) {}
