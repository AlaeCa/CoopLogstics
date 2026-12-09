import { useEffect, useState } from 'react';
import { Check, X } from 'lucide-react';
import { ErrorBanner, PageHeader, StatusBadge, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { StatutValidation, ValidationMutualisationResponseDTO } from '../types/api';

export function ValidationsPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [coopId, setCoopId] = useState<number>(demo.cooperatives[0]?.id ?? 1);
  const [validations, setValidations] = useState<ValidationMutualisationResponseDTO[]>(demo.validations);

  const loadData = async () => {
    if (mode === 'demo') {
      setValidations(demo.validations);
      setError(null);
      return;
    }
    try {
      setError(null);
      const res = await api.validations.byCooperative(coopId, { size: 50 });
      setValidations(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load validations');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, coopId, demo.validations]);

  const handleDecision = async (id: number, decision: StatutValidation) => {
    if (mode === 'demo') {
      demo.setValidations((prev) =>
        prev.map((v) =>
          v.id === id ? { ...v, statut: decision, dateValidation: new Date().toISOString() } : v
        )
      );
      return;
    }
    try {
      await api.validations.decider(id, decision);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Decision failed');
    }
  };

  return (
    <div>
      <PageHeader
        title="Validations de mutualisation"
        description="Accepter ou refuser la participation de chaque coopérative avant le départ (service tournee)."
        actions={
          mode === 'live' && (
            <select
              value={coopId}
              onChange={(e) => setCoopId(Number(e.target.value))}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              {demo.cooperatives.map((c) => (
                <option key={c.id} value={c.id}>{c.nom}</option>
              ))}
            </select>
          )
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Validation ID</th>
                <th className="px-4 py-3">Route</th>
                <th className="px-4 py-3">Cooperative</th>
                <th className="px-4 py-3">Decision Date</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {validations.map((v) => {
                const coop = demo.cooperatives.find((c) => c.id === v.cooperativeId);
                return (
                  <tr key={v.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono text-xs text-slate-600">#{v.id}</td>
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">Route #{v.tourneeId}</td>
                    <td className="px-4 py-3 text-slate-700">{coop ? coop.nom : `Coop #${v.cooperativeId}`}</td>
                    <td className="px-4 py-3 text-slate-600">{formatDateTime(v.dateValidation)}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={v.statut} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      {v.statut === 'EN_ATTENTE' ? (
                        <div className="inline-flex gap-1.5">
                          <button
                            onClick={() => handleDecision(v.id, 'ACCEPTEE')}
                            className="inline-flex items-center gap-1 rounded-md bg-emerald-50 px-2.5 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-100"
                          >
                            <Check className="h-3.5 w-3.5" /> Accept
                          </button>
                          <button
                            onClick={() => handleDecision(v.id, 'REFUSEE')}
                            className="inline-flex items-center gap-1 rounded-md bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100"
                          >
                            <X className="h-3.5 w-3.5" /> Refuse
                          </button>
                        </div>
                      ) : (
                        <span className="text-xs text-slate-400">Decided</span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
