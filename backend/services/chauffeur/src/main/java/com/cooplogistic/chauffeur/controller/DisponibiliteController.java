package com.cooplogistic.chauffeur.controller;

import com.cooplogistic.chauffeur.dto.request.DisponibiliteRequestDTO;
import com.cooplogistic.chauffeur.dto.response.DisponibiliteResponseDTO;
import com.cooplogistic.chauffeur.service.DisponibiliteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/disponibilites")
@RequiredArgsConstructor
public class DisponibiliteController {

    private final DisponibiliteService disponibiliteService;

    @PostMapping
    public ResponseEntity<DisponibiliteResponseDTO> createDisponibilite(@Valid @RequestBody DisponibiliteRequestDTO dto) {
        DisponibiliteResponseDTO created = disponibiliteService.createDisponibilite(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<DisponibiliteResponseDTO>> getAllDisponibilites(
            @PageableDefault(size = 20, sort = "dateDebut") Pageable pageable) {
        Page<DisponibiliteResponseDTO> disponibilites = disponibiliteService.getAllDisponibilites(pageable);
        return ResponseEntity.ok(disponibilites);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DisponibiliteResponseDTO> getDisponibiliteById(@PathVariable Long id) {
        DisponibiliteResponseDTO disponibilite = disponibiliteService.getDisponibiliteById(id);
        return ResponseEntity.ok(disponibilite);
    }

    @GetMapping("/chauffeur/{chauffeurId}")
    public ResponseEntity<List<DisponibiliteResponseDTO>> getDisponibilitesByChauffeurId(@PathVariable Long chauffeurId) {
        List<DisponibiliteResponseDTO> disponibilites = disponibiliteService.getDisponibilitesByChauffeurId(chauffeurId);
        return ResponseEntity.ok(disponibilites);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DisponibiliteResponseDTO> updateDisponibilite(
            @PathVariable Long id,
            @Valid @RequestBody DisponibiliteRequestDTO dto) {
        DisponibiliteResponseDTO updated = disponibiliteService.updateDisponibilite(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDisponibilite(@PathVariable Long id) {
        disponibiliteService.deleteDisponibilite(id);
        return ResponseEntity.noContent().build();
    }
}
