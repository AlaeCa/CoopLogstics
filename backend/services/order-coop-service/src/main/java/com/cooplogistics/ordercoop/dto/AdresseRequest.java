package com.cooplogistics.ordercoop.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record AdresseRequest(
        @NotBlank @Size(max=255) String libelle,
        @NotBlank @Size(max=100) String ville,
        @DecimalMin("-90") @DecimalMax("90") @Digits(integer=3, fraction=7) BigDecimal latitude,
        @DecimalMin("-180") @DecimalMax("180") @Digits(integer=3, fraction=7) BigDecimal longitude,
        @Size(max=150) String contact) {}
