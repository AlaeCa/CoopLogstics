package com.cooplogistic.chauffeur.entity;

import com.cooplogistic.chauffeur.enums.StatutChauffeur;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "chauffeur")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(of = "id")
public class Chauffeur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "keycloak_id", nullable = false, unique = true, length = 100)
    private String keycloakId;

    @Column(name = "nom", nullable = false, length = 150)
    private String nom;

    @Column(name = "telephone", nullable = false, length = 30)
    private String telephone;

    @Column(name = "numero_permis", nullable = false, unique = true, length = 50)
    private String numeroPermis;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    private StatutChauffeur statut;

    @OneToMany(mappedBy = "chauffeur", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Disponibilite> disponibilites = new ArrayList<>();

    public void addDisponibilite(Disponibilite disponibilite) {
        disponibilites.add(disponibilite);
        disponibilite.setChauffeur(this);
    }

    public void removeDisponibilite(Disponibilite disponibilite) {
        disponibilites.remove(disponibilite);
        disponibilite.setChauffeur(null);
    }
}
