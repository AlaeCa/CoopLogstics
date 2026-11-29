package com.cooplogistic.tournee.entity;

import com.cooplogistic.tournee.enums.StatutTournee;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "tournee")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Tournee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference", length = 100, nullable = false, unique = true)
    private String reference;

    @Column(name = "vehicule_id")
    private Long vehiculeId;

    @Column(name = "affectation_id")
    private Long affectationId;

    @Column(name = "date_depart", nullable = false)
    private LocalDateTime dateDepart;

    @Column(name = "date_fin")
    private LocalDateTime dateFin;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", length = 30, nullable = false)
    private StatutTournee statut;

    @Column(name = "distance_totale", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal distanceTotale = BigDecimal.ZERO;

    @Column(name = "cout_total", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal coutTotal = BigDecimal.ZERO;

    @OneToMany(mappedBy = "tournee", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @Builder.Default
    @OrderBy("ordre ASC")
    private List<Arret> arrets = new ArrayList<>();

    @OneToMany(mappedBy = "tournee", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @Builder.Default
    private List<TourneeCommande> commandes = new ArrayList<>();

    @OneToMany(mappedBy = "tournee", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @Builder.Default
    private List<ValidationMutualisation> validations = new ArrayList<>();

    public void addArret(Arret arret) {
        arrets.add(arret);
        arret.setTournee(this);
    }

    public void removeArret(Arret arret) {
        arrets.remove(arret);
        arret.setTournee(null);
    }

    public void addCommande(TourneeCommande commande) {
        commandes.add(commande);
        commande.setTournee(this);
    }

    public void removeCommande(TourneeCommande commande) {
        commandes.remove(commande);
        commande.setTournee(null);
    }

    public void addValidation(ValidationMutualisation validation) {
        validations.add(validation);
        validation.setTournee(this);
    }

    public void removeValidation(ValidationMutualisation validation) {
        validations.remove(validation);
        validation.setTournee(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Tournee tournee = (Tournee) o;
        return Objects.equals(id, tournee.id) ||
                (reference != null && Objects.equals(reference, tournee.reference));
    }

    @Override
    public int hashCode() {
        return Objects.hash(reference);
    }
}
