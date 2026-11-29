package com.cooplogistic.chauffeur.dto.response;

import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChauffeurResponseDTO {

    private Long id;
    private String keycloakId;
    private String nom;
    private String telephone;
    private String numeroPermis;
    private StatutChauffeur statut;
}
