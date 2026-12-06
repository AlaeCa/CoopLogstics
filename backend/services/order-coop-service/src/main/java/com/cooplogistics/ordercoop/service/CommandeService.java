package com.cooplogistics.ordercoop.service;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
import com.cooplogistics.ordercoop.messaging.OrderOutbox;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.entity.*;
import com.cooplogistics.ordercoop.exception.ApiException;
import com.cooplogistics.ordercoop.mapper.OrderCoopMapper;
import com.cooplogistics.ordercoop.repository.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import java.math.BigDecimal;
import java.util.List;

@Service @Validated @Transactional(readOnly=true)
public class CommandeService {
    private static final BigDecimal MAX_TOTAL = new BigDecimal("999999999.999");
    private final CommandeRepository commandes;
    private final CooperativeRepository cooperatives;
    private final AdresseRepository adresses;
    private final ColisRepository colis;
    private final OrderCoopMapper mapper;
    private final CooperativeAuthorizationService access;
    private final ReferenceGenerator references;
    private final CommandeStatusPolicy statuses;
    private final OrderOutbox outbox;
    public CommandeService(CommandeRepository commandes, CooperativeRepository cooperatives,
            AdresseRepository adresses, ColisRepository colis, OrderCoopMapper mapper,
            CooperativeAuthorizationService access, ReferenceGenerator references, CommandeStatusPolicy statuses, OrderOutbox outbox) {
        this.outbox=outbox;
        this.commandes=commandes; this.cooperatives=cooperatives; this.adresses=adresses; this.colis=colis;
        this.mapper=mapper; this.access=access; this.references=references; this.statuses=statuses;
    }
    @Transactional
    public CommandeResponse create(@NotNull @Valid CommandeRequest request) {
        Long cooperativeAutorisee = access.requireCooperative(request.cooperativeId());
        Cooperative cooperative = cooperatives.findById(cooperativeAutorisee).orElseThrow(() -> ApiException.notFound("Cooperative"));
        Adresse origine = adresses.findById(request.adresseOrigineId()).orElseThrow(() -> ApiException.notFound("Adresse origine"));
        Adresse destination = adresses.findById(request.adresseDestinationId()).orElseThrow(() -> ApiException.notFound("Adresse destination"));
        BigDecimal poids = request.colis().stream().map(ColisRequest::poids).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal volume = request.colis().stream().map(ColisRequest::volume).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (poids.compareTo(MAX_TOTAL)>0 || volume.compareTo(MAX_TOTAL)>0)
            throw ApiException.badRequest("Totaux superieurs a la capacite numerique du schema");
        Commande value = new Commande();
        value.setCooperative(cooperative); value.setAdresseOrigine(origine); value.setAdresseDestination(destination);
        value.setReference(references.commande()); value.setStatut(CommandeStatut.EN_ATTENTE.name());
        value.setPoidsTotal(poids); value.setVolumeTotal(volume); value.setLivraisonSouhaitee(request.livraisonSouhaitee());
        commandes.saveAndFlush(value);
        List<Colis> parcels = request.colis().stream().map(item -> mapper.colis(item, value, references.colis())).toList();
        colis.saveAllAndFlush(parcels);
        outbox.created(value.getId(),cooperativeAutorisee,poids,volume);
        return mapper.detail(value, parcels);
    }
    public PageResponse<CommandeSummary> list(Long cooperativeId, CommandeStatut statut, Pageable pageable) {
        cooperativeId = access.requireCooperative(cooperativeId);
        requireCooperative(cooperativeId);
        return PageResponse.from((statut==null ? commandes.findByCooperative_Id(cooperativeId, pageable)
                : commandes.findByCooperative_IdAndStatut(cooperativeId, statut.name(), pageable)).map(mapper::summary));
    }
    public CommandeResponse get(Long id, Long cooperativeId) {
        cooperativeId = access.requireCooperative(cooperativeId);
        Commande value = detail(id, cooperativeId);
        return mapper.detail(value, colis.findByCommande_IdAndCommande_Cooperative_IdOrderByIdAsc(id, cooperativeId));
    }
    @Transactional
    public CommandeSummary changeStatus(Long id, Long cooperativeId, @NotNull @Valid StatutRequest request) {
        cooperativeId = access.requireCooperative(cooperativeId);
        // Serializes transitions without changing V1 or adding a version column.
        Commande value = commandes.findForStatusUpdate(id, cooperativeId).orElseThrow(() -> ApiException.notFound("Commande"));
        statuses.verify(value.getStatut(), request.statut());
        value.setStatut(request.statut().name());
        return mapper.summary(commandes.saveAndFlush(value));
    }
    public SimulationCommandeResponse simulation(Long id, Long cooperativeId) {
        cooperativeId = access.requireCooperative(cooperativeId);
        Commande value = detail(id, cooperativeId);
        Adresse from=value.getAdresseOrigine(), to=value.getAdresseDestination();
        if (from.getLatitude()==null || from.getLongitude()==null || to.getLatitude()==null || to.getLongitude()==null)
            throw ApiException.conflict("Coordonnees des deux adresses requises pour la simulation");
        return new SimulationCommandeResponse(value.getId(), value.getCooperative().getId(), value.getPoidsTotal(),
                value.getVolumeTotal(), from.getLatitude(), from.getLongitude(), to.getLatitude(), to.getLongitude());
    }
    private Commande detail(Long id, Long cooperativeId) {
        return commandes.findDetailedByIdAndCooperative_Id(id, cooperativeId).orElseThrow(() -> ApiException.notFound("Commande"));
    }
    private void requireCooperative(Long id) {
        if (!cooperatives.existsById(id)) throw ApiException.notFound("Cooperative");
    }
}
