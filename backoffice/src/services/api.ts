import type {
  AdresseRequest,
  AdresseResponse,
  AffectationStatut,
  AffectationVehiculeRequestDTO,
  AffectationVehiculeResponseDTO,
  ArretRequestDTO,
  ArretResponseDTO,
  Bill,
  CalculRepartitionRequestDTO,
  ChauffeurDetailResponseDTO,
  ChauffeurRequestDTO,
  ChauffeurResponseDTO,
  Claim,
  ClaimDecision,
  ClaimInput,
  CommandeRequest,
  CommandeResponse,
  CommandeStatut,
  CommandeSummary,
  ConvertSimulationTourneeRequestDTO,
  CooperativeRequest,
  CooperativeResponse,
  DeliveryDTO,
  DisponibiliteRequestDTO,
  DisponibiliteResponseDTO,
  MaintenanceRequestDTO,
  MaintenanceResponseDTO,
  MaintenanceStatut,
  MaintenanceType,
  MethodeRepartition,
  PageResponse,
  RepartitionCoutResponseDTO,
  RepartitionPersonnaliseeRequestDTO,
  SimulationDetailResponseDTO,
  SimulationRequestDTO,
  SimulationResponseDTO,
  StatutLivraison,
  StatutSimulation,
  StatutTournee,
  StatutValidation,
  TourneeCommandeRequestDTO,
  TourneeCommandeResponseDTO,
  TourneeDetailResponseDTO,
  TourneeRepartitionSummaryDTO,
  TourneeRequestDTO,
  TourneeResponseDTO,
  ValidationMutualisationResponseDTO,
  VehiculeRequestDTO,
  VehiculeResponseDTO,
  VehiculeStatut,
  VehiculeType,
} from '../types/api';

export interface ApiConfig {
  baseUrl: string;
  /** Jeton d'accès courant (rafraîchi si besoin) ; null = non connecté. */
  getToken: () => Promise<string | null>;
  /** Appelé sur 401 : la session est expirée ou invalide. */
  onUnauthorized?: () => void;
}

export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

const STATUS_MESSAGES: Record<number, string> = {
  400: 'Requête invalide : vérifiez les champs saisis.',
  401: 'Session expirée ou absente : reconnectez-vous.',
  403: "Accès refusé pour votre rôle ou votre coopérative.",
  404: 'Ressource introuvable.',
  409: 'Conflit : la ressource a été modifiée ou existe déjà.',
  429: 'Trop de requêtes : réessayez dans quelques secondes.',
  502: 'Service indisponible derrière la gateway.',
  503: 'Service momentanément indisponible.',
  504: 'Délai dépassé côté serveur.',
};

/** Message lisible : champ "detail" des ProblemDetail Spring, sinon message générique par statut. */
async function errorMessage(res: Response): Promise<string> {
  const text = await res.text().catch(() => '');
  try {
    const body = JSON.parse(text) as { detail?: string; message?: string; title?: string };
    const detail = body.detail || body.message;
    if (detail) return detail;
  } catch {
    /* corps non JSON */
  }
  return STATUS_MESSAGES[res.status] || `Erreur HTTP ${res.status}`;
}

function buildUrl(baseUrl: string, path: string, params?: Record<string, unknown>): string {
  const cleanBase = baseUrl.replace(/\/+$/, '');
  const url = `${cleanBase}${path}`;
  if (!params) return url;
  const sp = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      sp.append(k, String(v));
    }
  });
  const qs = sp.toString();
  return qs ? `${url}?${qs}` : url;
}

