package com.cooplogistic.chauffeur.dto.request;

import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChauffeurRequestDTO {

    @NotBlank(message = "Le Keycloak ID est obligatoire")
    @Size(max = 100, message = "Le Keycloak ID ne doit pas dépasser 100 caractères")
    private String keycloakId;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 150, message = "Le nom ne doit pas dépasser 150 caractères")
    private String nom;

    @NotBlank(message = "Le numéro de téléphone est obligatoire")
    @Size(max = 30, message = "Le numéro de téléphone ne doit pas dépasser 30 caractères")
    private String telephone;

    @NotBlank(message = "Le numéro de permis est obligatoire")
    @Size(max = 50, message = "Le numéro de permis ne doit pas dépasser 50 caractères")
    private String numeroPermis;

    @NotNull(message = "Le statut est obligatoire")
    private StatutChauffeur statut;
}
