import React, { useEffect, useState } from 'react';
import { Calculator } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatCurrency, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { MethodeRepartition, RepartitionCoutResponseDTO } from '../types/api';

const METHODES: MethodeRepartition[] = [
  'PRORATA_POIDS',
  'PRORATA_VOLUME',
  'PRORATA_MIXTE',
  'EGALITAIRE',
  'PERSONNALISEE',
];

export function CostAllocationPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [repartitions, setRepartitions] = useState<RepartitionCoutResponseDTO[]>(demo.repartitions);

  const [calcOpen, setCalcOpen] = useState(false);
  const [tourneeId, setTourneeId] = useState<number>(demo.tournees[0]?.id ?? 1);
  const [methode, setMethode] = useState<MethodeRepartition>('PRORATA_POIDS');
  const [recalculer, setRecalculer] = useState(true);

  const loadData = async () => {
    if (mode === 'demo') {
      setRepartitions(demo.repartitions);
      setError(null);
      return;
    }
    try {
      setError(null);
      const res = await api.repartitions.list({ size: 50 });
      setRepartitions(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load cost allocations');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, demo.repartitions]);

  const handleCalculate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      const route = demo.tournees.find((t) => t.id === tourneeId);
      const total = route?.coutTotal ?? 6000;
      const coops = route?.commandes.length ? route.commandes : [{ cooperativeId: 1 }, { cooperativeId: 2 }];
      const sharePct = Number((100 / coops.length).toFixed(2));
      const newRows: RepartitionCoutResponseDTO[] = coops.map((c, idx) => ({
        id: Date.now() + idx,
        tourneeId,
        cooperativeId: c.cooperativeId,
        montant: Number(((total * sharePct) / 100).toFixed(2)),
        pourcentage: sharePct,
        methode,
        coutTotalTournee: total,
        dateCalcul: new Date().toISOString(),
      }));
      demo.setRepartitions((prev) => [...newRows, ...prev.filter((r) => r.tourneeId !== tourneeId)]);
      setCalcOpen(false);
      return;
    }
    try {
      await api.repartitions.calculer(tourneeId, { methode, recalculer });
      setCalcOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Cost calculation failed');
    }
  };

  return (
    <div>
      <PageHeader
        title="Répartition des coûts"
        description="Partage du coût des tournées mutualisées entre coopératives participantes (cost-allocation)."
        actions={
          <button
            onClick={() => setCalcOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            <Calculator className="h-4 w-4" /> Calculate Split
          </button>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Route</th>
                <th className="px-4 py-3">Cooperative</th>
                <th className="px-4 py-3">Method</th>
                <th className="px-4 py-3">Share (%)</th>
                <th className="px-4 py-3">Allocated Amount</th>
                <th className="px-4 py-3">Route Total</th>
                <th className="px-4 py-3">Calculated At</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {repartitions.map((r) => {
                const coop = demo.cooperatives.find((c) => c.id === r.cooperativeId);
                return (
                  <tr key={r.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">Route #{r.tourneeId}</td>
                    <td className="px-4 py-3 text-slate-700">{coop ? coop.nom : `Coop #${r.cooperativeId}`}</td>
                    <td className="px-4 py-3"><StatusBadge status={r.methode} /></td>
                    <td className="px-4 py-3 font-semibold text-slate-800">{r.pourcentage}%</td>
                    <td className="px-4 py-3 font-bold text-emerald-700">{formatCurrency(r.montant)}</td>
                    <td className="px-4 py-3 text-slate-600">{formatCurrency(r.coutTotalTournee)}</td>
                    <td className="px-4 py-3 text-slate-500">{formatDateTime(r.dateCalcul)}</td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      <Modal open={calcOpen} title="Calculate Route Cost Split" onClose={() => setCalcOpen(false)}>
        <form onSubmit={handleCalculate} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700">Route (Tournée)</label>
            <select
              value={tourneeId}
              onChange={(e) => setTourneeId(Number(e.target.value))}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {demo.tournees.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.reference} — {formatCurrency(t.coutTotal)}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Allocation Method</label>
            <select
              value={methode}
              onChange={(e) => setMethode(e.target.value as MethodeRepartition)}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {METHODES.filter((m) => m !== 'PERSONNALISEE').map((m) => (
                <option key={m} value={m}>{m}</option>
              ))}
            </select>
          </div>
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={recalculer}
              onChange={(e) => setRecalculer(e.target.checked)}
              className="rounded border-slate-300 text-emerald-600"
            />
            Overwrite existing allocation if present
          </label>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCalcOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Calculate
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