async function request<T>(
  cfg: ApiConfig,
  method: string,
  path: string,
  options?: { params?: Record<string, unknown>; body?: unknown }
): Promise<T> {
  const headers: Record<string, string> = {
    'X-Correlation-ID': crypto.randomUUID(),
  };
  if (options?.body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  const token = await cfg.getToken();
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  let res: Response;
  try {
    res = await fetch(buildUrl(cfg.baseUrl, path, options?.params), {
      method,
      headers,
      body: options?.body !== undefined ? JSON.stringify(options.body) : undefined,
    });
  } catch {
    throw new ApiError(0, "Gateway injoignable : vérifiez la connexion réseau ou l'URL de la gateway.");
  }

  if (!res.ok) {
    if (res.status === 401) cfg.onUnauthorized?.();
    throw new ApiError(res.status, await errorMessage(res));
  }
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

export function createApiClient(cfg: ApiConfig) {
  return {
    // 1. Vehicules
    vehicules: {
      list: (params?: { statut?: VehiculeStatut; type?: VehiculeType; page?: number; size?: number }) =>
        request<PageResponse<VehiculeResponseDTO>>(cfg, 'GET', '/api/vehicules', { params }),
      create: (body: VehiculeRequestDTO) =>
        request<VehiculeResponseDTO>(cfg, 'POST', '/api/vehicules', { body }),
      update: (id: number, body: VehiculeRequestDTO) =>
        request<VehiculeResponseDTO>(cfg, 'PUT', `/api/vehicules/${id}`, { body }),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/vehicules/${id}`),
    },
    affectations: {
      list: (params?: { statut?: AffectationStatut; chauffeurId?: number; page?: number; size?: number }) =>
        request<PageResponse<AffectationVehiculeResponseDTO>>(cfg, 'GET', '/api/affectations', { params }),
      create: (body: AffectationVehiculeRequestDTO) =>
        request<AffectationVehiculeResponseDTO>(cfg, 'POST', '/api/affectations', { body }),
      update: (id: number, body: AffectationVehiculeRequestDTO) =>
        request<AffectationVehiculeResponseDTO>(cfg, 'PUT', `/api/affectations/${id}`, { body }),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/affectations/${id}`),
    },
    maintenances: {
      list: (params?: { statut?: MaintenanceStatut; type?: MaintenanceType; page?: number; size?: number }) =>
        request<PageResponse<MaintenanceResponseDTO>>(cfg, 'GET', '/api/maintenances', { params }),
      create: (body: MaintenanceRequestDTO) =>
        request<MaintenanceResponseDTO>(cfg, 'POST', '/api/maintenances', { body }),
      update: (id: number, body: MaintenanceRequestDTO) =>
        request<MaintenanceResponseDTO>(cfg, 'PUT', `/api/maintenances/${id}`, { body }),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/maintenances/${id}`),
    },

    // 2. Chauffeurs & Disponibilites
    chauffeurs: {
      list: (params?: { page?: number; size?: number }) =>
        request<PageResponse<ChauffeurResponseDTO>>(cfg, 'GET', '/api/chauffeurs', { params }),
      get: (id: number) => request<ChauffeurDetailResponseDTO>(cfg, 'GET', `/api/chauffeurs/${id}`),
      create: (body: ChauffeurRequestDTO) =>
        request<ChauffeurResponseDTO>(cfg, 'POST', '/api/chauffeurs', { body }),
      update: (id: number, body: ChauffeurRequestDTO) =>
        request<ChauffeurResponseDTO>(cfg, 'PUT', `/api/chauffeurs/${id}`, { body }),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/chauffeurs/${id}`),
    },
    disponibilites: {
      list: (params?: { page?: number; size?: number }) =>
        request<PageResponse<DisponibiliteResponseDTO>>(cfg, 'GET', '/api/disponibilites', { params }),
      byChauffeur: (chauffeurId: number) =>
        request<DisponibiliteResponseDTO[]>(cfg, 'GET', `/api/disponibilites/chauffeur/${chauffeurId}`),
      create: (body: DisponibiliteRequestDTO) =>
        request<DisponibiliteResponseDTO>(cfg, 'POST', '/api/disponibilites', { body }),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/disponibilites/${id}`),
    },

    // 3. Order Coop Service
    cooperatives: {
      list: (params?: { page?: number; size?: number }) =>
        request<PageResponse<CooperativeResponse>>(cfg, 'GET', '/api/cooperatives', { params }),
      create: (body: CooperativeRequest) =>
        request<CooperativeResponse>(cfg, 'POST', '/api/cooperatives', { body }),
      update: (id: number, body: CooperativeRequest) =>
        request<CooperativeResponse>(cfg, 'PUT', `/api/cooperatives/${id}`, { body }),
    },
    adresses: {
      list: (params?: { ville?: string; page?: number; size?: number }) =>
        request<PageResponse<AdresseResponse>>(cfg, 'GET', '/api/adresses', { params }),
      create: (body: AdresseRequest) =>
        request<AdresseResponse>(cfg, 'POST', '/api/adresses', { body }),
    },
    commandes: {
      list: (params: { cooperativeId: number; statut?: CommandeStatut; page?: number; size?: number }) =>
        request<PageResponse<CommandeSummary>>(cfg, 'GET', '/api/commandes', { params }),
      get: (id: number, cooperativeId: number) =>
        request<CommandeResponse>(cfg, 'GET', `/api/commandes/${id}`, { params: { cooperativeId } }),
      create: (body: CommandeRequest) =>
        request<CommandeResponse>(cfg, 'POST', '/api/commandes', { body }),
      updateStatut: (id: number, cooperativeId: number, statut: CommandeStatut) =>
        request<CommandeSummary>(cfg, 'PATCH', `/api/commandes/${id}/statut`, {
          params: { cooperativeId },
          body: { statut },
        }),
    },
    reclamations: {
      list: (params?: { cooperativeId?: number; statut?: string; page?: number; size?: number }) =>
        request<PageResponse<Claim>>(cfg, 'GET', '/api/reclamations', { params }),
      create: (body: ClaimInput, cooperativeId?: number) =>
        request<Claim>(cfg, 'POST', '/api/reclamations', { params: { cooperativeId }, body }),
      decide: (id: number, statut: ClaimDecision, cooperativeId?: number) =>
        request<Claim>(cfg, 'PATCH', `/api/reclamations/${id}/statut`, {
          params: { cooperativeId },
          body: { statut },
        }),
    },
    factures: {
      list: (params?: { cooperativeId?: number; page?: number; size?: number }) =>
        request<PageResponse<Bill>>(cfg, 'GET', '/api/factures', { params }),
    },

    // 4. Tournees & Validations
    tournees: {
      list: (params?: { statut?: StatutTournee; page?: number; size?: number }) =>
        request<PageResponse<TourneeResponseDTO>>(cfg, 'GET', '/api/tournees', { params }),
      get: (id: number) => request<TourneeDetailResponseDTO>(cfg, 'GET', `/api/tournees/${id}`),
      create: (body: TourneeRequestDTO) =>
        request<TourneeResponseDTO>(cfg, 'POST', '/api/tournees', { body }),
      updateStatut: (id: number, statut: StatutTournee) =>
        request<TourneeResponseDTO>(cfg, 'PATCH', `/api/tournees/${id}/statut`, { params: { statut } }),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/tournees/${id}`),
      addArret: (tourneeId: number, body: ArretRequestDTO) =>
        request<ArretResponseDTO>(cfg, 'POST', `/api/tournees/${tourneeId}/arrets`, { body }),
      addCommande: (tourneeId: number, body: TourneeCommandeRequestDTO) =>
        request<TourneeCommandeResponseDTO>(cfg, 'POST', `/api/tournees/${tourneeId}/commandes`, { body }),
      soumettreValidations: (tourneeId: number) =>
        request<ValidationMutualisationResponseDTO[]>(cfg, 'POST', `/api/tournees/${tourneeId}/validations/soumettre`),
    },
    validations: {
      byTournee: (tourneeId: number) =>
        request<ValidationMutualisationResponseDTO[]>(cfg, 'GET', `/api/validations-mutualisation/tournee/${tourneeId}`),
      byCooperative: (cooperativeId: number, params?: { statut?: StatutValidation; page?: number; size?: number }) =>
        request<PageResponse<ValidationMutualisationResponseDTO>>(
          cfg,
          'GET',
          `/api/validations-mutualisation/cooperative/${cooperativeId}`,
          { params }
        ),
      decider: (id: number, decision: StatutValidation) =>
        request<ValidationMutualisationResponseDTO>(cfg, 'PATCH', `/api/validations-mutualisation/${id}/decider`, {
          body: { decision },
        }),
    },

    // 5. Simulations
    simulations: {
      list: (params?: { statut?: StatutSimulation; page?: number; size?: number }) =>
        request<PageResponse<SimulationResponseDTO>>(cfg, 'GET', '/api/simulations', { params }),
      get: (id: number) => request<SimulationDetailResponseDTO>(cfg, 'GET', `/api/simulations/${id}`),
      create: (body: SimulationRequestDTO) =>
        request<SimulationDetailResponseDTO>(cfg, 'POST', '/api/simulations', { body }),
      convertir: (id: number, body: ConvertSimulationTourneeRequestDTO) =>
        request<TourneeResponseDTO>(cfg, 'POST', `/api/simulations/${id}/convertir-tournee`, { body }),
      archiver: (id: number) =>
        request<SimulationResponseDTO>(cfg, 'PATCH', `/api/simulations/${id}/archiver`),
      remove: (id: number) => request<void>(cfg, 'DELETE', `/api/simulations/${id}`),
    },

    // 6. Cost Allocation
    repartitions: {
      list: (params?: { methode?: MethodeRepartition; page?: number; size?: number }) =>
        request<PageResponse<RepartitionCoutResponseDTO>>(cfg, 'GET', '/api/repartitions-cout', { params }),
      byTournee: (tourneeId: number) =>
        request<TourneeRepartitionSummaryDTO>(cfg, 'GET', `/api/repartitions-cout/tournee/${tourneeId}`),
      calculer: (tourneeId: number, body: CalculRepartitionRequestDTO) =>
        request<TourneeRepartitionSummaryDTO>(cfg, 'POST', `/api/repartitions-cout/tournee/${tourneeId}/calculer`, {
          body,
        }),
      personnalisee: (tourneeId: number, body: RepartitionPersonnaliseeRequestDTO) =>
        request<TourneeRepartitionSummaryDTO>(
          cfg,
          'POST',
          `/api/repartitions-cout/tournee/${tourneeId}/personnalisee`,
          { body }
        ),
      removeByTournee: (tourneeId: number) =>
        request<void>(cfg, 'DELETE', `/api/repartitions-cout/tournee/${tourneeId}`),
    },

    // 7. Delivery Service
    deliveries: {
      list: (params?: { tourneeId?: number; statut?: StatutLivraison }) =>
        request<DeliveryDTO[]>(cfg, 'GET', '/deliveries', { params }),
      create: (body: { commandeId: number; tourneeId: number }) =>
        request<DeliveryDTO>(cfg, 'POST', '/deliveries', { body }),
      updateStatus: (id: number, statut: StatutLivraison) =>
        request<DeliveryDTO>(cfg, 'PATCH', `/deliveries/${id}/status`, { body: { statut } }),
    },
  };
}
