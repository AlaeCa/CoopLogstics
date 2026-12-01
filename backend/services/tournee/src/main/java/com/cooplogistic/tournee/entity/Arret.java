package com.cooplogistic.tournee.entity;

import com.cooplogistic.tournee.enums.TypeArret;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "arret")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Arret {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tournee_id", nullable = false)
    @JsonIgnore
    private Tournee tournee;

    @Column(name = "ordre", nullable = false)
    private Integer ordre;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 30, nullable = false)
    private TypeArret type;

    @Column(name = "latitude", precision = 10, scale = 7, nullable = false)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 10, scale = 7, nullable = false)
    private BigDecimal longitude;

    @Column(name = "heure_prevue", nullable = false)
    private LocalDateTime heurePrevue;

    @Column(name = "heure_reelle")
    private LocalDateTime heureReelle;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Arret arret = (Arret) o;
        return Objects.equals(id, arret.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
