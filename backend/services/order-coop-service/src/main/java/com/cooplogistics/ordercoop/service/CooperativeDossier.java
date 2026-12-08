package com.cooplogistics.ordercoop.service;

import com.cooplogistics.ordercoop.dto.PageResponse;
import com.cooplogistics.ordercoop.entity.*;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.repository.*;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.*;

@Service
@Transactional(readOnly=true)
public class CooperativeDossier {
    private final CooperativeAuthorizationService auth;
    private final CommandeRepository orders;
    private final ReclamationRepository claims;
    private final FactureRepository bills;
    private final JdbcTemplate db;
    public CooperativeDossier(CooperativeAuthorizationService auth,CommandeRepository orders,ReclamationRepository claims,FactureRepository bills,JdbcTemplate db){
        this.auth=auth;this.orders=orders;this.claims=claims;this.bills=bills;this.db=db;
    }
    public record ClaimInput(@NotNull @Positive Long commandeId,@NotBlank @Size(max=50) String type,@NotBlank @Size(max=4000) String description){}
    public record Claim(long id,long commandeId,String type,String description,String statut,LocalDateTime dateCreation){
        static Claim of(Reclamation r){return new Claim(r.getId(),r.getCommande().getId(),r.getType(),r.getDescription(),r.getStatut(),r.getDateCreation());}
    }
    public record Bill(long id,long commandeId,String numero,BigDecimal montantTotal,String statutPaiement,LocalDate dateEmission,String devise){
        static Bill of(Facture f){return new Bill(f.getId(),f.getCommande().getId(),f.getNumero(),f.getMontantTotal(),f.getStatutPaiement(),f.getDateEmission(),null);}
    }
    public enum Decision {RESOLUE,REJETEE}
    public record Windows(@NotNull OffsetDateTime collecteDebut,@NotNull OffsetDateTime collecteFin,@NotNull OffsetDateTime livraisonDebut,@NotNull OffsetDateTime livraisonFin){}
    public long scope(Long coop){auth.requireRole("MEMBRE_COOP","ADMIN_COOP");return auth.requireCooperative(coop);}
    private Commande order(long id,long coop){return orders.findByIdAndCooperative_Id(id,coop).orElseThrow(()->ApiException.notFound("Commande"));}
    @Transactional public Claim open(Long coop,ClaimInput input){
        var r=new Reclamation();r.setCommande(order(input.commandeId(),scope(coop)));r.setType(input.type());r.setDescription(input.description());r.setStatut("OUVERTE");
        return Claim.of(claims.saveAndFlush(r));
    }
    private Reclamation lookup(long id,long coop){return claims.findByIdAndCommande_Cooperative_Id(id,coop).orElseThrow(()->ApiException.notFound("Reclamation"));}
    public Claim claim(Long coop,long id){return Claim.of(lookup(id,scope(coop)));}
    public PageResponse<Claim> claims(Long coop,String statut,Pageable page){
        long tenant=scope(coop);
        var found=statut==null?claims.findByCommande_Cooperative_Id(tenant,page):claims.findByCommande_Cooperative_IdAndStatut(tenant,statut,page);
        return PageResponse.from(found.map(Claim::of));
    }
    @Transactional public Claim decide(Long coop,long id,Decision decision,String motif){
        long tenant=scope(coop);auth.requireOwnCooperativeAdministration(tenant);
        if(decision==Decision.REJETEE && (motif==null || motif.isBlank()))throw ApiException.badRequest("Motif de rejet obligatoire");
        if(db.update("update reclamation r set statut=? from commande c where r.id=? and c.id=r.commande_id and c.cooperative_id=? and r.statut='OUVERTE'",decision.name(),id,tenant)==0){
            lookup(id,tenant);throw ApiException.conflict("Réclamation déjà traitée ou statut historique");
        }
        db.update("insert into reclamation_decision(reclamation_id,statut,motif,auteur) values(?,?,?,?)",id,decision.name(),motif,auth.subject());
        return Claim.of(lookup(id,tenant));
    }
    public Bill bill(Long coop,long id){
        long tenant=scope(coop);
        return bills.findByIdAndCooperative_IdAndCommande_Cooperative_Id(id,tenant,tenant).map(Bill::of).orElseThrow(()->ApiException.notFound("Facture"));
    }
    public PageResponse<Bill> bills(Long coop,Pageable page){
        long tenant=scope(coop);return PageResponse.from(bills.findByCooperative_IdAndCommande_Cooperative_Id(tenant,tenant,page).map(Bill::of));
    }
    @Transactional public Windows setWindows(Long coop,long id,Windows w){
        long tenant=scope(coop);order(id,tenant);
        if(!w.collecteDebut().isBefore(w.collecteFin()) || w.collecteFin().isAfter(w.livraisonDebut()) || !w.livraisonDebut().isBefore(w.livraisonFin()))
            throw ApiException.badRequest("Créneaux de collecte et livraison incohérents");
        db.update("insert into commande_creneau values(?,?,?,?,?) on conflict(commande_id) do update set collecte_debut=excluded.collecte_debut, collecte_fin=excluded.collecte_fin, livraison_debut=excluded.livraison_debut, livraison_fin=excluded.livraison_fin",id,w.collecteDebut(),w.collecteFin(),w.livraisonDebut(),w.livraisonFin());
        return w;
    }
    public record Tracking(long commandeId,String reference,String statutCommande,Windows creneaux,Long tourneeId,String statutLivraison,Long livraisonId,OffsetDateTime derniereSynchronisation){}
    public Tracking tracking(Long coop,long id){
        var c=order(id,scope(coop));
        var windows=db.query("select collecte_debut,collecte_fin,livraison_debut,livraison_fin from commande_creneau where commande_id=?", (r,i)->new Windows(r.getObject(1,OffsetDateTime.class),r.getObject(2,OffsetDateTime.class),r.getObject(3,OffsetDateTime.class),r.getObject(4,OffsetDateTime.class)),id);
        var slot=windows.stream().findFirst().orElse(null);
        return db.query("select tournee_id,statut_livraison,livraison_id,synced_at from order_tracking where commande_id=?",
            (r,i)->new Tracking(id,c.getReference(),c.getStatut(),slot,r.getLong(1),r.getString(2),r.getObject(3,Long.class),r.getObject(4,OffsetDateTime.class)),id)
            .stream().findFirst().orElseGet(()->new Tracking(id,c.getReference(),c.getStatut(),slot,null,null,null,null));
    }
}
