package com.cooplogistic.tournee.controller;

import com.cooplogistic.tournee.dto.*;
import com.cooplogistic.tournee.enums.StatutTournee;
import com.cooplogistic.tournee.service.TourneeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/tournees")
@RequiredArgsConstructor
public class TourneeController {

    private final TourneeService tourneeService;

    @PostMapping
    public ResponseEntity<TourneeResponseDTO> createTournee(@Valid @RequestBody TourneeRequestDTO dto) {
        TourneeResponseDTO created = tourneeService.createTournee(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TourneeDetailResponseDTO> getTourneeById(@PathVariable Long id) {
        return ResponseEntity.ok(tourneeService.getTourneeById(id));
    }

    @GetMapping
    public ResponseEntity<Page<TourneeResponseDTO>> getAllTournees(
            @RequestParam(required = false) StatutTournee statut,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(tourneeService.getAllTournees(statut, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TourneeResponseDTO> updateTournee(
            @PathVariable Long id,
            @Valid @RequestBody TourneeRequestDTO dto) {
        return ResponseEntity.ok(tourneeService.updateTournee(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTournee(@PathVariable Long id) {
        tourneeService.deleteTournee(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/statut")
    public ResponseEntity<TourneeResponseDTO> changeStatut(
            @PathVariable Long id,
            @RequestParam StatutTournee statut) {
        return ResponseEntity.ok(tourneeService.changeStatut(id, statut));
    }

    @PostMapping("/{id}/arrets")
    public ResponseEntity<ArretResponseDTO> addArret(
            @PathVariable Long id,
            @Valid @RequestBody ArretRequestDTO dto) {
        ArretResponseDTO created = tourneeService.addArret(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}/arrets/{arretId}")
    public ResponseEntity<Void> deleteArret(
            @PathVariable Long id,
            @PathVariable Long arretId) {
        tourneeService.deleteArret(id, arretId);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/arrets/{arretId}/passage")
    public ResponseEntity<ArretResponseDTO> recordArretPassage(
            @PathVariable Long id,
            @PathVariable Long arretId,
            @Valid @RequestBody ArretPassageDTO dto) {
        return ResponseEntity.ok(tourneeService.recordArretPassage(id, arretId, dto));
    }

    @PostMapping("/{id}/commandes")
    public ResponseEntity<TourneeCommandeResponseDTO> addCommande(
            @PathVariable Long id,
            @Valid @RequestBody TourneeCommandeRequestDTO dto) {
        TourneeCommandeResponseDTO created = tourneeService.addCommande(id, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{id}/commandes/{commandeId}")
    public ResponseEntity<Void> removeCommande(
            @PathVariable Long id,
            @PathVariable Long commandeId) {
        tourneeService.removeCommande(id, commandeId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/validations/soumettre")
    public ResponseEntity<List<ValidationMutualisationResponseDTO>> soumettreAValidation(
            @PathVariable Long id) {
        return ResponseEntity.ok(tourneeService.soumettreAValidation(id));
    }
}
