import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import {
  completeLoginIfNeeded,
  freshSession,
  loadSession,
  login as oidcLogin,
  logout as oidcLogout,
  profileFrom,
  type OidcSession,
  type UserProfile,
} from '../auth/oidc';
import {
  demoAdresses,
  demoAffectations,
  demoChauffeurs,
  demoCommandes,
  demoCooperatives,
  demoDeliveries,
  demoDisponibilites,
  demoFactures,
  demoMaintenances,
  demoReclamations,
  demoRepartitions,
  demoSimulations,
  demoTournees,
  demoValidations,
  demoVehicules,
} from '../data/demoData';
import { createApiClient } from '../services/api';
import type {
  AdresseResponse,
  AffectationVehiculeResponseDTO,
  Bill,
  ChauffeurResponseDTO,
  Claim,
  CommandeSummary,
  CooperativeResponse,
  DeliveryDTO,
  DisponibiliteResponseDTO,
  MaintenanceResponseDTO,
  RepartitionCoutResponseDTO,
  SimulationDetailResponseDTO,
  TourneeDetailResponseDTO,
  ValidationMutualisationResponseDTO,
  VehiculeResponseDTO,
} from '../types/api';

export type DataMode = 'demo' | 'live';

interface DemoStore {
  cooperatives: CooperativeResponse[];
  setCooperatives: React.Dispatch<React.SetStateAction<CooperativeResponse[]>>;
  adresses: AdresseResponse[];
  setAdresses: React.Dispatch<React.SetStateAction<AdresseResponse[]>>;
  vehicules: VehiculeResponseDTO[];
  setVehicules: React.Dispatch<React.SetStateAction<VehiculeResponseDTO[]>>;
  chauffeurs: ChauffeurResponseDTO[];
  setChauffeurs: React.Dispatch<React.SetStateAction<ChauffeurResponseDTO[]>>;
  disponibilites: DisponibiliteResponseDTO[];
  setDisponibilites: React.Dispatch<React.SetStateAction<DisponibiliteResponseDTO[]>>;
  affectations: AffectationVehiculeResponseDTO[];
  setAffectations: React.Dispatch<React.SetStateAction<AffectationVehiculeResponseDTO[]>>;
  maintenances: MaintenanceResponseDTO[];
  setMaintenances: React.Dispatch<React.SetStateAction<MaintenanceResponseDTO[]>>;
  commandes: CommandeSummary[];
  setCommandes: React.Dispatch<React.SetStateAction<CommandeSummary[]>>;
  reclamations: Claim[];
  setReclamations: React.Dispatch<React.SetStateAction<Claim[]>>;
  factures: Bill[];
  setFactures: React.Dispatch<React.SetStateAction<Bill[]>>;
  simulations: SimulationDetailResponseDTO[];
  setSimulations: React.Dispatch<React.SetStateAction<SimulationDetailResponseDTO[]>>;
  tournees: TourneeDetailResponseDTO[];
  setTournees: React.Dispatch<React.SetStateAction<TourneeDetailResponseDTO[]>>;
  validations: ValidationMutualisationResponseDTO[];
  setValidations: React.Dispatch<React.SetStateAction<ValidationMutualisationResponseDTO[]>>;
  repartitions: RepartitionCoutResponseDTO[];
  setRepartitions: React.Dispatch<React.SetStateAction<RepartitionCoutResponseDTO[]>>;
  deliveries: DeliveryDTO[];
  setDeliveries: React.Dispatch<React.SetStateAction<DeliveryDTO[]>>;
}

interface BackofficeContextValue {
  mode: DataMode;
  setMode: (m: DataMode) => void;
  gatewayUrl: string;
  setGatewayUrl: (url: string) => void;
  auth: AuthState;
  api: ReturnType<typeof createApiClient>;
  demo: DemoStore;
}

export interface AuthState {
  ready: boolean;
  user: UserProfile | null;
  expiresAt: number | null;
  error: string | null;
  login: () => void;
  logout: () => void;
}

const BackofficeContext = createContext<BackofficeContextValue | null>(null);

