package com.cooplogistics.ordercoop.dto;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
public record CommandeResponse(Long id, String reference, Long cooperativeId, String statut,
        BigDecimal poidsTotal, BigDecimal volumeTotal, LocalDateTime dateCreation,
        LocalDateTime livraisonSouhaitee, AdresseResponse adresseOrigine,
        AdresseResponse adresseDestination, List<ColisResponse> colis) {}
