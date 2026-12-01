package com.cooplogistic.tournee.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.Objects;

@Entity
@Table(name = "tournee_commande")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TourneeCommande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournee_id", nullable = false)
    @JsonIgnore
    private Tournee tournee;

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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TourneeCommande that = (TourneeCommande) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
