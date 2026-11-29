package com.cooplogistic.tournee.service.impl;

import com.cooplogistic.tournee.client.VehiculeClient;
import com.cooplogistic.tournee.client.dto.VehiculeDTO;
import com.cooplogistic.tournee.dto.*;
import com.cooplogistic.tournee.entity.Arret;
import com.cooplogistic.tournee.entity.Tournee;
import com.cooplogistic.tournee.entity.TourneeCommande;
import com.cooplogistic.tournee.entity.ValidationMutualisation;
import com.cooplogistic.tournee.enums.StatutTournee;
import com.cooplogistic.tournee.enums.StatutValidation;
import com.cooplogistic.tournee.exception.BusinessValidationException;
import com.cooplogistic.tournee.exception.ResourceConflictException;
import com.cooplogistic.tournee.exception.ResourceNotFoundException;
import com.cooplogistic.tournee.mapper.ArretMapper;
import com.cooplogistic.tournee.mapper.TourneeCommandeMapper;
import com.cooplogistic.tournee.mapper.TourneeMapper;
import com.cooplogistic.tournee.mapper.ValidationMutualisationMapper;
import com.cooplogistic.tournee.repository.ArretRepository;
import com.cooplogistic.tournee.repository.TourneeCommandeRepository;
import com.cooplogistic.tournee.repository.TourneeRepository;
import com.cooplogistic.tournee.repository.ValidationMutualisationRepository;
import com.cooplogistic.tournee.service.TourneeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class TourneeServiceImpl implements TourneeService {

    private final TourneeRepository tourneeRepository;
    private final ArretRepository arretRepository;
    private final TourneeCommandeRepository tourneeCommandeRepository;
    private final ValidationMutualisationRepository validationMutualisationRepository;
    private final TourneeMapper tourneeMapper;
    private final ArretMapper arretMapper;
    private final TourneeCommandeMapper tourneeCommandeMapper;
    private final ValidationMutualisationMapper validationMutualisationMapper;
    private final VehiculeClient vehiculeClient;

    private static final List<StatutTournee> ACTIVE_STATUTS = List.of(
            StatutTournee.BROUILLON,
            StatutTournee.EN_ATTENTE_VALIDATION,
            StatutTournee.PLANIFIEE,
            StatutTournee.EN_COURS
    );

    @Override
    public TourneeResponseDTO createTournee(TourneeRequestDTO requestDTO) {
        validateDates(requestDTO.getDateDepart(), requestDTO.getDateFin());

        if (tourneeRepository.existsByReference(requestDTO.getReference())) {
            throw new ResourceConflictException("Une tournée avec la référence '" + requestDTO.getReference() + "' existe déjà");
        }

        Tournee tournee = tourneeMapper.toEntity(requestDTO);
        Tournee saved = tourneeRepository.save(tournee);
        return tourneeMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TourneeDetailResponseDTO getTourneeById(Long id) {
        Tournee tournee = findTourneeOrThrow(id);

        BigDecimal poidsTotal = tourneeCommandeRepository.sumPoidsChargeByTourneeId(id);
        BigDecimal volumeTotal = tourneeCommandeRepository.sumVolumeChargeByTourneeId(id);

        VehiculeDTO vehicule = null;
        if (tournee.getVehiculeId() != null) {
            try {
                vehicule = vehiculeClient.getVehiculeById(tournee.getVehiculeId());
            } catch (Exception e) {
                log.warn("Impossible de récupérer les détails du véhicule {} depuis vehicule-service: {}",
                        tournee.getVehiculeId(), e.getMessage());
            }
        }

        return tourneeMapper.toDetailDTO(tournee, poidsTotal, volumeTotal, vehicule);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<TourneeResponseDTO> getAllTournees(StatutTournee statut, Pageable pageable) {
        Page<Tournee> page;
        if (statut != null) {
            page = tourneeRepository.findByStatut(statut, pageable);
        } else {
            page = tourneeRepository.findAll(pageable);
        }
        return page.map(tourneeMapper::toDTO);
    }

    @Override
    public TourneeResponseDTO updateTournee(Long id, TourneeRequestDTO requestDTO) {
        validateDates(requestDTO.getDateDepart(), requestDTO.getDateFin());

        Tournee tournee = findTourneeOrThrow(id);

        if (tournee.getStatut() == StatutTournee.TERMINEE || tournee.getStatut() == StatutTournee.ANNULEE) {
            throw new BusinessValidationException("Impossible de modifier une tournée terminée ou annulée");
        }

        if (!tournee.getReference().equals(requestDTO.getReference()) &&
                tourneeRepository.existsByReference(requestDTO.getReference())) {
            throw new ResourceConflictException("Une tournée avec la référence '" + requestDTO.getReference() + "' existe déjà");
        }

        tourneeMapper.updateEntityFromDTO(requestDTO, tournee);
        Tournee updated = tourneeRepository.save(tournee);
        return tourneeMapper.toDTO(updated);
    }

    @Override
    public void deleteTournee(Long id) {
        Tournee tournee = findTourneeOrThrow(id);

        if (tournee.getStatut() == StatutTournee.EN_COURS || tournee.getStatut() == StatutTournee.TERMINEE) {
            throw new BusinessValidationException("Impossible de supprimer une tournée en cours ou terminée");
        }

        tourneeRepository.delete(tournee);
    }

    @Override
    public TourneeResponseDTO changeStatut(Long id, StatutTournee newStatut) {
        Tournee tournee = findTourneeOrThrow(id);
        StatutTournee current = tournee.getStatut();

        if (current == newStatut) {
            return tourneeMapper.toDTO(tournee);
        }

        if (current == StatutTournee.TERMINEE) {
            throw new BusinessValidationException("Une tournée terminée ne peut plus changer de statut");
        }

        if (newStatut == StatutTournee.EN_COURS) {
            if (current != StatutTournee.PLANIFIEE) {
                throw new BusinessValidationException("Seule une tournée PLANIFIEE peut passer à EN_COURS");
            }
            if (tournee.getArrets().isEmpty()) {
                throw new BusinessValidationException("La tournée doit comporter au moins un arrêt avant de démarrer");
            }
            if (tournee.getCommandes().isEmpty()) {
                throw new BusinessValidationException("La tournée doit comporter au moins une commande avant de démarrer");
            }
        }

        if (newStatut == StatutTournee.TERMINEE) {
            if (current != StatutTournee.EN_COURS) {
                throw new BusinessValidationException("Seule une tournée EN_COURS peut être marquée comme TERMINEE");
            }
            if (tournee.getDateFin() == null) {
                tournee.setDateFin(LocalDateTime.now());
            }
        }

        tournee.setStatut(newStatut);
        Tournee saved = tourneeRepository.save(tournee);
        return tourneeMapper.toDTO(saved);
    }

    @Override
    public ArretResponseDTO addArret(Long tourneeId, ArretRequestDTO arretDTO) {
        Tournee tournee = findTourneeOrThrow(tourneeId);

        if (tournee.getStatut() == StatutTournee.TERMINEE || tournee.getStatut() == StatutTournee.ANNULEE) {
            throw new BusinessValidationException("Impossible d'ajouter un arrêt à une tournée terminée ou annulée");
        }

        if (arretRepository.existsByTourneeIdAndOrdre(tourneeId, arretDTO.getOrdre())) {
            throw new ResourceConflictException("Un arrêt avec l'ordre " + arretDTO.getOrdre() + " existe déjà pour cette tournée");
        }

        Arret arret = arretMapper.toEntity(arretDTO, tournee);
        tournee.addArret(arret);
        Arret saved = arretRepository.save(arret);
        return arretMapper.toDTO(saved);
    }

    @Override
    public void deleteArret(Long tourneeId, Long arretId) {
        Tournee tournee = findTourneeOrThrow(tourneeId);

        if (tournee.getStatut() == StatutTournee.TERMINEE || tournee.getStatut() == StatutTournee.ANNULEE) {
            throw new BusinessValidationException("Impossible de supprimer un arrêt d'une tournée terminée ou annulée");
        }

        Arret arret = arretRepository.findById(arretId)
                .orElseThrow(() -> new ResourceNotFoundException("Arrêt introuvable avec l'ID : " + arretId));

        if (!arret.getTournee().getId().equals(tourneeId)) {
            throw new BusinessValidationException("L'arrêt ne fait pas partie de la tournée indiquée");
        }

        tournee.removeArret(arret);
        arretRepository.delete(arret);
    }

    @Override
    public ArretResponseDTO recordArretPassage(Long tourneeId, Long arretId, ArretPassageDTO passageDTO) {
        findTourneeOrThrow(tourneeId);

        Arret arret = arretRepository.findById(arretId)
                .orElseThrow(() -> new ResourceNotFoundException("Arrêt introuvable avec l'ID : " + arretId));

        if (!arret.getTournee().getId().equals(tourneeId)) {
            throw new BusinessValidationException("L'arrêt ne fait pas partie de la tournée indiquée");
        }

        arret.setHeureReelle(passageDTO.getHeureReelle());
        Arret updated = arretRepository.save(arret);
        return arretMapper.toDTO(updated);
    }

    @Override
    public TourneeCommandeResponseDTO addCommande(Long tourneeId, TourneeCommandeRequestDTO commandeDTO) {
        Tournee tournee = findTourneeOrThrow(tourneeId);

        if (tournee.getStatut() != StatutTournee.BROUILLON && tournee.getStatut() != StatutTournee.EN_ATTENTE_VALIDATION) {
            throw new BusinessValidationException("Les commandes ne peuvent être ajoutées que sur des tournées au statut BROUILLON ou EN_ATTENTE_VALIDATION");
        }

        if (tourneeCommandeRepository.existsByTourneeIdAndCommandeId(tourneeId, commandeDTO.getCommandeId())) {
            throw new ResourceConflictException("La commande " + commandeDTO.getCommandeId() + " est déjà présente dans cette tournée");
        }

        // Règle d'invariance MVP : Une commande ne peut être attribuée qu'à une seule tournée active à la fois
        boolean alreadyActiveElsewhere = tourneeCommandeRepository.existsActiveAssignmentForCommande(
                commandeDTO.getCommandeId(),
                ACTIVE_STATUTS,
                tourneeId
        );
        if (alreadyActiveElsewhere) {
            throw new ResourceConflictException("La commande " + commandeDTO.getCommandeId() + " est déjà affectée à une autre tournée active");
        }

        // Vérification de la capacité véhicule via OpenFeign si vehiculeId est configuré
        validateVehiculeCapacity(tournee, commandeDTO.getPoidsCharge(), commandeDTO.getVolumeCharge());

        TourneeCommande commande = tourneeCommandeMapper.toEntity(commandeDTO, tournee);
        tournee.addCommande(commande);
        TourneeCommande saved = tourneeCommandeRepository.save(commande);
        return tourneeCommandeMapper.toDTO(saved);
    }

    @Override
    public void removeCommande(Long tourneeId, Long commandeId) {
        Tournee tournee = findTourneeOrThrow(tourneeId);

        if (tournee.getStatut() != StatutTournee.BROUILLON && tournee.getStatut() != StatutTournee.EN_ATTENTE_VALIDATION) {
            throw new BusinessValidationException("Impossible de retirer une commande d'une tournée qui n'est pas en BROUILLON ou EN_ATTENTE_VALIDATION");
        }

        TourneeCommande commande = tourneeCommandeRepository.findByTourneeIdAndCommandeId(tourneeId, commandeId)
                .orElseThrow(() -> new ResourceNotFoundException("Commande introuvable dans cette tournée avec l'ID : " + commandeId));

        tournee.removeCommande(commande);
        tourneeCommandeRepository.delete(commande);
    }

    @Override
    public List<ValidationMutualisationResponseDTO> soumettreAValidation(Long tourneeId) {
        Tournee tournee = findTourneeOrThrow(tourneeId);

        if (tournee.getCommandes().isEmpty()) {
            throw new BusinessValidationException("Impossible de soumettre à validation une tournée sans commandes");
        }

        Set<Long> cooperativeIds = tournee.getCommandes().stream()
                .map(TourneeCommande::getCooperativeId)
                .collect(Collectors.toSet());

        // Si mono-coopérative : validation automatique
        if (cooperativeIds.size() <= 1) {
            tournee.setStatut(StatutTournee.PLANIFIEE);
            tourneeRepository.save(tournee);
            return List.of();
        }

        // Tournée mutualisée (> 1 coopérative) : créer une validation par coopérative
        for (Long coopId : cooperativeIds) {
            if (!validationMutualisationRepository.existsByTourneeIdAndCooperativeId(tourneeId, coopId)) {
                ValidationMutualisation val = ValidationMutualisation.builder()
                        .tournee(tournee)
                        .cooperativeId(coopId)
                        .statut(StatutValidation.EN_ATTENTE)
                        .build();
                tournee.addValidation(val);
                validationMutualisationRepository.save(val);
            }
        }

        tournee.setStatut(StatutTournee.EN_ATTENTE_VALIDATION);
        tourneeRepository.save(tournee);

        return validationMutualisationRepository.findByTourneeId(tourneeId).stream()
                .map(validationMutualisationMapper::toDTO)
                .collect(Collectors.toList());
    }

    private void validateVehiculeCapacity(Tournee tournee, BigDecimal newPoids, BigDecimal newVolume) {
        if (tournee.getVehiculeId() == null) {
            return;
        }

        try {
            VehiculeDTO vehicule = vehiculeClient.getVehiculeById(tournee.getVehiculeId());
            if (vehicule == null) {
                return;
            }

            BigDecimal currentPoids = tourneeCommandeRepository.sumPoidsChargeByTourneeId(tournee.getId());
            BigDecimal currentVolume = tourneeCommandeRepository.sumVolumeChargeByTourneeId(tournee.getId());

            BigDecimal totalPoids = currentPoids.add(newPoids != null ? newPoids : BigDecimal.ZERO);
            BigDecimal totalVolume = currentVolume.add(newVolume != null ? newVolume : BigDecimal.ZERO);

            if (vehicule.getCapaciteKg() != null && totalPoids.compareTo(vehicule.getCapaciteKg()) > 0) {
                throw new BusinessValidationException(
                        String.format("Capacité en poids dépassée pour le véhicule %s (max: %s kg, requis: %s kg)",
                                vehicule.getImmatriculation(), vehicule.getCapaciteKg(), totalPoids)
                );
            }

            if (vehicule.getCapaciteM3() != null && totalVolume.compareTo(vehicule.getCapaciteM3()) > 0) {
                throw new BusinessValidationException(
                        String.format("Capacité en volume dépassée pour le véhicule %s (max: %s m3, requis: %s m3)",
                                vehicule.getImmatriculation(), vehicule.getCapaciteM3(), totalVolume)
                );
            }
        } catch (BusinessValidationException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Impossible de valider la capacité du véhicule auprès du vehicule-service: {}", e.getMessage());
        }
    }

    private Tournee findTourneeOrThrow(Long id) {
        return tourneeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tournée introuvable avec l'ID : " + id));
    }

    private void validateDates(LocalDateTime dateDepart, LocalDateTime dateFin) {
        if (dateDepart != null && dateFin != null && dateFin.isBefore(dateDepart)) {
            throw new BusinessValidationException("La date de fin ne peut pas être antérieure à la date de départ");
        }
    }
}
