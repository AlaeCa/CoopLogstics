package com.cooplogistics.ordercoop.controller;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.service.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.*;
import io.swagger.v3.oas.annotations.media.*;
import java.net.URI;
@ApiResponses({
    @ApiResponse(responseCode="400", description="Donnees invalides", content=@Content(schema=@Schema(implementation=ProblemDetail.class))),
    @ApiResponse(responseCode="403", description="Rôle insuffisant, utilisateur inactif ou accès hors périmètre", content=@Content(schema=@Schema(implementation=ProblemDetail.class))),
    @ApiResponse(responseCode="404", description="Ressource absente du perimetre demande", content=@Content(schema=@Schema(implementation=ProblemDetail.class))),
    @ApiResponse(responseCode="409", description="Conflit ou transition interdite", content=@Content(schema=@Schema(implementation=ProblemDetail.class))),
    @ApiResponse(responseCode="500", description="Erreur interne sans details sensibles", content=@Content(schema=@Schema(implementation=ProblemDetail.class)))
})
@RestController @RequestMapping("/api/commandes")
public class CommandeController {
    private final CommandeService service;
    public CommandeController(CommandeService service) { this.service=service; }
    @PostMapping @Operation(summary="Creer atomiquement une commande et ses colis",
            description="1 a 100 colis. References, codes et totaux generes par le serveur. cooperativeId est un filtre metier, jamais une preuve d'autorisation.")
    @ApiResponse(responseCode="201", description="Commande et colis crees")
    public ResponseEntity<CommandeResponse> create(@Valid @RequestBody CommandeRequest request) {
        var result=service.create(request);
        return ResponseEntity.created(URI.create("/api/commandes/"+result.id()+"?cooperativeId="+result.cooperativeId())).body(result);
    }
    @GetMapping @Operation(summary="Lister les commandes d'une cooperative", description="Filtre cooperativeId obligatoire, statut optionnel. Tri dateCreation DESC, id DESC.")
    public PageResponse<CommandeSummary> list(@RequestParam @Positive Long cooperativeId,
            @RequestParam(required=false) CommandeStatut statut,
            @RequestParam(defaultValue="0") @Min(0) int page,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.list(cooperativeId,statut,PageRequest.of(page,size,Sort.by(Sort.Direction.DESC,"dateCreation","id")));
    }
    @GetMapping("/{id}") @Operation(summary="Consulter une commande avec adresses et colis")
    public CommandeResponse get(@PathVariable @Positive Long id, @RequestParam @Positive Long cooperativeId) {
        return service.get(id,cooperativeId);
    }
    @PatchMapping("/{id}/statut") @Operation(summary="Changer le statut selon la proposition MVP",
            description="EN_ATTENTE vers EN_COURS ou ANNULEE; EN_COURS vers LIVREE ou ECHEC. Meme statut idempotent. Aucun appel Delivery.")
    public CommandeSummary status(@PathVariable @Positive Long id, @RequestParam @Positive Long cooperativeId,
            @Valid @RequestBody StatutRequest request) { return service.changeStatus(id,cooperativeId,request); }
    @GetMapping("/{id}/simulation") @Operation(summary="Exporter les donnees attendues par simulation-service",
            description="Coordonnees des deux adresses obligatoires pour cet export. Aucun appel interservice automatique.")
    public SimulationCommandeResponse simulation(@PathVariable @Positive Long id, @RequestParam @Positive Long cooperativeId) {
        return service.simulation(id,cooperativeId);
    }
}
