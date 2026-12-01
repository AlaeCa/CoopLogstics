package com.cooplogistic.simulation.entity;

import com.cooplogistic.simulation.enums.StatutSimulation;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "simulation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Simulation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reference", length = 100, nullable = false, unique = true)
    private String reference;

    @Column(name = "tournee_id")
    private Long tourneeId;

    @Column(name = "vehicule_id")
    private Long vehiculeId;

    @Column(name = "date_simulation", nullable = false)
    @Builder.Default
    private LocalDateTime dateSimulation = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", length = 30, nullable = false)
    @Builder.Default
    private StatutSimulation statut = StatutSimulation.SIMULEE;

    @Column(name = "cout_isole", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal coutIsole = BigDecimal.ZERO;

    @Column(name = "cout_mutualise", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal coutMutualise = BigDecimal.ZERO;

    @Column(name = "economie_estimee", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal economieEstimee = BigDecimal.ZERO;

    @Column(name = "distance_isolee_totale", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal distanceIsoleeTotale = BigDecimal.ZERO;

    @Column(name = "distance_mutualisee", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal distanceMutualisee = BigDecimal.ZERO;

    @Column(name = "poids_total", precision = 12, scale = 3, nullable = false)
    @Builder.Default
    private BigDecimal poidsTotal = BigDecimal.ZERO;

    @Column(name = "volume_total", precision = 12, scale = 3, nullable = false)
    @Builder.Default
    private BigDecimal volumeTotal = BigDecimal.ZERO;

    @Column(name = "nombre_cooperatives", nullable = false)
    @Builder.Default
    private Integer nombreCooperatives = 0;

    @OneToMany(mappedBy = "simulation", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @Builder.Default
    private List<SimulationCommande> commandes = new ArrayList<>();

    public void addCommande(SimulationCommande commande) {
        commandes.add(commande);
        commande.setSimulation(this);
    }

    public void removeCommande(SimulationCommande commande) {
        commandes.remove(commande);
        commande.setSimulation(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Simulation that = (Simulation) o;
        return Objects.equals(id, that.id) ||
                (reference != null && Objects.equals(reference, that.reference));
    }

    @Override
    public int hashCode() {
        return Objects.hash(reference);
    }
}
