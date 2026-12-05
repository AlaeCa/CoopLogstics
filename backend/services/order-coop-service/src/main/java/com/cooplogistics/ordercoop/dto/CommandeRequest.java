package com.cooplogistics.ordercoop.dto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.List;
/** Totals, status, reference and tracking codes are exclusively server-owned. */
public record CommandeRequest(
        @NotNull @Positive Long cooperativeId,
        @NotNull @Positive Long adresseOrigineId,
        @NotNull @Positive Long adresseDestinationId,
        LocalDateTime livraisonSouhaitee,
        @NotEmpty @Size(max=100) List<@NotNull @Valid ColisRequest> colis) {}
