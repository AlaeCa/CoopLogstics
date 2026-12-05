package com.cooplogistics.ordercoop.controller;
import com.cooplogistics.ordercoop.dto.*;
import com.cooplogistics.ordercoop.service.*;
import com.cooplogistics.ordercoop.security.CooperativeAuthorizationService;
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
@RestController @RequestMapping("/api/cooperatives")
public class CooperativeController {
    private final CooperativeService service;
    private final CooperativeAuthorizationService authorization;
    public CooperativeController(CooperativeService service, CooperativeAuthorizationService authorization) { this.service=service; this.authorization=authorization; }
    @PostMapping @Operation(summary="Creer une cooperative") @ApiResponse(responseCode="201", description="Cooperative creee")
    public ResponseEntity<CooperativeResponse> create(@Valid @RequestBody CooperativeRequest request) {
        var result=service.create(request);
        return ResponseEntity.created(URI.create("/api/cooperatives/"+result.id())).body(result);
    }
    @GetMapping @Operation(summary="Lister les cooperatives, tri stable par identifiant")
    public PageResponse<CooperativeResponse> list(@RequestParam(defaultValue="0") @Min(0) int page,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        authorization.requireRole("PLATEFORME_ADMIN", "SERVICE_TECHNIQUE");
        return service.list(PageRequest.of(page,size,Sort.by("id")));
    }
    @GetMapping("/{id}") @Operation(summary="Consulter une cooperative")
    public CooperativeResponse get(@PathVariable @Positive Long id) { return service.get(id); }
    @PutMapping("/{id}") @Operation(summary="Remplacer les informations d'une cooperative")
    public CooperativeResponse update(@PathVariable @Positive Long id, @Valid @RequestBody CooperativeRequest request) {
        authorization.requireRole("PLATEFORME_ADMIN", "SERVICE_TECHNIQUE");
        return service.update(id,request);
    }
}
