import React, { createContext, useContext, useMemo, useState } from 'react';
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
  authToken: string;
  setAuthToken: (token: string) => void;
  api: ReturnType<typeof createApiClient>;
  demo: DemoStore;
}

const BackofficeContext = createContext<BackofficeContextValue | null>(null);

export function BackofficeProvider({ children }: { children: React.ReactNode }) {
  const [mode, setModeState] = useState<DataMode>(
    () => (localStorage.getItem('coop_mode') as DataMode) || 'demo'
  );
  const [gatewayUrl, setGatewayUrlState] = useState<string>(
    () => localStorage.getItem('coop_gateway_url') || ''
  );
  const [authToken, setAuthTokenState] = useState<string>(
    () => localStorage.getItem('coop_auth_token') || ''
  );

  const setMode = (m: DataMode) => {
    localStorage.setItem('coop_mode', m);
    setModeState(m);
  };
  const setGatewayUrl = (url: string) => {
    localStorage.setItem('coop_gateway_url', url);
    setGatewayUrlState(url);
  };
  const setAuthToken = (token: string) => {
    localStorage.setItem('coop_auth_token', token);
    setAuthTokenState(token);
  };

  const api = useMemo(
    () => createApiClient({ baseUrl: gatewayUrl, token: authToken }),
    [gatewayUrl, authToken]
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
      value={{ mode, setMode, gatewayUrl, setGatewayUrl, authToken, setAuthToken, api, demo }}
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
