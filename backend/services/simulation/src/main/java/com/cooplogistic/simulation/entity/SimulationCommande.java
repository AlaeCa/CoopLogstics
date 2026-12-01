package com.cooplogistic.simulation.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "simulation_commande")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SimulationCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "simulation_id", nullable = false)
    @JsonIgnore
    private Simulation simulation;

    @Column(name = "commande_id", nullable = false)
    private Long commandeId;

    @Column(name = "cooperative_id", nullable = false)
    private Long cooperativeId;

    @Column(name = "poids_charge", precision = 12, scale = 3, nullable = false)
    @Builder.Default
    private BigDecimal poidsCharge = BigDecimal.ZERO;

    @Column(name = "volume_charge", precision = 12, scale = 3, nullable = false)
    @Builder.Default
    private BigDecimal volumeCharge = BigDecimal.ZERO;

    @Column(name = "origine_latitude", precision = 10, scale = 7, nullable = false)
    private BigDecimal origineLatitude;

    @Column(name = "origine_longitude", precision = 10, scale = 7, nullable = false)
    private BigDecimal origineLongitude;

    @Column(name = "destination_latitude", precision = 10, scale = 7, nullable = false)
    private BigDecimal destinationLatitude;

    @Column(name = "destination_longitude", precision = 10, scale = 7, nullable = false)
    private BigDecimal destinationLongitude;

    @Column(name = "cout_isole_estime", precision = 12, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal coutIsoleEstime = BigDecimal.ZERO;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SimulationCommande that = (SimulationCommande) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
