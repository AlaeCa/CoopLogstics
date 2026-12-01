package com.cooplogistic.simulation.controller;

import com.cooplogistic.simulation.client.dto.TourneeSummaryDTO;
import com.cooplogistic.simulation.dto.ConvertSimulationTourneeRequestDTO;
import com.cooplogistic.simulation.dto.SimulationDetailResponseDTO;
import com.cooplogistic.simulation.dto.SimulationRequestDTO;
import com.cooplogistic.simulation.dto.SimulationResponseDTO;
import com.cooplogistic.simulation.enums.StatutSimulation;
import com.cooplogistic.simulation.service.SimulationService;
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
@RequestMapping("/api/simulations")
@RequiredArgsConstructor
public class SimulationController {

    private final SimulationService simulationService;

    @PostMapping
    public ResponseEntity<SimulationDetailResponseDTO> createAndRunSimulation(
            @Valid @RequestBody SimulationRequestDTO requestDTO) {
        SimulationDetailResponseDTO created = simulationService.createAndRunSimulation(requestDTO);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PostMapping("/tournee/{tourneeId}")
    public ResponseEntity<SimulationResponseDTO> simulateExistingTournee(@PathVariable Long tourneeId) {
        SimulationResponseDTO created = simulationService.simulateExistingTournee(tourneeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SimulationDetailResponseDTO> getSimulationById(@PathVariable Long id) {
        return ResponseEntity.ok(simulationService.getSimulationById(id));
    }

    @GetMapping
    public ResponseEntity<Page<SimulationResponseDTO>> getAllSimulations(
            @RequestParam(required = false) StatutSimulation statut,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(simulationService.getAllSimulations(statut, pageable));
    }

    @GetMapping("/tournee/{tourneeId}")
    public ResponseEntity<List<SimulationResponseDTO>> getSimulationsByTourneeId(@PathVariable Long tourneeId) {
        return ResponseEntity.ok(simulationService.getSimulationsByTourneeId(tourneeId));
    }

    @PostMapping("/{id}/convertir-tournee")
    public ResponseEntity<TourneeSummaryDTO> convertToTournee(
            @PathVariable Long id,
            @Valid @RequestBody ConvertSimulationTourneeRequestDTO requestDTO) {
        TourneeSummaryDTO createdTournee = simulationService.convertToTournee(id, requestDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdTournee);
    }

    @PatchMapping("/{id}/archiver")
    public ResponseEntity<SimulationResponseDTO> archiveSimulation(@PathVariable Long id) {
        return ResponseEntity.ok(simulationService.archiveSimulation(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSimulation(@PathVariable Long id) {
        simulationService.deleteSimulation(id);
        return ResponseEntity.noContent().build();
    }
}
