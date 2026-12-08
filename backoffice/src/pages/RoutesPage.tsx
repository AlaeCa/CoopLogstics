import React, { useEffect, useState } from 'react';
import { Eye, Plus, Send } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatCurrency, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { StatutTournee, TourneeDetailResponseDTO, TourneeResponseDTO } from '../types/api';

const ROUTE_STATUTS: StatutTournee[] = [
  'BROUILLON',
  'EN_ATTENTE_VALIDATION',
  'PLANIFIEE',
  'EN_COURS',
  'TERMINEE',
  'ANNULEE',
];

export function RoutesPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [tournees, setTournees] = useState<TourneeResponseDTO[]>(demo.tournees);
  const [detail, setDetail] = useState<TourneeDetailResponseDTO | null>(null);

  const [createOpen, setCreateOpen] = useState(false);
  const [form, setForm] = useState({
    reference: 'TRN-2026-003',
    vehiculeId: 2,
    dateDepart: '2026-12-12T07:00',
    distanceTotale: 420,
    coutTotal: 4900,
  });

  const loadData = async () => {
    if (mode === 'demo') {
      setTournees(demo.tournees);
      setError(null);
      return;
    }
    try {
      setError(null);
      const res = await api.tournees.list({ size: 50 });
      setTournees(res.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load routes');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, demo.tournees]);

  const openDetail = async (id: number) => {
    if (mode === 'demo') {
      setDetail(demo.tournees.find((t) => t.id === id) ?? null);
      return;
    }
    try {
      const res = await api.tournees.get(id);
      setDetail(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load route details');
    }
  };

  const handleStatusChange = async (id: number, statut: StatutTournee) => {
    if (mode === 'demo') {
      demo.setTournees((prev) => prev.map((t) => (t.id === id ? { ...t, statut } : t)));
      return;
    }
    try {
      await api.tournees.updateStatut(id, statut);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Status update failed');
    }
  };

  const handleSubmitValidations = async (id: number) => {
    if (mode === 'demo') {
      demo.setTournees((prev) =>
        prev.map((t) => (t.id === id ? { ...t, statut: 'EN_ATTENTE_VALIDATION' } : t))
      );
      return;
    }
    try {
      await api.tournees.soumettreValidations(id);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Submit validations failed');
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      demo.setTournees((prev) => [
        {
          id: Date.now(),
          ...form,
          statut: 'BROUILLON',
          poidsTotalCharge: 0,
          volumeTotalCharge: 0,
          arrets: [],
          commandes: [],
          validations: [],
        },
        ...prev,
      ]);
      setCreateOpen(false);
      return;
    }
    try {
      await api.tournees.create(form);
      setCreateOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create route failed');
    }
  };

  return (
    <div>
      <PageHeader
        title="Pooled Routes (Tournées)"
        description="Plan multi-cooperative routes, inspect ordered stops, and manage lifecycle status (tournee service)."
        actions={
          <button
            onClick={() => setCreateOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            <Plus className="h-4 w-4" /> New Route
          </button>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Reference</th>
                <th className="px-4 py-3">Departure</th>
                <th className="px-4 py-3">Distance</th>
                <th className="px-4 py-3">Total Cost</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {tournees.map((t) => (
                <tr key={t.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-mono font-semibold text-slate-900">{t.reference}</td>
                  <td className="px-4 py-3 text-slate-600">{formatDateTime(t.dateDepart)}</td>
                  <td className="px-4 py-3 text-slate-700">{t.distanceTotale} km</td>
                  <td className="px-4 py-3 font-medium text-slate-900">{formatCurrency(t.coutTotal)}</td>
                  <td className="px-4 py-3">
                    <StatusBadge status={t.statut} />
                  </td>
                  <td className="px-4 py-3 text-right">
                    <div className="inline-flex items-center gap-2">
                      <select
                        value={t.statut}
                        onChange={(e) => handleStatusChange(t.id, e.target.value as StatutTournee)}
                        className="rounded-md border border-slate-300 bg-white px-2 py-1 text-xs"
                      >
                        {ROUTE_STATUTS.map((s) => (
                          <option key={s} value={s}>{s}</option>
                        ))}
                      </select>
                      {t.statut === 'BROUILLON' && (
                        <button
                          onClick={() => handleSubmitValidations(t.id)}
                          className="inline-flex items-center gap-1 rounded-md bg-amber-50 px-2.5 py-1 text-xs font-medium text-amber-700 hover:bg-amber-100"
                          title="Submit for cooperative validation"
                        >
                          <Send className="h-3.5 w-3.5" /> Submit
                        </button>
                      )}
                      <button
                        onClick={() => openDetail(t.id)}
                        className="inline-flex items-center gap-1 rounded-md border border-slate-300 px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                      >
                        <Eye className="h-3.5 w-3.5" /> Details
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Route Detail Modal */}
      <Modal
        open={Boolean(detail)}
        title={detail ? `Route ${detail.reference}` : 'Route Details'}
        onClose={() => setDetail(null)}
        wide
      >
        {detail && (
          <div className="space-y-5">
            <div className="grid grid-cols-2 gap-3 rounded-lg bg-slate-50 p-4 text-xs sm:grid-cols-4">
              <div>
                <p className="text-slate-500">Status</p>
                <div className="mt-1"><StatusBadge status={detail.statut} /></div>
              </div>
              <div>
                <p className="text-slate-500">Distance / Cost</p>
                <p className="mt-1 font-semibold text-slate-900">
                  {detail.distanceTotale} km · {formatCurrency(detail.coutTotal)}
                </p>
              </div>
              <div>
                <p className="text-slate-500">Total Load</p>
                <p className="mt-1 font-semibold text-slate-900">
                  {detail.poidsTotalCharge} kg · {detail.volumeTotalCharge} m³
                </p>
              </div>
              <div>
                <p className="text-slate-500">Vehicle</p>
                <p className="mt-1 font-mono font-semibold text-slate-900">
                  {detail.vehicule?.immatriculation ?? (detail.vehiculeId ? `#${detail.vehiculeId}` : '—')}
                </p>
              </div>
            </div>

            <div>
              <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-500">
                Ordered Stops ({detail.arrets.length})
              </h3>
              <div className="divide-y divide-slate-100 rounded-lg border border-slate-200">
                {detail.arrets.length === 0 ? (
                  <p className="p-3 text-xs text-slate-500">No stops registered yet.</p>
                ) : (
                  detail.arrets.map((a) => (
                    <div key={a.id} className="flex items-center justify-between px-3 py-2 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="flex h-5 w-5 items-center justify-center rounded-full bg-slate-900 text-[11px] font-bold text-white">
                          {a.ordre}
                        </span>
                        <StatusBadge status={a.type} />
                        <span className="font-mono text-slate-600">
                          ({a.latitude.toFixed(4)}, {a.longitude.toFixed(4)})
                        </span>
                      </div>
                      <span className="text-slate-500">Planned: {formatDateTime(a.heurePrevue)}</span>
                    </div>
                  ))
                )}
              </div>
            </div>

            <div>
              <h3 className="mb-2 text-xs font-semibold uppercase tracking-wider text-slate-500">
                Grouped Orders ({detail.commandes.length})
              </h3>
              <div className="divide-y divide-slate-100 rounded-lg border border-slate-200">
                {detail.commandes.length === 0 ? (
                  <p className="p-3 text-xs text-slate-500">No orders attached.</p>
                ) : (
                  detail.commandes.map((c) => (
                    <div key={c.id} className="flex items-center justify-between px-3 py-2 text-xs">
                      <span className="font-mono font-semibold text-slate-800">
                        Order #{c.commandeId} (Coop #{c.cooperativeId})
                      </span>
                      <span className="text-slate-600">
                        {c.poidsCharge} kg · {c.volumeCharge} m³
                      </span>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>
        )}
      </Modal>

      {/* Create Route Modal */}
      <Modal open={createOpen} title="Create Pooled Route" onClose={() => setCreateOpen(false)}>
        <form onSubmit={handleCreate} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700">Reference</label>
            <input
              required
              value={form.reference}
              onChange={(e) => setForm({ ...form, reference: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Vehicle</label>
              <select
                value={form.vehiculeId}
                onChange={(e) => setForm({ ...form, vehiculeId: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {demo.vehicules.map((v) => (
                  <option key={v.id} value={v.id}>{v.immatriculation}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Departure</label>
              <input
                type="datetime-local"
                required
                value={form.dateDepart}
                onChange={(e) => setForm({ ...form, dateDepart: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Distance (km)</label>
              <input
                type="number"
                value={form.distanceTotale}
                onChange={(e) => setForm({ ...form, distanceTotale: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Estimated Cost (MAD)</label>
              <input
                type="number"
                value={form.coutTotal}
                onChange={(e) => setForm({ ...form, coutTotal: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Create Route
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
