import React, { useEffect, useState } from 'react';
import { CalendarPlus, Plus, Trash2 } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type {
  ChauffeurRequestDTO,
  ChauffeurResponseDTO,
  DisponibiliteRequestDTO,
  DisponibiliteResponseDTO,
  StatutChauffeur,
  StatutDisponibilite,
} from '../types/api';

const DRIVER_STATUTS: StatutChauffeur[] = ['ACTIF', 'INACTIF', 'SUSPENDU'];
const DISPO_STATUTS: StatutDisponibilite[] = ['DISPONIBLE', 'INDISPONIBLE', 'EN_CONGE'];

export function DriversPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [chauffeurs, setChauffeurs] = useState<ChauffeurResponseDTO[]>(demo.chauffeurs);
  const [disponibilites, setDisponibilites] = useState<DisponibiliteResponseDTO[]>(demo.disponibilites);

  const [driverModalOpen, setDriverModalOpen] = useState(false);
  const [driverForm, setDriverForm] = useState<ChauffeurRequestDTO>({
    keycloakId: '',
    nom: '',
    telephone: '',
    numeroPermis: '',
    statut: 'ACTIF',
  });

  const [dispoModalOpen, setDispoModalOpen] = useState(false);
  const [dispoForm, setDispoForm] = useState<DisponibiliteRequestDTO>({
    chauffeurId: 1,
    dateDebut: '2026-12-10T08:00',
    dateFin: '2026-12-14T18:00',
    statut: 'DISPONIBLE',
  });

  const loadData = async () => {
    if (mode === 'demo') {
      setChauffeurs(demo.chauffeurs);
      setDisponibilites(demo.disponibilites);
      setError(null);
      return;
    }
    try {
      setError(null);
      const [c, d] = await Promise.all([
        api.chauffeurs.list({ size: 50 }),
        api.disponibilites.list({ size: 50 }),
      ]);
      setChauffeurs(c.content);
      setDisponibilites(d.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load drivers');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, demo.chauffeurs, demo.disponibilites]);

  const handleCreateDriver = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      demo.setChauffeurs((prev) => [{ id: Date.now(), ...driverForm }, ...prev]);
      setDriverModalOpen(false);
      return;
    }
    try {
      await api.chauffeurs.create(driverForm);
      setDriverModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create driver');
    }
  };

  const handleDeleteDriver = async (id: number) => {
    if (mode === 'demo') {
      demo.setChauffeurs((prev) => prev.filter((c) => c.id !== id));
      return;
    }
    try {
      await api.chauffeurs.remove(id);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to delete driver');
    }
  };

  const handleCreateDispo = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      demo.setDisponibilites((prev) => [{ id: Date.now(), ...dispoForm }, ...prev]);
      setDispoModalOpen(false);
      return;
    }
    try {
      await api.disponibilites.create(dispoForm);
      setDispoModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to create availability');
    }
  };

  return (
    <div>
      <PageHeader
        title="Chauffeurs & disponibilités"
        description="Profils chauffeurs, rattachement Keycloak et créneaux de disponibilité (chauffeur-service)."
        actions={
          <>
            <button
              onClick={() => setDispoModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <CalendarPlus className="h-4 w-4" /> Add Availability
            </button>
            <button
              onClick={() => setDriverModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
            >
              <Plus className="h-4 w-4" /> Add Driver
            </button>
          </>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="lg:col-span-2 overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="border-b border-slate-100 px-5 py-3.5">
            <h2 className="text-sm font-semibold text-slate-900">Drivers ({chauffeurs.length})</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">License</th>
                  <th className="px-4 py-3">Phone</th>
                  <th className="px-4 py-3">Keycloak ID</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {chauffeurs.map((c) => (
                  <tr key={c.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-medium text-slate-900">{c.nom}</td>
                    <td className="px-4 py-3 font-mono text-xs text-slate-700">{c.numeroPermis}</td>
                    <td className="px-4 py-3 text-slate-600">{c.telephone}</td>
                    <td className="px-4 py-3 font-mono text-xs text-slate-500">{c.keycloakId}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={c.statut} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => handleDeleteDriver(c.id)}
                        className="rounded-md p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="border-b border-slate-100 px-5 py-3.5">
            <h2 className="text-sm font-semibold text-slate-900">Availability Windows</h2>
          </div>
          <div className="divide-y divide-slate-100 p-4">
            {disponibilites.map((d) => {
              const drv = chauffeurs.find((c) => c.id === d.chauffeurId);
              return (
                <div key={d.id} className="py-3 first:pt-0 last:pb-0">
                  <div className="flex items-center justify-between gap-2">
                    <p className="text-sm font-medium text-slate-900">
                      {drv ? drv.nom : `Driver #${d.chauffeurId}`}
                    </p>
                    <StatusBadge status={d.statut} />
                  </div>
                  <p className="mt-1 text-xs text-slate-500">
                    {formatDateTime(d.dateDebut)} → {formatDateTime(d.dateFin)}
                  </p>
                </div>
              );
            })}
          </div>
        </div>
      </div>

      {/* Add Driver Modal */}
      <Modal open={driverModalOpen} title="Add New Driver" onClose={() => setDriverModalOpen(false)}>
        <form onSubmit={handleCreateDriver} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700">Full Name</label>
            <input
              required
              value={driverForm.nom}
              onChange={(e) => setDriverForm({ ...driverForm, nom: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Phone</label>
              <input
                required
                value={driverForm.telephone}
                onChange={(e) => setDriverForm({ ...driverForm, telephone: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">License Number</label>
              <input
                required
                value={driverForm.numeroPermis}
                onChange={(e) => setDriverForm({ ...driverForm, numeroPermis: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Keycloak ID</label>
              <input
                required
                value={driverForm.keycloakId}
                onChange={(e) => setDriverForm({ ...driverForm, keycloakId: e.target.value })}
                placeholder="kc-drv-004"
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Status</label>
              <select
                value={driverForm.statut}
                onChange={(e) => setDriverForm({ ...driverForm, statut: e.target.value as StatutChauffeur })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {DRIVER_STATUTS.map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setDriverModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Create Driver
            </button>
          </div>
        </form>
      </Modal>

      {/* Add Availability Modal */}
      <Modal open={dispoModalOpen} title="Add Availability Window" onClose={() => setDispoModalOpen(false)}>
        <form onSubmit={handleCreateDispo} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Driver</label>
              <select
                value={dispoForm.chauffeurId}
                onChange={(e) => setDispoForm({ ...dispoForm, chauffeurId: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {chauffeurs.map((c) => (
                  <option key={c.id} value={c.id}>{c.nom}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Status</label>
              <select
                value={dispoForm.statut}
                onChange={(e) => setDispoForm({ ...dispoForm, statut: e.target.value as StatutDisponibilite })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {DISPO_STATUTS.map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Start</label>
              <input
                type="datetime-local"
                required
                value={dispoForm.dateDebut}
                onChange={(e) => setDispoForm({ ...dispoForm, dateDebut: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">End</label>
              <input
                type="datetime-local"
                required
                value={dispoForm.dateFin}
                onChange={(e) => setDispoForm({ ...dispoForm, dateFin: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setDispoModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Save Window
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
