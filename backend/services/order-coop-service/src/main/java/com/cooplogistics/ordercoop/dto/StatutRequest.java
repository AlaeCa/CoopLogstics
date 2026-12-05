package com.cooplogistics.ordercoop.dto;
import jakarta.validation.constraints.NotNull;
public record StatutRequest(@NotNull CommandeStatut statut) {}
