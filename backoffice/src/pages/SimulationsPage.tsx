import React, { useEffect, useState } from 'react';
import { Archive, ArrowRightCircle, Plus, TrendingDown } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatCurrency, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { SimulationResponseDTO } from '../types/api';

export function SimulationsPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [simulations, setSimulations] = useState<SimulationResponseDTO[]>(demo.simulations);

  const [createOpen, setCreateOpen] = useState(false);
  const [simRef, setSimRef] = useState('SIM-2026-003');
  const [vehiculeId, setVehiculeId] = useState(2);
  const [fuelPrice, setFuelPrice] = useState(12.5);
  const [fixedCost, setFixedCost] = useState(800);

  const loadData = async () => {
    if (mode === 'demo') {
      setSimulations(demo.simulations);
      setError(null);
      return;
    }
    try {
      setError(null);
      const res = await api.simulations.list({ size: 50 });
      setSimulations(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load simulations');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, demo.simulations]);

  const handleArchive = async (id: number) => {
    if (mode === 'demo') {
      demo.setSimulations((prev) =>
        prev.map((s) => (s.id === id ? { ...s, statut: 'ARCHIVEE' } : s))
      );
      return;
    }
    try {
      await api.simulations.archiver(id);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Archive failed');
    }
  };

  const handleConvert = async (sim: SimulationResponseDTO) => {
    const refTournee = `TRN-${sim.reference}`;
    if (mode === 'demo') {
      demo.setSimulations((prev) =>
        prev.map((s) => (s.id === sim.id ? { ...s, statut: 'CONVERTIE', tourneeId: Date.now() } : s))
      );
      demo.setTournees((prev) => [
        {
          id: Date.now(),
          reference: refTournee,
          vehiculeId: sim.vehiculeId ?? 1,
          affectationId: null,
          dateDepart: new Date().toISOString(),
          dateFin: null,
          statut: 'BROUILLON',
          distanceTotale: sim.distanceMutualisee,
          coutTotal: sim.coutMutualise,
          poidsTotalCharge: sim.poidsTotal,
          volumeTotalCharge: sim.volumeTotal,
          arrets: [],
          commandes: [],
          validations: [],
        },
        ...prev,
      ]);
      return;
    }
    try {
      await api.simulations.convertir(sim.id, {
        referenceTournee: refTournee,
        vehiculeId: sim.vehiculeId ?? undefined,
        dateDepart: new Date().toISOString().slice(0, 19),
      });
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Convert to route failed');
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      demo.setSimulations((prev) => [
        {
          id: Date.now(),
          reference: simRef,
          tourneeId: null,
          vehiculeId,
          dateSimulation: new Date().toISOString(),
          statut: 'SIMULEE',
          coutIsole: 9500,
          coutMutualise: 6600,
          economieEstimee: 2900,
          tauxEconomiePct: 30.53,
          distanceIsoleeTotale: 980,
          distanceMutualisee: 610,
          poidsTotal: 7500,
          volumeTotal: 28,
          nombreCooperatives: 2,
          commandes: [],
        },
        ...prev,
      ]);
      setCreateOpen(false);
      return;
    }
    try {
      await api.simulations.create({
        reference: simRef,
        vehiculeId,
        prixCarburantParLitre: fuelPrice,
        coutFixeParTrajet: fixedCost,
        commandes: [
          {
            commandeId: 101,
            cooperativeId: 1,
            poidsCharge: 4200,
            volumeCharge: 16.5,
            origineLatitude: 30.3342,
            origineLongitude: -9.4972,
            destinationLatitude: 33.6352,
            destinationLongitude: -7.4981,
          },
        ],
      });
      setCreateOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create simulation failed');
    }
  };

  return (
    <div>
      <PageHeader
        title="Simulations avant tournée"
        description="Comparer le coût seul et mutualisé, puis convertir les simulations rentables en tournées (simulation-service)."
        actions={
          <button
            onClick={() => setCreateOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            <Plus className="h-4 w-4" /> New Simulation
          </button>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="grid gap-4 md:grid-cols-2">
        {simulations.map((s) => (
          <div key={s.id} className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs">
            <div className="flex items-start justify-between gap-3">
              <div>
                <p className="font-mono text-sm font-bold text-slate-900">{s.reference}</p>
                <p className="text-xs text-slate-500">
                  Simulated {formatDateTime(s.dateSimulation)} · {s.nombreCooperatives} cooperatives
                </p>
              </div>
              <StatusBadge status={s.statut} />
            </div>

            <div className="mt-4 grid grid-cols-3 gap-3 rounded-lg bg-slate-50 p-3 text-center">
              <div>
                <p className="text-[11px] uppercase text-slate-500">Standalone</p>
                <p className="mt-0.5 text-sm font-semibold text-slate-700">{formatCurrency(s.coutIsole)}</p>
              </div>
              <div>
                <p className="text-[11px] uppercase text-slate-500">Pooled</p>
                <p className="mt-0.5 text-sm font-semibold text-slate-900">{formatCurrency(s.coutMutualise)}</p>
              </div>
              <div>
                <p className="text-[11px] uppercase text-emerald-700">Est. Savings</p>
                <p className="mt-0.5 flex items-center justify-center gap-1 text-sm font-bold text-emerald-600">
                  <TrendingDown className="h-3.5 w-3.5" />
                  {s.tauxEconomiePct.toFixed(1)}%
                </p>
              </div>
            </div>

            <div className="mt-3 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500">
              <span>
                Distance: {s.distanceIsoleeTotale} km → <strong>{s.distanceMutualisee} km</strong>
              </span>
              <span>
                Load: {s.poidsTotal.toLocaleString()} kg · {s.volumeTotal} m³
              </span>
            </div>

            <div className="mt-4 flex justify-end gap-2 border-t border-slate-100 pt-3">
              {s.statut === 'SIMULEE' && (
                <>
                  <button
                    onClick={() => handleArchive(s.id)}
                    className="inline-flex items-center gap-1 rounded-lg border border-slate-300 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
                  >
                    <Archive className="h-3.5 w-3.5" /> Archive
                  </button>
                  <button
                    onClick={() => handleConvert(s)}
                    className="inline-flex items-center gap-1 rounded-lg bg-emerald-600 px-3 py-1.5 text-xs font-medium text-white hover:bg-emerald-700"
                  >
                    <ArrowRightCircle className="h-3.5 w-3.5" /> Convert to Route
                  </button>
                </>
              )}
            </div>
          </div>
        ))}
      </div>

      <Modal open={createOpen} title="Run Pooling Simulation" onClose={() => setCreateOpen(false)}>
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700">Simulation Reference</label>
            <input
              required
              value={simRef}
              onChange={(e) => setSimRef(e.target.value)}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Vehicle</label>
              <select
                value={vehiculeId}
                onChange={(e) => setVehiculeId(Number(e.target.value))}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {demo.vehicules.map((v) => (
                  <option key={v.id} value={v.id}>{v.immatriculation}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Fuel (MAD/L)</label>
              <input
                type="number"
                step="0.1"
                value={fuelPrice}
                onChange={(e) => setFuelPrice(Number(e.target.value))}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Fixed Cost</label>
              <input
                type="number"
                value={fixedCost}
                onChange={(e) => setFixedCost(Number(e.target.value))}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Run Simulation
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
