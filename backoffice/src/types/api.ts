// Shared pagination wrapper (Spring Data Page & order-coop PageResponse)
export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number?: number;
  page?: number;
  size: number;
}

// ==========================================
// 1. Chauffeur Service (/api/chauffeurs, /api/disponibilites)
// ==========================================
export type StatutChauffeur = 'ACTIF' | 'INACTIF' | 'SUSPENDU';
export type StatutDisponibilite = 'DISPONIBLE' | 'INDISPONIBLE' | 'EN_CONGE';

export interface DisponibiliteResponseDTO {
  id: number;
  chauffeurId: number;
  dateDebut: string;
  dateFin: string;
  statut: StatutDisponibilite;
}

export interface DisponibiliteRequestDTO {
  chauffeurId: number;
  dateDebut: string;
  dateFin: string;
  statut: StatutDisponibilite;
}

export interface ChauffeurResponseDTO {
  id: number;
  keycloakId: string;
  nom: string;
  telephone: string;
  numeroPermis: string;
  statut: StatutChauffeur;
}

export interface ChauffeurDetailResponseDTO extends ChauffeurResponseDTO {
  disponibilites: DisponibiliteResponseDTO[];
}

export interface ChauffeurRequestDTO {
  keycloakId: string;
  nom: string;
  telephone: string;
  numeroPermis: string;
  statut: StatutChauffeur;
}

// ==========================================
// 2. Vehicule Service (/api/vehicules, /api/affectations, /api/maintenances)
// ==========================================
export type VehiculeStatut = 'DISPONIBLE' | 'EN_COURSE' | 'EN_MAINTENANCE' | 'HORS_SERVICE';
export type VehiculeType = 'FOURGON' | 'CAMION' | 'CAMIONNETTE' | 'POIDS_LOURD' | 'FRIGORIFIQUE';
export type AffectationStatut = 'PLANIFIEE' | 'ACTIVE' | 'TERMINEE' | 'ANNULEE';
export type MaintenanceStatut = 'PLANIFIEE' | 'EN_COURS' | 'TERMINEE' | 'ANNULEE';
export type MaintenanceType =
  | 'PREVENTIVE'
  | 'CURATIVE'
  | 'VIDANGE'
  | 'PNEUMATIQUE'
  | 'CONTROLE_TECHNIQUE'
  | 'AUTRE';

export interface VehiculeResponseDTO {
  id: number;
  immatriculation: string;
  type: VehiculeType;
  capaciteKg: number;
  capaciteM3: number;
  statut: VehiculeStatut;
  consommation: number;
}

export interface VehiculeRequestDTO {
  immatriculation: string;
  type: VehiculeType;
  capaciteKg: number;
  capaciteM3: number;
  statut: VehiculeStatut;
  consommation: number;
}

export interface AffectationVehiculeResponseDTO {
  id: number;
  vehiculeId: number;
  vehiculeImmatriculation: string;
  chauffeurId?: number | null;
  chauffeur?: ChauffeurResponseDTO | null;
  dateDebut: string;
  dateFin?: string | null;
  statut: AffectationStatut;
}

export interface AffectationVehiculeRequestDTO {
  vehiculeId: number;
  chauffeurId?: number | null;
  dateDebut: string;
  dateFin?: string | null;
  statut: AffectationStatut;
}

export interface MaintenanceResponseDTO {
  id: number;
  vehiculeId: number;
  vehiculeImmatriculation: string;
  type: MaintenanceType;
  dateDebut: string;
  dateFin?: string | null;
  statut: MaintenanceStatut;
}

export interface MaintenanceRequestDTO {
  vehiculeId: number;
  type: MaintenanceType;
  dateDebut: string;
  dateFin?: string | null;
  statut: MaintenanceStatut;
}

