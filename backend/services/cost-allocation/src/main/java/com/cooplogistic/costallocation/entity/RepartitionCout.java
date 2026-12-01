package com.cooplogistic.costallocation.entity;

import com.cooplogistic.costallocation.enums.MethodeRepartition;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "repartition_cout",
        uniqueConstraints = @UniqueConstraint(name = "uq_repartition_tournee_coop", columnNames = {"tournee_id", "cooperative_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepartitionCout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tournee_id", nullable = false)
    private Long tourneeId;

    @Column(name = "cooperative_id", nullable = false)
    private Long cooperativeId;

    @Column(name = "montant", precision = 12, scale = 2, nullable = false)
    private BigDecimal montant;

    @Column(name = "pourcentage", precision = 5, scale = 2, nullable = false)
    private BigDecimal pourcentage;

    @Enumerated(EnumType.STRING)
    @Column(name = "methode", length = 30, nullable = false)
    private MethodeRepartition methode;

    @Column(name = "cout_total_tournee", precision = 12, scale = 2, nullable = false)
    private BigDecimal coutTotalTournee;

    @Column(name = "date_calcul", nullable = false)
    @Builder.Default
    private LocalDateTime dateCalcul = LocalDateTime.now();

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RepartitionCout that = (RepartitionCout) o;
        return Objects.equals(id, that.id) ||
                (tourneeId != null && cooperativeId != null
                        && Objects.equals(tourneeId, that.tourneeId)
                        && Objects.equals(cooperativeId, that.cooperativeId));
    }

    @Override
    public int hashCode() {
        return Objects.hash(tourneeId, cooperativeId);
    }
}
