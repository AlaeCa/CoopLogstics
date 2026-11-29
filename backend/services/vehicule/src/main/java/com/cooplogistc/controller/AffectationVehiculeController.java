package com.cooplogistc.controller;

import com.cooplogistc.dto.AffectationVehiculeRequestDTO;
import com.cooplogistc.dto.AffectationVehiculeResponseDTO;
import com.cooplogistc.enums.AffectationStatut;
import com.cooplogistc.service.AffectationVehiculeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/affectations")
@RequiredArgsConstructor
public class AffectationVehiculeController {

    private final AffectationVehiculeService affectationVehiculeService;

    @PostMapping
    public ResponseEntity<AffectationVehiculeResponseDTO> createAffectation(
            @Valid @RequestBody AffectationVehiculeRequestDTO requestDTO) {
        AffectationVehiculeResponseDTO created = affectationVehiculeService.createAffectation(requestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AffectationVehiculeResponseDTO> getAffectationById(@PathVariable Long id) {
        return ResponseEntity.ok(affectationVehiculeService.getAffectationById(id));
    }

    @GetMapping
    public ResponseEntity<Page<AffectationVehiculeResponseDTO>> getAllAffectations(
            @RequestParam(required = false) AffectationStatut statut,
            @RequestParam(required = false) Long chauffeurId,
            @PageableDefault(size = 20) Pageable pageable) {
        if (chauffeurId != null) {
            return ResponseEntity.ok(affectationVehiculeService.getAffectationsByChauffeurId(chauffeurId, pageable));
        }
        return ResponseEntity.ok(affectationVehiculeService.getAllAffectations(statut, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AffectationVehiculeResponseDTO> updateAffectation(
            @PathVariable Long id,
            @Valid @RequestBody AffectationVehiculeRequestDTO requestDTO) {
        return ResponseEntity.ok(affectationVehiculeService.updateAffectation(id, requestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAffectation(@PathVariable Long id) {
        affectationVehiculeService.deleteAffectation(id);
        return ResponseEntity.noContent().build();
    }
}
