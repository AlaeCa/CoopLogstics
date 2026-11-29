package com.cooplogistc.controller;

import com.cooplogistc.dto.MaintenanceRequestDTO;
import com.cooplogistc.dto.MaintenanceResponseDTO;
import com.cooplogistc.enums.MaintenanceStatut;
import com.cooplogistc.enums.MaintenanceType;
import com.cooplogistc.service.MaintenanceService;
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
@RequestMapping("/api/maintenances")
@RequiredArgsConstructor
public class MaintenanceController {

    private final MaintenanceService maintenanceService;

    @PostMapping
    public ResponseEntity<MaintenanceResponseDTO> createMaintenance(
            @Valid @RequestBody MaintenanceRequestDTO requestDTO) {
        MaintenanceResponseDTO created = maintenanceService.createMaintenance(requestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MaintenanceResponseDTO> getMaintenanceById(@PathVariable Long id) {
        return ResponseEntity.ok(maintenanceService.getMaintenanceById(id));
    }

    @GetMapping
    public ResponseEntity<Page<MaintenanceResponseDTO>> getAllMaintenances(
            @RequestParam(required = false) MaintenanceStatut statut,
            @RequestParam(required = false) MaintenanceType type,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(maintenanceService.getAllMaintenances(statut, type, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MaintenanceResponseDTO> updateMaintenance(
            @PathVariable Long id,
            @Valid @RequestBody MaintenanceRequestDTO requestDTO) {
        return ResponseEntity.ok(maintenanceService.updateMaintenance(id, requestDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMaintenance(@PathVariable Long id) {
        maintenanceService.deleteMaintenance(id);
        return ResponseEntity.noContent().build();
    }
}
