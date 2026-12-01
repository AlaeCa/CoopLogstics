package com.cooplogistc.client.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChauffeurDTO {

    private Long id;
    private String keycloakId;
    private String nom;
    private String telephone;
    private String numeroPermis;
    private String statut;
    private List<DisponibiliteDTO> disponibilites;
}
