package com.cooplogistc.controller;

import com.cooplogistc.dto.*;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.enums.VehiculeType;
import com.cooplogistc.service.AffectationVehiculeService;
import com.cooplogistc.service.MaintenanceService;
import com.cooplogistc.service.VehiculeService;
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
@RequestMapping("/api/vehicules")
@RequiredArgsConstructor
public class VehiculeController {

    private final VehiculeService vehiculeService;
    private final MaintenanceService maintenanceService;
    private final AffectationVehiculeService affectationVehiculeService;

    @PostMapping
    public ResponseEntity<VehiculeResponseDTO> createVehicule(@Valid @RequestBody VehiculeRequestDTO requestDTO) {
        VehiculeResponseDTO created = vehiculeService.createVehicule(requestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<VehiculeResponseDTO> getVehiculeById(@PathVariable Long id) {
        return ResponseEntity.ok(vehiculeService.getVehiculeById(id));
    }

    @GetMapping("/immatriculation/{immatriculation}")
    public ResponseEntity<VehiculeResponseDTO> getVehiculeByImmatriculation(@PathVariable String immatriculation) {
        return ResponseEntity.ok(vehiculeService.getVehiculeByImmatriculation(immatriculation));
    }

    @GetMapping
    public ResponseEntity<Page<VehiculeResponseDTO>> getAllVehicules(
            @RequestParam(required = false) VehiculeStatut statut,
            @RequestParam(required = false) VehiculeType type,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(vehiculeService.getAllVehicules(statut, type, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<VehiculeResponseDTO> updateVehicule(
            @PathVariable Long id,
            @Valid @RequestBody VehiculeRequestDTO requestDTO) {
        return ResponseEntity.ok(vehiculeService.updateVehicule(id, requestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteVehicule(@PathVariable Long id) {
        vehiculeService.deleteVehicule(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/maintenances")
    public ResponseEntity<Page<MaintenanceResponseDTO>> getMaintenancesByVehiculeId(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(maintenanceService.getMaintenancesByVehiculeId(id, pageable));
    }

    @GetMapping("/{id}/affectations")
    public ResponseEntity<Page<AffectationVehiculeResponseDTO>> getAffectationsByVehiculeId(
            @PathVariable Long id,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(affectationVehiculeService.getAffectationsByVehiculeId(id, pageable));
    }
}