export function BackofficeProvider({ children }: { children: React.ReactNode }) {
  const [mode, setModeState] = useState<DataMode>(
    () => (localStorage.getItem('coop_mode') as DataMode) || 'demo'
  );
  const [gatewayUrl, setGatewayUrlState] = useState<string>(
    () => localStorage.getItem('coop_gateway_url') || ''
  );
  const [session, setSession] = useState<OidcSession | null>(() => loadSession());
  const sessionRef = useRef(session);
  sessionRef.current = session;
  const [authReady, setAuthReady] = useState(false);
  const [authError, setAuthError] = useState<string | null>(null);

  // Ancien stockage du jeton collé à la main : on le supprime.
  useEffect(() => localStorage.removeItem('coop_auth_token'), []);

  // Retour de Keycloak (?code=...) : échange du code contre les jetons.
  useEffect(() => {
    completeLoginIfNeeded()
      .then((result) => {
        if (result) {
          setSession(result.session);
          localStorage.setItem('coop_mode', 'live');
          setModeState('live');
          if (result.returnTo !== window.location.pathname) window.history.replaceState({}, '', result.returnTo);
        }
      })
      .catch((err: Error) => setAuthError(err.message))
      .finally(() => setAuthReady(true));
  }, []);

  const getToken = useCallback(async () => {
    const fresh = await freshSession(sessionRef.current);
    if (fresh !== sessionRef.current) setSession(fresh);
    return fresh?.accessToken ?? null;
  }, []);

  const auth: AuthState = useMemo(
    () => ({
      ready: authReady,
      user: session ? profileFrom(session) : null,
      expiresAt: session?.expiresAt ?? null,
      error: authError,
      login: () => void oidcLogin(),
      logout: () => oidcLogout(sessionRef.current),
    }),
    [authReady, session, authError]
  );

  const setMode = (m: DataMode) => {
    localStorage.setItem('coop_mode', m);
    setModeState(m);
  };
  const setGatewayUrl = (url: string) => {
    localStorage.setItem('coop_gateway_url', url);
    setGatewayUrlState(url);
  };
  const api = useMemo(
    () =>
      createApiClient({
        baseUrl: gatewayUrl,
        getToken,
        onUnauthorized: () => setSession(null),
      }),
    [gatewayUrl, getToken]
  );

  const [cooperatives, setCooperatives] = useState(demoCooperatives);
  const [adresses, setAdresses] = useState(demoAdresses);
  const [vehicules, setVehicules] = useState(demoVehicules);
  const [chauffeurs, setChauffeurs] = useState(demoChauffeurs);
  const [disponibilites, setDisponibilites] = useState(demoDisponibilites);
  const [affectations, setAffectations] = useState(demoAffectations);
  const [maintenances, setMaintenances] = useState(demoMaintenances);
  const [commandes, setCommandes] = useState(demoCommandes);
  const [reclamations, setReclamations] = useState(demoReclamations);
  const [factures, setFactures] = useState(demoFactures);
  const [simulations, setSimulations] = useState(demoSimulations);
  const [tournees, setTournees] = useState(demoTournees);
  const [validations, setValidations] = useState(demoValidations);
  const [repartitions, setRepartitions] = useState(demoRepartitions);
  const [deliveries, setDeliveries] = useState(demoDeliveries);

  const demo: DemoStore = {
    cooperatives,
    setCooperatives,
    adresses,
    setAdresses,
    vehicules,
    setVehicules,
    chauffeurs,
    setChauffeurs,
    disponibilites,
    setDisponibilites,
    affectations,
    setAffectations,
    maintenances,
    setMaintenances,
    commandes,
    setCommandes,
    reclamations,
    setReclamations,
    factures,
    setFactures,
    simulations,
    setSimulations,
    tournees,
    setTournees,
    validations,
    setValidations,
    repartitions,
    setRepartitions,
    deliveries,
    setDeliveries,
  };

  return (
    <BackofficeContext.Provider
      value={{ mode, setMode, gatewayUrl, setGatewayUrl, auth, api, demo }}
    >
      {children}
    </BackofficeContext.Provider>
  );
}

export function useBackoffice() {
  const ctx = useContext(BackofficeContext);
  if (!ctx) throw new Error('useBackoffice must be used inside BackofficeProvider');
  return ctx;
}
