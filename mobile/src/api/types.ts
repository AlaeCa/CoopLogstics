export type DeliveryStatus = 'EN_ATTENTE' | 'EN_COURS' | 'LIVREE' | 'ECHEC';

export interface Delivery {
  id: number;
  commandeId: string;
  tourneeId: string;
  statut: DeliveryStatus;
  dateLivraison: string | null;
  destination: {
    libelle: string | null;
    ville: string | null;
    latitude: number | null;
    longitude: number | null;
    contact: string | null;
  } | null;
}

export const INCIDENT_TYPES = {
  CLIENT_ABSENT: 'Client absent',
  ADRESSE_INTROUVABLE: 'Adresse introuvable',
  COLIS_ENDOMMAGE: 'Colis endommagé',
  REFUS_CLIENT: 'Refus du client',
  AUTRE: 'Autre',
} as const;
export type IncidentType = keyof typeof INCIDENT_TYPES;

export interface Incident {
  id: number;
  type: IncidentType;
  description: string | null;
  statut: string;
  dateSignalement: string;
}

export interface Notification {
  id: number;
  message: string;
  type: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  totalPages: number;
}

export interface OrderSummary {
  id: number;
  reference: string;
  statut: string;
  poidsTotal: number;
  volumeTotal: number;
  dateCreation: string;
  livraisonSouhaitee: string | null;
}

export interface Address {
  libelle: string;
  ville: string;
  contact: string | null;
}

export interface Order extends OrderSummary {
  adresseOrigine: Address | null;
  adresseDestination: Address | null;
  colis: { id: number; codeSuivi: string; designation: string; poids: number }[];
}

export interface OrderTracking {
  statutLivraison: string | null;
  derniereSynchronisation: string | null;
}

export interface Claim {
  id: number;
  commandeId: number;
  type: string;
  description: string;
  statut: string;
  dateCreation: string;
}
