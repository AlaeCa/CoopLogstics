package com.cooplogistic.chauffeur.controller;

import com.cooplogistic.chauffeur.dto.request.ChauffeurRequestDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurDetailResponseDTO;
import com.cooplogistic.chauffeur.dto.response.ChauffeurResponseDTO;
import com.cooplogistic.chauffeur.service.ChauffeurService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chauffeurs")
@RequiredArgsConstructor
public class ChauffeurController {

    private final ChauffeurService chauffeurService;

    @PostMapping
    public ResponseEntity<ChauffeurResponseDTO> createChauffeur(@Valid @RequestBody ChauffeurRequestDTO dto) {
        ChauffeurResponseDTO created = chauffeurService.createChauffeur(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<ChauffeurResponseDTO>> getAllChauffeurs(
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        Page<ChauffeurResponseDTO> chauffeurs = chauffeurService.getAllChauffeurs(pageable);
        return ResponseEntity.ok(chauffeurs);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ChauffeurDetailResponseDTO> getChauffeurById(@PathVariable Long id) {
        ChauffeurDetailResponseDTO chauffeur = chauffeurService.getChauffeurById(id);
        return ResponseEntity.ok(chauffeur);
    }

    @GetMapping("/keycloak/{keycloakId}")
    public ResponseEntity<ChauffeurDetailResponseDTO> getChauffeurByKeycloakId(@PathVariable String keycloakId) {
        ChauffeurDetailResponseDTO chauffeur = chauffeurService.getChauffeurByKeycloakId(keycloakId);
        return ResponseEntity.ok(chauffeur);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ChauffeurResponseDTO> updateChauffeur(
            @PathVariable Long id,
            @Valid @RequestBody ChauffeurRequestDTO dto) {
        ChauffeurResponseDTO updated = chauffeurService.updateChauffeur(id, dto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteChauffeur(@PathVariable Long id) {
        chauffeurService.deleteChauffeur(id);
        return ResponseEntity.noContent().build();
    }
}
