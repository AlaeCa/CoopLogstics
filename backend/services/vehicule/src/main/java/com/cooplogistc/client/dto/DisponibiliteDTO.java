package com.cooplogistc.client.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DisponibiliteDTO {

    private Long id;
    private Long chauffeurId;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private String statut;
}
