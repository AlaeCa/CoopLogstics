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
@RestController @RequestMapping("/api/adresses")
public class AdresseController {
    private final AdresseService service;
    public AdresseController(AdresseService service) { this.service=service; }
    @PostMapping @Operation(summary="Creer une adresse", description="Adresses sans proprietaire dans V1. Administration locale uniquement.")
    @ApiResponse(responseCode="201", description="Adresse creee")
    public ResponseEntity<AdresseResponse> create(@Valid @RequestBody AdresseRequest request) {
        var result=service.create(request);
        return ResponseEntity.created(URI.create("/api/adresses/"+result.id())).body(result);
    }
    @GetMapping @Operation(summary="Lister les adresses, filtre ville optionnel")
    public PageResponse<AdresseResponse> list(@RequestParam(required=false) @Size(max=100) String ville,
            @RequestParam(defaultValue="0") @Min(0) int page,
            @RequestParam(defaultValue="20") @Min(1) @Max(100) int size) {
        return service.list(ville,PageRequest.of(page,size,Sort.by("id")));
    }
    @GetMapping("/{id}") @Operation(summary="Consulter une adresse")
    public AdresseResponse get(@PathVariable @Positive Long id) { return service.get(id); }
}
