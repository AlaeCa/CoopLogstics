package com.cooplogistic.tournee.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ArretPassageDTO {

    @NotNull(message = "L'heure réelle est obligatoire")
    private LocalDateTime heureReelle;
}
