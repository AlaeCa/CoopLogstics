
package com.cooplogistics.ordercoop.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "commande")
public class Commande {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cooperative_id", nullable = false)
    private Cooperative cooperative;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adresse_origine_id", nullable = false)
    private Adresse adresseOrigine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "adresse_destination_id", nullable = false)
    private Adresse adresseDestination;

    @Column(name = "reference", length = 80, unique = true, nullable = false)
    private String reference;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "statut", length = 30, nullable = false)
    private String statut;

    @Column(name = "poids_total", precision = 12, scale = 3, nullable = false)
    private BigDecimal poidsTotal = BigDecimal.ZERO;

    @Column(name = "volume_total", precision = 12, scale = 3, nullable = false)
    private BigDecimal volumeTotal = BigDecimal.ZERO;

    @Column(name = "livraison_souhaitee")
    private LocalDateTime livraisonSouhaitee;

    @PrePersist
    private void initializeCreationDate() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }

    public Commande() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getLivraisonSouhaitee() {
        return livraisonSouhaitee;
    }

    public void setLivraisonSouhaitee(LocalDateTime livraisonSouhaitee) {
        this.livraisonSouhaitee = livraisonSouhaitee;
    }

    public BigDecimal getVolumeTotal() {
        return volumeTotal;
    }

    public void setVolumeTotal(BigDecimal volumeTotal) {
        this.volumeTotal = volumeTotal;
    }

    public BigDecimal getPoidsTotal() {
        return poidsTotal;
    }

    public void setPoidsTotal(BigDecimal poidsTotal) {
        this.poidsTotal = poidsTotal;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public Adresse getAdresseDestination() {
        return adresseDestination;
    }

    public void setAdresseDestination(Adresse adresseDestination) {
        this.adresseDestination = adresseDestination;
    }

    public Adresse getAdresseOrigine() {
        return adresseOrigine;
    }

    public void setAdresseOrigine(Adresse adresseOrigine) {
        this.adresseOrigine = adresseOrigine;
    }

    public Cooperative getCooperative() {
        return cooperative;
    }

    public void setCooperative(Cooperative cooperative) {
        this.cooperative = cooperative;
    }

}
