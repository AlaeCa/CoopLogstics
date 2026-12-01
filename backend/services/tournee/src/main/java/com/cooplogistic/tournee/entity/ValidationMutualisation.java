package com.cooplogistic.tournee.entity;

import com.cooplogistic.tournee.enums.StatutValidation;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "validation_mutualisation")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ValidationMutualisation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournee_id", nullable = false)
    @JsonIgnore
    private Tournee tournee;

    @Column(name = "cooperative_id", nullable = false)
    private Long cooperativeId;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", length = 30, nullable = false)
    private StatutValidation statut;

    @Column(name = "date_validation")
    private LocalDateTime dateValidation;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ValidationMutualisation that = (ValidationMutualisation) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
