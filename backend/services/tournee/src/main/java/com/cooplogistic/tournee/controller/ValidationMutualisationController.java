package com.cooplogistic.tournee.controller;

import com.cooplogistic.tournee.dto.ValidationDecisionDTO;
import com.cooplogistic.tournee.dto.ValidationMutualisationResponseDTO;
import com.cooplogistic.tournee.enums.StatutValidation;
import com.cooplogistic.tournee.service.ValidationMutualisationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/validations-mutualisation")
@RequiredArgsConstructor
public class ValidationMutualisationController {

    private final ValidationMutualisationService validationMutualisationService;

    @GetMapping("/tournee/{tourneeId}")
    public ResponseEntity<List<ValidationMutualisationResponseDTO>> getValidationsByTourneeId(
            @PathVariable Long tourneeId) {
        return ResponseEntity.ok(validationMutualisationService.getValidationsByTourneeId(tourneeId));
    }

    @GetMapping("/cooperative/{cooperativeId}")
    public ResponseEntity<Page<ValidationMutualisationResponseDTO>> getValidationsByCooperative(
            @PathVariable Long cooperativeId,
            @RequestParam(required = false) StatutValidation statut,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(validationMutualisationService.getValidationsByCooperative(cooperativeId, statut, pageable));
    }

    @PatchMapping("/{id}/decider")
    public ResponseEntity<ValidationMutualisationResponseDTO> deciderValidation(
            @PathVariable Long id,
            @Valid @RequestBody ValidationDecisionDTO dto) {
        return ResponseEntity.ok(validationMutualisationService.deciderValidation(id, dto));
    }
}
