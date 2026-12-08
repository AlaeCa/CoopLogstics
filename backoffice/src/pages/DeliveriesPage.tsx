import React, { useEffect, useState } from 'react';
import { Plus } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { DeliveryDTO, StatutLivraison } from '../types/api';

const DELIVERY_STATUTS: StatutLivraison[] = ['EN_ATTENTE', 'EN_COURS', 'LIVREE', 'ECHEC'];

export function DeliveriesPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [deliveries, setDeliveries] = useState<DeliveryDTO[]>(demo.deliveries);
  const [filterStatut, setFilterStatut] = useState<string>('');

  const [createOpen, setCreateOpen] = useState(false);
  const [commandeId, setCommandeId] = useState(103);
  const [tourneeId, setTourneeId] = useState(2);

  const loadData = async () => {
    if (mode === 'demo') {
      setDeliveries(demo.deliveries);
      setError(null);
      return;
    }
    try {
      setError(null);
      const res = await api.deliveries.list(
        filterStatut ? { statut: filterStatut as StatutLivraison } : undefined
      );
      setDeliveries(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load deliveries');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, filterStatut, demo.deliveries]);

  const handleStatusChange = async (id: number, statut: StatutLivraison) => {
    if (mode === 'demo') {
      const now = new Date().toISOString();
      demo.setDeliveries((prev) =>
        prev.map((d) =>
          d.id === id
            ? {
                ...d,
                statut,
                dateMaj: now,
                dateLivraison: statut === 'LIVREE' ? now : d.dateLivraison,
              }
            : d
        )
      );
      return;
    }
    try {
      await api.deliveries.updateStatus(id, statut);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Update delivery status failed');
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      const now = new Date().toISOString();
      demo.setDeliveries((prev) => [
        {
          id: Date.now(),
          commandeId: String(commandeId),
          tourneeId: String(tourneeId),
          statut: 'EN_ATTENTE',
          dateLivraison: null,
          dateCreation: now,
          dateMaj: now,
        },
        ...prev,
      ]);
      setCreateOpen(false);
      return;
    }
    try {
      await api.deliveries.create({ commandeId, tourneeId });
      setCreateOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create delivery failed');
    }
  };

  const visible = filterStatut
    ? deliveries.filter((d) => d.statut === filterStatut)
    : deliveries;

  return (
    <div>
      <PageHeader
        title="Delivery Execution & Tracking"
        description="Monitor and update last-mile delivery statuses (delivery-service)."
        actions={
          <>
            <select
              value={filterStatut}
              onChange={(e) => setFilterStatut(e.target.value)}
              className="rounded-lg border border-slate-300 bg-white px-3 py-2 text-sm"
            >
              <option value="">All Statuses</option>
              {DELIVERY_STATUTS.map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
            <button
              onClick={() => setCreateOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
            >
              <Plus className="h-4 w-4" /> Dispatch Delivery
            </button>
          </>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-4 py-3">Delivery #</th>
                <th className="px-4 py-3">Order ID</th>
                <th className="px-4 py-3">Route ID</th>
                <th className="px-4 py-3">Delivered At</th>
                <th className="px-4 py-3">Last Update</th>
                <th className="px-4 py-3">Status</th>
                <th className="px-4 py-3 text-right">Update</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {visible.map((d) => (
                <tr key={d.id} className="hover:bg-slate-50/70">
                  <td className="px-4 py-3 font-mono font-semibold text-slate-900">#{d.id}</td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-700">CMD #{d.commandeId}</td>
                  <td className="px-4 py-3 font-mono text-xs text-slate-700">Route #{d.tourneeId}</td>
                  <td className="px-4 py-3 text-slate-600">{formatDateTime(d.dateLivraison)}</td>
                  <td className="px-4 py-3 text-slate-500">{formatDateTime(d.dateMaj)}</td>
                  <td className="px-4 py-3"><StatusBadge status={d.statut} /></td>
                  <td className="px-4 py-3 text-right">
                    <select
                      value={d.statut}
                      onChange={(e) => handleStatusChange(d.id, e.target.value as StatutLivraison)}
                      className="rounded-md border border-slate-300 bg-white px-2 py-1 text-xs"
                    >
                      {DELIVERY_STATUTS.map((s) => (
                        <option key={s} value={s}>{s}</option>
                      ))}
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <Modal open={createOpen} title="Dispatch New Delivery" onClose={() => setCreateOpen(false)}>
        <form onSubmit={handleCreate} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Order ID</label>
              <input
                type="number"
                min={1}
                required
                value={commandeId}
                onChange={(e) => setCommandeId(Number(e.target.value))}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Route ID</label>
              <input
                type="number"
                min={1}
                required
                value={tourneeId}
                onChange={(e) => setTourneeId(Number(e.target.value))}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCreateOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Create Delivery
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
