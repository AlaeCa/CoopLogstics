package com.cooplogistics.ordercoop.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record ColisRequest(
        @NotBlank @Size(max=255) String designation,
        @NotNull @DecimalMin(value="0", inclusive=false) @Digits(integer=9, fraction=3) BigDecimal poids,
        @NotNull @DecimalMin("0") @Digits(integer=9, fraction=3) BigDecimal volume,
        Boolean fragile, Boolean perissable, @Size(max=100) String typeProduit) {}
