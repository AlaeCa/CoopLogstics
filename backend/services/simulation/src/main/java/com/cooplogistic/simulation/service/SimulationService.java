package com.cooplogistic.simulation.service;

import com.cooplogistic.simulation.client.dto.TourneeSummaryDTO;
import com.cooplogistic.simulation.dto.ConvertSimulationTourneeRequestDTO;
import com.cooplogistic.simulation.dto.SimulationDetailResponseDTO;
import com.cooplogistic.simulation.dto.SimulationRequestDTO;
import com.cooplogistic.simulation.dto.SimulationResponseDTO;
import com.cooplogistic.simulation.enums.StatutSimulation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface SimulationService {

    SimulationDetailResponseDTO createAndRunSimulation(SimulationRequestDTO requestDTO);

    SimulationResponseDTO simulateExistingTournee(Long tourneeId);

    SimulationDetailResponseDTO getSimulationById(Long id);

    Page<SimulationResponseDTO> getAllSimulations(StatutSimulation statut, Pageable pageable);

    List<SimulationResponseDTO> getSimulationsByTourneeId(Long tourneeId);

    TourneeSummaryDTO convertToTournee(Long id, ConvertSimulationTourneeRequestDTO requestDTO);

    SimulationResponseDTO archiveSimulation(Long id);

    void deleteSimulation(Long id);
}
