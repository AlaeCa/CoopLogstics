package com.cooplogistc.service;

import com.cooplogistc.dto.MaintenanceRequestDTO;
import com.cooplogistc.dto.MaintenanceResponseDTO;
import com.cooplogistc.entity.Maintenance;
import com.cooplogistc.entity.Vehicule;
import com.cooplogistc.enums.MaintenanceStatut;
import com.cooplogistc.enums.MaintenanceType;
import com.cooplogistc.enums.VehiculeStatut;
import com.cooplogistc.exception.BusinessValidationException;
import com.cooplogistc.exception.ResourceNotFoundException;
import com.cooplogistc.mapper.MaintenanceMapper;
import com.cooplogistc.repository.MaintenanceRepository;
import com.cooplogistc.repository.VehiculeRepository;
import com.cooplogistc.service.impl.MaintenanceServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    @Mock
    private MaintenanceRepository maintenanceRepository;

    @Mock
    private VehiculeRepository vehiculeRepository;

    @Mock
    private MaintenanceMapper maintenanceMapper;

    @InjectMocks
    private MaintenanceServiceImpl maintenanceService;

    private Vehicule vehicule;
    private Maintenance maintenance;
    private MaintenanceRequestDTO requestDTO;
    private MaintenanceResponseDTO responseDTO;

    @BeforeEach
    void setUp() {
        vehicule = Vehicule.builder()
                .id(1L)
                .immatriculation("12345-A-1")
                .statut(VehiculeStatut.DISPONIBLE)
                .build();

        LocalDateTime now = LocalDateTime.now();
        maintenance = Maintenance.builder()
                .id(10L)
                .vehicule(vehicule)
                .type(MaintenanceType.VIDANGE)
                .dateDebut(now)
                .dateFin(now.plusDays(1))
                .statut(MaintenanceStatut.EN_COURS)
                .build();

        requestDTO = MaintenanceRequestDTO.builder()
                .vehiculeId(1L)
                .type(MaintenanceType.VIDANGE)
                .dateDebut(now)
                .dateFin(now.plusDays(1))
                .statut(MaintenanceStatut.EN_COURS)
                .build();

        responseDTO = MaintenanceResponseDTO.builder()
                .id(10L)
                .vehiculeId(1L)
                .vehiculeImmatriculation("12345-A-1")
                .type(MaintenanceType.VIDANGE)
                .dateDebut(now)
                .dateFin(now.plusDays(1))
                .statut(MaintenanceStatut.EN_COURS)
                .build();
    }

    @Test
    @DisplayName("Devrait créer une maintenance et basculer le véhicule en EN_MAINTENANCE si EN_COURS")
    void shouldCreateMaintenanceAndSetVehiculeStatus() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.of(vehicule));
        when(maintenanceMapper.toEntity(requestDTO, vehicule)).thenReturn(maintenance);
        when(maintenanceRepository.save(maintenance)).thenReturn(maintenance);
        when(maintenanceMapper.toDTO(maintenance)).thenReturn(responseDTO);

        MaintenanceResponseDTO result = maintenanceService.createMaintenance(requestDTO);

        assertThat(result).isNotNull();
        assertThat(vehicule.getStatut()).isEqualTo(VehiculeStatut.EN_MAINTENANCE);
        verify(vehiculeRepository).save(vehicule);
        verify(maintenanceRepository).save(maintenance);
    }

    @Test
    @DisplayName("Devrait rejeter une maintenance avec dateFin antérieure à dateDebut")
    void shouldThrowExceptionWhenDateFinBeforeDateDebut() {
        requestDTO.setDateDebut(LocalDateTime.now().plusDays(2));
        requestDTO.setDateFin(LocalDateTime.now().plusDays(1));

        assertThatThrownBy(() -> maintenanceService.createMaintenance(requestDTO))
                .isInstanceOf(BusinessValidationException.class)
                .hasMessageContaining("antérieure");

        verify(maintenanceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Devrait lancer une exception si le véhicule n'existe pas")
    void shouldThrowExceptionWhenVehiculeNotFound() {
        when(vehiculeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> maintenanceService.createMaintenance(requestDTO))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Devrait supprimer une maintenance existante")
    void shouldDeleteMaintenanceSuccessfully() {
        when(maintenanceRepository.findById(10L)).thenReturn(Optional.of(maintenance));

        maintenanceService.deleteMaintenance(10L);

        verify(maintenanceRepository).delete(maintenance);
    }
}