// ==========================================
// 3. Order Coop Service (/api/cooperatives, /api/adresses, /api/commandes, /api/reclamations, /api/factures)
// ==========================================
export type CommandeStatut = 'EN_ATTENTE' | 'EN_COURS' | 'LIVREE' | 'ECHEC' | 'ANNULEE';
export type ClaimDecision = 'RESOLUE' | 'REJETEE';

export interface CooperativeResponse {
  id: number;
  nom: string;
  ice: string;
  adresseSiege: string;
  ville: string;
  telephone: string;
  statut: string;
}

export interface CooperativeRequest {
  nom: string;
  ice: string;
  adresseSiege: string;
  ville: string;
  telephone: string;
  statut: string;
}

export interface AdresseResponse {
  id: number;
  libelle: string;
  ville: string;
  latitude: number;
  longitude: number;
  contact: string;
}

export interface AdresseRequest {
  libelle: string;
  ville: string;
  latitude: number;
  longitude: number;
  contact: string;
}

export interface ColisRequest {
  designation: string;
  poids: number;
  volume: number;
  fragile: boolean;
  perissable: boolean;
  typeProduit: string;
}

export interface ColisResponse extends ColisRequest {
  id: number;
  codeSuivi: string;
}

export interface CommandeSummary {
  id: number;
  reference: string;
  cooperativeId: number;
  statut: CommandeStatut;
  poidsTotal: number;
  volumeTotal: number;
  dateCreation: string;
  livraisonSouhaitee: string;
}

export interface CommandeResponse extends CommandeSummary {
  adresseOrigine: AdresseResponse;
  adresseDestination: AdresseResponse;
  colis: ColisResponse[];
}

export interface CommandeRequest {
  cooperativeId: number;
  adresseOrigineId: number;
  adresseDestinationId: number;
  livraisonSouhaitee: string;
  colis: ColisRequest[];
}

export interface Claim {
  id: number;
  commandeId: number;
  type: string;
  description: string;
  statut: string;
  dateCreation: string;
}

export interface ClaimInput {
  commandeId: number;
  type: string;
  description: string;
}

export interface Bill {
  id: number;
  commandeId: number;
  numero: string;
  montantTotal: number;
  statutPaiement: string;
  dateEmission: string;
  devise: string;
}

// ==========================================
// 4. Tournee Service (/api/tournees, /api/validations-mutualisation)
// ==========================================
export type StatutTournee =
  | 'BROUILLON'
  | 'EN_ATTENTE_VALIDATION'
  | 'PLANIFIEE'
  | 'EN_COURS'
  | 'TERMINEE'
  | 'ANNULEE';
export type StatutValidation = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';
export type TypeArret = 'COLLECTE' | 'LIVRAISON' | 'DEPOT' | 'RELAIS';

export interface TourneeResponseDTO {
  id: number;
  reference: string;
  vehiculeId?: number | null;
  affectationId?: number | null;
  dateDepart: string;
  dateFin?: string | null;
  statut: StatutTournee;
  distanceTotale: number;
  coutTotal: number;
}

export interface ArretResponseDTO {
  id: number;
  tourneeId: number;
  ordre: number;
  type: TypeArret;
  latitude: number;
  longitude: number;
  heurePrevue: string;
  heureReelle?: string | null;
}

export interface ArretRequestDTO {
  ordre: number;
  type: TypeArret;
  latitude: number;
  longitude: number;
  heurePrevue: string;
  heureReelle?: string | null;
}

export interface TourneeCommandeResponseDTO {
  id: number;
  tourneeId: number;
  commandeId: number;
  cooperativeId: number;
  poidsCharge: number;
  volumeCharge: number;
}

export interface TourneeCommandeRequestDTO {
  commandeId: number;
  cooperativeId: number;
  poidsCharge: number;
  volumeCharge: number;
}

export interface ValidationMutualisationResponseDTO {
  id: number;
  tourneeId: number;
  cooperativeId: number;
  statut: StatutValidation;
  dateValidation?: string | null;
}

