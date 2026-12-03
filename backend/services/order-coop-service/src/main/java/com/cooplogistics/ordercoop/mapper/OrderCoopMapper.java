package com.cooplogistics.ordercoop.mapper;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.entity.*;
import org.springframework.stereotype.Component;
import java.util.List;
@Component
public class OrderCoopMapper {
    public void update(Cooperative value, CooperativeRequest request) {
        value.setNom(request.nom().strip()); value.setIce(request.ice().strip());
        value.setAdresseSiege(request.adresseSiege()); value.setVille(request.ville());
        value.setTelephone(request.telephone()); value.setStatut(request.statut().strip());
    }
    public CooperativeResponse cooperative(Cooperative value) {
        return new CooperativeResponse(value.getId(), value.getNom(), value.getIce(), value.getAdresseSiege(),
                value.getVille(), value.getTelephone(), value.getStatut());
    }
    public Adresse adresse(AdresseRequest request) {
        Adresse value = new Adresse(); value.setLibelle(request.libelle().strip()); value.setVille(request.ville().strip());
        value.setLatitude(request.latitude()); value.setLongitude(request.longitude()); value.setContact(request.contact());
        return value;
    }
    public AdresseResponse adresse(Adresse value) {
        return new AdresseResponse(value.getId(), value.getLibelle(), value.getVille(), value.getLatitude(), value.getLongitude(), value.getContact());
    }
    public Colis colis(ColisRequest request, Commande commande, String code) {
        Colis value = new Colis(); value.setCommande(commande); value.setCodeSuivi(code);
        value.setDesignation(request.designation().strip()); value.setPoids(request.poids()); value.setVolume(request.volume());
        value.setFragile(Boolean.TRUE.equals(request.fragile())); value.setPerissable(Boolean.TRUE.equals(request.perissable())); value.setTypeProduit(request.typeProduit());
        return value;
    }
    public ColisResponse colis(Colis value) {
        return new ColisResponse(value.getId(), value.getCodeSuivi(), value.getDesignation(), value.getPoids(),
                value.getVolume(), value.getFragile(), value.getPerissable(), value.getTypeProduit());
    }
    public CommandeSummary summary(Commande value) {
        return new CommandeSummary(value.getId(), value.getReference(), value.getCooperative().getId(), value.getStatut(),
                value.getPoidsTotal(), value.getVolumeTotal(), value.getDateCreation(), value.getLivraisonSouhaitee());
    }
    public CommandeResponse detail(Commande value, List<Colis> parcels) {
        return new CommandeResponse(value.getId(), value.getReference(), value.getCooperative().getId(), value.getStatut(),
                value.getPoidsTotal(), value.getVolumeTotal(), value.getDateCreation(), value.getLivraisonSouhaitee(),
                adresse(value.getAdresseOrigine()), adresse(value.getAdresseDestination()), parcels.stream().map(this::colis).toList());
    }
}
