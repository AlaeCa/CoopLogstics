package com.cooplogistc.dto;

import com.cooplogistc.enums.MaintenanceStatut;
import com.cooplogistc.enums.MaintenanceType;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MaintenanceResponseDTO {

    private Long id;
    private Long vehiculeId;
    private String vehiculeImmatriculation;
    private MaintenanceType type;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private MaintenanceStatut statut;
}
