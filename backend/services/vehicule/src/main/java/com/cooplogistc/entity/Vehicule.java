package com.cooplogistc.entity;

import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "vehicule")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Vehicule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "immatriculation", length = 50, nullable = false, unique = true)
    private String immatriculation;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", length = 50, nullable = false)
    private VehiculeType type;

    @Column(name = "capacite_kg", precision = 10, scale = 2, nullable = false)
    private BigDecimal capaciteKg;

    @Column(name = "capacite_m3", precision = 10, scale = 2, nullable = false)
    private BigDecimal capaciteM3;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", length = 30, nullable = false)
    private VehiculeStatut statut;

    @Column(name = "consommation", precision = 6, scale = 2, nullable = false)
    private BigDecimal consommation;

    @OneToMany(mappedBy = "vehicule", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @Builder.Default
    private List<Maintenance> maintenances = new ArrayList<>();

    @OneToMany(mappedBy = "vehicule", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    @Builder.Default
    private List<AffectationVehicule> affectations = new ArrayList<>();

    public void addMaintenance(Maintenance maintenance) {
        maintenances.add(maintenance);
        maintenance.setVehicule(this);
    }

    public void removeMaintenance(Maintenance maintenance) {
        maintenances.remove(maintenance);
        maintenance.setVehicule(null);
    }

    public void addAffectation(AffectationVehicule affectation) {
        affectations.add(affectation);
        affectation.setVehicule(this);
    }

    public void removeAffectation(AffectationVehicule affectation) {
        affectations.remove(affectation);
        affectation.setVehicule(null);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Vehicule vehicule = (Vehicule) o;
        return Objects.equals(id, vehicule.id) ||
                (immatriculation != null && Objects.equals(immatriculation, vehicule.immatriculation));
    }

    @Override
    public int hashCode() {
        return Objects.hash(immatriculation);
    }
}
