package com.cooplogistics.ordercoop.dto;
import jakarta.validation.constraints.*;
public record CooperativeRequest(
        @NotBlank @Size(max=150) String nom,
        @NotBlank @Size(max=30) String ice,
        @Size(max=4000) String adresseSiege,
        @Size(max=100) String ville,
        @Size(max=30) String telephone,
        @NotBlank @Size(max=30) String statut) {}
