package com.cooplogistic.simulation.service.impl;

import com.cooplogistic.simulation.client.TourneeClient;
import com.cooplogistic.simulation.client.VehiculeClient;
import com.cooplogistic.simulation.client.dto.*;
import com.cooplogistic.simulation.config.SimulationProperties;
import com.cooplogistic.simulation.dto.*;
import com.cooplogistic.simulation.entity.Simulation;
import com.cooplogistic.simulation.entity.SimulationCommande;
import com.cooplogistic.simulation.enums.StatutSimulation;
import com.cooplogistic.simulation.exception.BusinessValidationException;
import com.cooplogistic.simulation.exception.ResourceConflictException;
import com.cooplogistic.simulation.exception.ResourceNotFoundException;
import com.cooplogistic.simulation.mapper.SimulationMapper;
import com.cooplogistic.simulation.repository.SimulationRepository;
import com.cooplogistic.simulation.service.SimulationCalculator;
import com.cooplogistic.simulation.service.SimulationCalculator.OrderedStop;
import com.cooplogistic.simulation.service.SimulationCalculator.SimulationCalculationResult;
import com.cooplogistic.simulation.service.SimulationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SimulationServiceImpl implements SimulationService {

    private final SimulationRepository simulationRepository;
    private final SimulationMapper simulationMapper;
    private final SimulationCalculator simulationCalculator;
    private final SimulationProperties simulationProperties;
    private final VehiculeClient vehiculeClient;
    private final TourneeClient tourneeClient;

    @Override
    public SimulationDetailResponseDTO createAndRunSimulation(SimulationRequestDTO requestDTO) {
        String reference = resolveReference(requestDTO.getReference());
        if (simulationRepository.existsByReference(reference)) {
            throw new ResourceConflictException("Une simulation avec la référence '" + reference + "' existe déjà");
        }

        VehiculeDTO vehicule = fetchVehiculeIfPresent(requestDTO.getVehiculeId());

        SimulationCalculationResult calc = simulationCalculator.calculate(
                requestDTO.getCommandes(),
                vehicule,
                requestDTO.getPrixCarburantParLitre(),
                requestDTO.getCoutFixeParTrajet()
        );

        Simulation simulation = Simulation.builder()
                .reference(reference)
                .tourneeId(requestDTO.getTourneeId())
                .vehiculeId(requestDTO.getVehiculeId())
                .dateSimulation(LocalDateTime.now())
                .statut(StatutSimulation.SIMULEE)
                .coutIsole(calc.getCoutIsole())
                .coutMutualise(calc.getCoutMutualise())
                .economieEstimee(calc.getEconomieEstimee())
                .distanceIsoleeTotale(calc.getDistanceIsoleeTotale())
                .distanceMutualisee(calc.getDistanceMutualisee())
                .poidsTotal(calc.getPoidsTotal())
                .volumeTotal(calc.getVolumeTotal())
                .nombreCooperatives(calc.getNombreCooperatives())
                .build();

        List<SimulationCommandeRequestDTO> items = requestDTO.getCommandes();
        List<BigDecimal> isolatedCosts = calc.getIsolatedCostsPerCommande();
        for (int i = 0; i < items.size(); i++) {
            SimulationCommandeRequestDTO item = items.get(i);
            SimulationCommande cmdEntity = SimulationCommande.builder()
                    .commandeId(item.getCommandeId())
                    .cooperativeId(item.getCooperativeId())
                    .poidsCharge(item.getPoidsCharge())
                    .volumeCharge(item.getVolumeCharge())
                    .origineLatitude(item.getOrigineLatitude())
                    .origineLongitude(item.getOrigineLongitude())
                    .destinationLatitude(item.getDestinationLatitude())
                    .destinationLongitude(item.getDestinationLongitude())
                    .coutIsoleEstime(isolatedCosts.get(i))
                    .build();
            simulation.addCommande(cmdEntity);
        }

        Simulation saved = simulationRepository.save(simulation);
        return simulationMapper.toDetailDTO(saved, vehicule);
    }

    @Override
    public SimulationResponseDTO simulateExistingTournee(Long tourneeId) {
        TourneeDetailDTO tournee = tourneeClient.getTourneeById(tourneeId);
        if (tournee == null) {
            throw new ResourceNotFoundException("Tournée introuvable avec l'ID : " + tourneeId);
        }
        if (tournee.getCommandes() == null || tournee.getCommandes().isEmpty()) {
            throw new BusinessValidationException("La tournée doit contenir au moins une commande pour être simulée");
        }

        VehiculeDTO vehicule = tournee.getVehicule();
        if (vehicule == null && tournee.getVehiculeId() != null) {
            vehicule = fetchVehiculeIfPresent(tournee.getVehiculeId());
        }

        BigDecimal distanceMutualisee = resolveTourneeDistance(tournee);
        BigDecimal fixedCost = simulationProperties.getDefaultFixedCostPerTrip();
        BigDecimal costPerKm = simulationCalculator.resolveCostPerKm(vehicule, null);

        BigDecimal coutMutualise = (tournee.getCoutTotal() != null && tournee.getCoutTotal().compareTo(BigDecimal.ZERO) > 0)
                ? tournee.getCoutTotal().setScale(2, RoundingMode.HALF_UP)
                : fixedCost.add(distanceMutualisee.multiply(costPerKm)).setScale(2, RoundingMode.HALF_UP);

        int nbCommandes = tournee.getCommandes().size();
        BigDecimal distanceIsoleeTotale = distanceMutualisee.multiply(BigDecimal.valueOf(nbCommandes)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal coutIsole = fixedCost.multiply(BigDecimal.valueOf(nbCommandes))
                .add(distanceIsoleeTotale.multiply(simulationProperties.getDefaultCostPerKm()))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal economieEstimee = coutIsole.subtract(coutMutualise).setScale(2, RoundingMode.HALF_UP);

        Set<Long> coops = tournee.getCommandes().stream()
                .map(TourneeCommandeDTO::getCooperativeId)
                .collect(Collectors.toSet());

        Simulation simulation = Simulation.builder()
                .reference(resolveReference(null))
                .tourneeId(tourneeId)
                .vehiculeId(tournee.getVehiculeId())
                .dateSimulation(LocalDateTime.now())
                .statut(StatutSimulation.SIMULEE)
                .coutIsole(coutIsole)
                .coutMutualise(coutMutualise)
                .economieEstimee(economieEstimee)
                .distanceIsoleeTotale(distanceIsoleeTotale)
                .distanceMutualisee(distanceMutualisee)
                .poidsTotal(tournee.getPoidsTotalCharge() != null ? tournee.getPoidsTotalCharge() : BigDecimal.ZERO)
                .volumeTotal(tournee.getVolumeTotalCharge() != null ? tournee.getVolumeTotalCharge() : BigDecimal.ZERO)
                .nombreCooperatives(coops.size())
                .build();

        Simulation saved = simulationRepository.save(simulation);
        return simulationMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public SimulationDetailResponseDTO getSimulationById(Long id) {
        Simulation simulation = findSimulationOrThrow(id);
        VehiculeDTO vehicule = fetchVehiculeIfPresent(simulation.getVehiculeId());
        return simulationMapper.toDetailDTO(simulation, vehicule);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SimulationResponseDTO> getAllSimulations(StatutSimulation statut, Pageable pageable) {
        Page<Simulation> page = (statut != null)
                ? simulationRepository.findByStatut(statut, pageable)
                : simulationRepository.findAll(pageable);
        return page.map(simulationMapper::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SimulationResponseDTO> getSimulationsByTourneeId(Long tourneeId) {
        return simulationRepository.findByTourneeIdOrderByDateSimulationDesc(tourneeId).stream()
                .map(simulationMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    public TourneeSummaryDTO convertToTournee(Long id, ConvertSimulationTourneeRequestDTO requestDTO) {
        Simulation simulation = findSimulationOrThrow(id);

        if (simulation.getStatut() == StatutSimulation.CONVERTIE) {
            throw new ResourceConflictException("Cette simulation a déjà été convertie en tournée (ID : " + simulation.getTourneeId() + ")");
        }
        if (simulation.getStatut() == StatutSimulation.ARCHIVEE) {
            throw new BusinessValidationException("Impossible de convertir une simulation archivée");
        }
        if (simulation.getCommandes().isEmpty()) {
            throw new BusinessValidationException("La simulation ne contient aucune commande à convertir en tournée");
        }
        if (requestDTO.getDateFin() != null && requestDTO.getDateFin().isBefore(requestDTO.getDateDepart())) {
            throw new BusinessValidationException("La date de fin ne peut pas être antérieure à la date de départ");
        }

        Long targetVehiculeId = requestDTO.getVehiculeId() != null ? requestDTO.getVehiculeId() : simulation.getVehiculeId();
        String tourneeRef = (requestDTO.getReferenceTournee() != null && !requestDTO.getReferenceTournee().isBlank())
                ? requestDTO.getReferenceTournee().trim()
                : "TRN-" + simulation.getReference();

        TourneeCreateDTO createDTO = TourneeCreateDTO.builder()
                .reference(tourneeRef)
                .vehiculeId(targetVehiculeId)
                .affectationId(requestDTO.getAffectationId())
                .dateDepart(requestDTO.getDateDepart())
                .dateFin(requestDTO.getDateFin())
                .statut("BROUILLON")
                .distanceTotale(simulation.getDistanceMutualisee())
                .coutTotal(simulation.getCoutMutualise())
                .build();

        TourneeSummaryDTO createdTournee = tourneeClient.createTournee(createDTO);

        List<SimulationCommandeRequestDTO> cmdRequests = simulation.getCommandes().stream()
                .map(c -> SimulationCommandeRequestDTO.builder()
                        .commandeId(c.getCommandeId())
                        .cooperativeId(c.getCooperativeId())
                        .poidsCharge(c.getPoidsCharge())
                        .volumeCharge(c.getVolumeCharge())
                        .origineLatitude(c.getOrigineLatitude())
                        .origineLongitude(c.getOrigineLongitude())
                        .destinationLatitude(c.getDestinationLatitude())
                        .destinationLongitude(c.getDestinationLongitude())
                        .build())
                .collect(Collectors.toList());

        SimulationCalculationResult calc = simulationCalculator.calculate(cmdRequests, null, null, null);
        List<OrderedStop> orderedStops = calc.getOrderedStops();

        for (int i = 0; i < orderedStops.size(); i++) {
            OrderedStop stop = orderedStops.get(i);
            TourneeArretDTO arretDTO = TourneeArretDTO.builder()
                    .ordre(stop.getOrdre())
                    .type(stop.getType())
                    .latitude(stop.getLatitude())
                    .longitude(stop.getLongitude())
                    .heurePrevue(requestDTO.getDateDepart().plusHours(i))
                    .build();
            tourneeClient.addArret(createdTournee.getId(), arretDTO);
        }

        for (SimulationCommande cmd : simulation.getCommandes()) {
            TourneeCommandeDTO cmdDTO = TourneeCommandeDTO.builder()
                    .commandeId(cmd.getCommandeId())
                    .cooperativeId(cmd.getCooperativeId())
                    .poidsCharge(cmd.getPoidsCharge())
                    .volumeCharge(cmd.getVolumeCharge())
                    .build();
            tourneeClient.addCommande(createdTournee.getId(), cmdDTO);
        }

        simulation.setTourneeId(createdTournee.getId());
        simulation.setStatut(StatutSimulation.CONVERTIE);
        simulationRepository.save(simulation);

        return createdTournee;
    }

    @Override
    public SimulationResponseDTO archiveSimulation(Long id) {
        Simulation simulation = findSimulationOrThrow(id);
        simulation.setStatut(StatutSimulation.ARCHIVEE);
        return simulationMapper.toDTO(simulationRepository.save(simulation));
    }

    @Override
    public void deleteSimulation(Long id) {
        Simulation simulation = findSimulationOrThrow(id);
        if (simulation.getStatut() == StatutSimulation.CONVERTIE) {
            throw new BusinessValidationException("Impossible de supprimer une simulation déjà convertie en tournée");
        }
        simulationRepository.delete(simulation);
    }

    private Simulation findSimulationOrThrow(Long id) {
        return simulationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Simulation introuvable avec l'ID : " + id));
    }

    private VehiculeDTO fetchVehiculeIfPresent(Long vehiculeId) {
        if (vehiculeId == null) {
            return null;
        }
        try {
            return vehiculeClient.getVehiculeById(vehiculeId);
        } catch (ResourceNotFoundException | BusinessValidationException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Impossible de récupérer les détails du véhicule {} depuis vehicule-service: {}",
                    vehiculeId, e.getMessage());
            return null;
        }
    }

    private BigDecimal resolveTourneeDistance(TourneeDetailDTO tournee) {
        if (tournee.getDistanceTotale() != null && tournee.getDistanceTotale().compareTo(BigDecimal.ZERO) > 0) {
            return tournee.getDistanceTotale().setScale(2, RoundingMode.HALF_UP);
        }
        if (tournee.getArrets() == null || tournee.getArrets().size() < 2) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        List<TourneeArretDTO> sorted = tournee.getArrets().stream()
                .sorted(Comparator.comparing(TourneeArretDTO::getOrdre))
                .collect(Collectors.toList());

        BigDecimal total = BigDecimal.ZERO;
        for (int i = 1; i < sorted.size(); i++) {
            TourneeArretDTO prev = sorted.get(i - 1);
            TourneeArretDTO curr = sorted.get(i);
            total = total.add(simulationCalculator.calculateSegmentDistanceKm(
                    prev.getLatitude(), prev.getLongitude(),
                    curr.getLatitude(), curr.getLongitude()
            ));
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private String resolveReference(String providedReference) {
        if (providedReference != null && !providedReference.isBlank()) {
            return providedReference.trim();
        }
        return "SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
