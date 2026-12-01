package com.cooplogistic.costallocation.controller;

import com.cooplogistic.costallocation.dto.CalculRepartitionRequestDTO;
import com.cooplogistic.costallocation.dto.RepartitionCoutResponseDTO;
import com.cooplogistic.costallocation.dto.RepartitionPersonnaliseeRequestDTO;
import com.cooplogistic.costallocation.dto.TourneeRepartitionSummaryDTO;
import com.cooplogistic.costallocation.enums.MethodeRepartition;
import com.cooplogistic.costallocation.service.RepartitionCoutService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/repartitions-cout")
@RequiredArgsConstructor
public class RepartitionCoutController {

    private final RepartitionCoutService repartitionCoutService;

    @PostMapping("/tournee/{tourneeId}/calculer")
    public ResponseEntity<TourneeRepartitionSummaryDTO> calculerRepartition(
            @PathVariable Long tourneeId,
            @Valid @RequestBody CalculRepartitionRequestDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(repartitionCoutService.calculerRepartition(tourneeId, requestDTO));
    }

    @PostMapping("/tournee/{tourneeId}/personnalisee")
    public ResponseEntity<TourneeRepartitionSummaryDTO> definirRepartitionPersonnalisee(
            @PathVariable Long tourneeId,
            @Valid @RequestBody RepartitionPersonnaliseeRequestDTO requestDTO) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(repartitionCoutService.definirRepartitionPersonnalisee(tourneeId, requestDTO));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RepartitionCoutResponseDTO> getRepartitionById(@PathVariable Long id) {
        return ResponseEntity.ok(repartitionCoutService.getRepartitionById(id));
    }

    @GetMapping("/tournee/{tourneeId}")
    public ResponseEntity<TourneeRepartitionSummaryDTO> getRepartitionsByTourneeId(@PathVariable Long tourneeId) {
        return ResponseEntity.ok(repartitionCoutService.getRepartitionsByTourneeId(tourneeId));
    }

    @GetMapping("/cooperative/{cooperativeId}")
    public ResponseEntity<Page<RepartitionCoutResponseDTO>> getRepartitionsByCooperative(
            @PathVariable Long cooperativeId,
            @RequestParam(required = false) MethodeRepartition methode,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(repartitionCoutService.getRepartitionsByCooperative(cooperativeId, methode, pageable));
    }

    @GetMapping
    public ResponseEntity<Page<RepartitionCoutResponseDTO>> getAllRepartitions(
            @RequestParam(required = false) MethodeRepartition methode,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(repartitionCoutService.getAllRepartitions(methode, pageable));
    }

    @DeleteMapping("/tournee/{tourneeId}")
    public ResponseEntity<Void> deleteRepartitionsByTourneeId(@PathVariable Long tourneeId) {
        repartitionCoutService.deleteRepartitionsByTourneeId(tourneeId);
        return ResponseEntity.noContent().build();
    }
}
