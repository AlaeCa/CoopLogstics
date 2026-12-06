package com.cooplogistics.ordercoop.controller;
import com.cooplogistics.ordercoop.dto.PageResponse;
import com.cooplogistics.ordercoop.service.CooperativeDossier;
import com.cooplogistics.ordercoop.service.CooperativeDossier.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api")
public class DossierController {
    private final CooperativeDossier service;
    public DossierController(CooperativeDossier service){this.service=service;}
    private Pageable page(int page,int size){return PageRequest.of(page,size,Sort.by("id").descending());}
    @PostMapping("/reclamations") @ResponseStatus(HttpStatus.CREATED)
    public Claim open(@RequestParam(required=false) Long cooperativeId,@Valid @RequestBody ClaimInput input){return service.open(cooperativeId,input);}
    @GetMapping("/reclamations/{id}")
    public Claim claim(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){return service.claim(cooperativeId,id);}
    @GetMapping("/reclamations")
    public PageResponse<Claim> claims(@RequestParam(required=false) Long cooperativeId,@RequestParam(required=false) String statut,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="20") @Min(1) @Max(100) int size){return service.claims(cooperativeId,statut,page(page,size));}
    public record Treatment(@NotNull Decision statut,@Size(max=1000) String motif){}
    @PatchMapping("/reclamations/{id}/statut")
    public Claim decide(@RequestParam(required=false) Long cooperativeId,@PathVariable long id,@Valid @RequestBody Treatment input){return service.decide(cooperativeId,id,input.statut(),input.motif());}
    @GetMapping("/factures/{id}")
    public Bill bill(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){return service.bill(cooperativeId,id);}
    @GetMapping("/factures")
    public PageResponse<Bill> bills(@RequestParam(required=false) Long cooperativeId,@RequestParam(defaultValue="0") @Min(0) int page,@RequestParam(defaultValue="20") @Min(1) @Max(100) int size){return service.bills(cooperativeId,page(page,size));}
    @PutMapping("/commandes/{id}/creneaux")
    public Windows windows(@RequestParam(required=false) Long cooperativeId,@PathVariable long id,@Valid @RequestBody Windows input){return service.setWindows(cooperativeId,id,input);}
    @GetMapping("/commandes/{id}/suivi")
    public Tracking tracking(@RequestParam(required=false) Long cooperativeId,@PathVariable long id){return service.tracking(cooperativeId,id);}
}