export interface TourneeDetailResponseDTO extends TourneeResponseDTO {
  poidsTotalCharge: number;
  volumeTotalCharge: number;
  arrets: ArretResponseDTO[];
  commandes: TourneeCommandeResponseDTO[];
  validations: ValidationMutualisationResponseDTO[];
  vehicule?: VehiculeResponseDTO | null;
}

export interface TourneeRequestDTO {
  reference: string;
  vehiculeId?: number | null;
  affectationId?: number | null;
  dateDepart: string;
  dateFin?: string | null;
  statut?: StatutTournee;
  distanceTotale?: number;
  coutTotal?: number;
}

// ==========================================
// 5. Simulation Service (/api/simulations)
// ==========================================
export type StatutSimulation = 'SIMULEE' | 'CONVERTIE' | 'ARCHIVEE';

export interface SimulationCommandeDTO {
  commandeId: number;
  cooperativeId: number;
  poidsCharge: number;
  volumeCharge: number;
  origineLatitude: number;
  origineLongitude: number;
  destinationLatitude: number;
  destinationLongitude: number;
}

export interface SimulationResponseDTO {
  id: number;
  reference: string;
  tourneeId?: number | null;
  vehiculeId?: number | null;
  dateSimulation: string;
  statut: StatutSimulation;
  coutIsole: number;
  coutMutualise: number;
  economieEstimee: number;
  tauxEconomiePct: number;
  distanceIsoleeTotale: number;
  distanceMutualisee: number;
  poidsTotal: number;
  volumeTotal: number;
  nombreCooperatives: number;
}

export interface SimulationDetailResponseDTO extends SimulationResponseDTO {
  commandes: SimulationCommandeDTO[];
  vehicule?: VehiculeResponseDTO | null;
}

export interface SimulationRequestDTO {
  reference: string;
  vehiculeId?: number | null;
  tourneeId?: number | null;
  prixCarburantParLitre: number;
  coutFixeParTrajet: number;
  commandes: SimulationCommandeDTO[];
}

export interface ConvertSimulationTourneeRequestDTO {
  referenceTournee: string;
  vehiculeId?: number | null;
  affectationId?: number | null;
  dateDepart: string;
  dateFin?: string | null;
}

// ==========================================
// 6. Cost Allocation Service (/api/repartitions-cout)
// ==========================================
export type MethodeRepartition =
  | 'PRORATA_POIDS'
  | 'PRORATA_VOLUME'
  | 'PRORATA_MIXTE'
  | 'EGALITAIRE'
  | 'PERSONNALISEE';

export interface RepartitionCoutResponseDTO {
  id: number;
  tourneeId: number;
  cooperativeId: number;
  montant: number;
  pourcentage: number;
  methode: MethodeRepartition;
  coutTotalTournee: number;
  dateCalcul: string;
}

export interface TourneeRepartitionSummaryDTO {
  tourneeId: number;
  referenceTournee: string;
  coutTotal: number;
  methode: MethodeRepartition;
  nombreCooperatives: number;
  repartitions: RepartitionCoutResponseDTO[];
}

export interface CalculRepartitionRequestDTO {
  methode: MethodeRepartition;
  coutTotalOverride?: number | null;
  recalculer?: boolean;
}

export interface RepartitionPersonnaliseeRequestDTO {
  coutTotalOverride?: number | null;
  recalculer?: boolean;
  repartitions: Array<{ cooperativeId: number; pourcentage: number }>;
}

// ==========================================
// 7. Delivery Service (/deliveries)
// ==========================================
export type StatutLivraison = 'EN_ATTENTE' | 'EN_COURS' | 'LIVREE' | 'ECHEC';

export interface DeliveryDTO {
  id: number;
  commandeId: string;
  tourneeId: string;
  statut: StatutLivraison;
  dateLivraison: string | null;
  dateCreation: string;
  dateMaj: string;
}
