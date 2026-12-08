import React, { useEffect, useState } from 'react';
import { Calendar, Plus, Trash2, Wrench } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type {
  AffectationStatut,
  AffectationVehiculeRequestDTO,
  AffectationVehiculeResponseDTO,
  MaintenanceRequestDTO,
  MaintenanceResponseDTO,
  MaintenanceStatut,
  MaintenanceType,
  VehiculeRequestDTO,
  VehiculeResponseDTO,
  VehiculeStatut,
  VehiculeType,
} from '../types/api';

type Tab = 'vehicules' | 'affectations' | 'maintenances';

const VEHICULE_TYPES: VehiculeType[] = ['FOURGON', 'CAMION', 'CAMIONNETTE', 'POIDS_LOURD', 'FRIGORIFIQUE'];
const VEHICULE_STATUTS: VehiculeStatut[] = ['DISPONIBLE', 'EN_COURSE', 'EN_MAINTENANCE', 'HORS_SERVICE'];
const AFFECTATION_STATUTS: AffectationStatut[] = ['PLANIFIEE', 'ACTIVE', 'TERMINEE', 'ANNULEE'];
const MAINTENANCE_TYPES: MaintenanceType[] = [
  'PREVENTIVE',
  'CURATIVE',
  'VIDANGE',
  'PNEUMATIQUE',
  'CONTROLE_TECHNIQUE',
  'AUTRE',
];
const MAINTENANCE_STATUTS: MaintenanceStatut[] = ['PLANIFIEE', 'EN_COURS', 'TERMINEE', 'ANNULEE'];

export function FleetPage() {
  const { mode, api, demo } = useBackoffice();
  const [tab, setTab] = useState<Tab>('vehicules');
  const [error, setError] = useState<string | null>(null);

  const [vehicules, setVehicules] = useState<VehiculeResponseDTO[]>(demo.vehicules);
  const [affectations, setAffectations] = useState<AffectationVehiculeResponseDTO[]>(demo.affectations);
  const [maintenances, setMaintenances] = useState<MaintenanceResponseDTO[]>(demo.maintenances);
  const [filterStatut, setFilterStatut] = useState<string>('');

  // Modal state
  const [vehiculeModalOpen, setVehiculeModalOpen] = useState(false);
  const [vehiculeForm, setVehiculeForm] = useState<VehiculeRequestDTO>({
    immatriculation: '',
    type: 'CAMION',
    capaciteKg: 10000,
    capaciteM3: 35,
    statut: 'DISPONIBLE',
    consommation: 24,
  });

  const [affModalOpen, setAffModalOpen] = useState(false);
  const [affForm, setAffForm] = useState<AffectationVehiculeRequestDTO>({
    vehiculeId: 1,
    chauffeurId: 1,
    dateDebut: '2026-12-10T08:00',
    dateFin: '2026-12-11T18:00',
    statut: 'PLANIFIEE',
  });

  const [maintModalOpen, setMaintModalOpen] = useState(false);
  const [maintForm, setMaintForm] = useState<MaintenanceRequestDTO>({
    vehiculeId: 1,
    type: 'PREVENTIVE',
    dateDebut: '2026-12-12T09:00',
    dateFin: '2026-12-12T17:00',
    statut: 'PLANIFIEE',
  });

  const loadData = async () => {
    if (mode === 'demo') {
      setVehicules(demo.vehicules);
      setAffectations(demo.affectations);
      setMaintenances(demo.maintenances);
      setError(null);
      return;
    }
    try {
      setError(null);
      const [v, a, m] = await Promise.all([
        api.vehicules.list({ size: 50 }),
        api.affectations.list({ size: 50 }),
        api.maintenances.list({ size: 50 }),
      ]);
      setVehicules(v.content);
      setAffectations(a.content);
      setMaintenances(m.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load fleet data');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, demo.vehicules, demo.affectations, demo.maintenances]);

  const handleCreateVehicule = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      const next: VehiculeResponseDTO = { id: Date.now(), ...vehiculeForm };
      demo.setVehicules((prev) => [next, ...prev]);
      setVehiculeModalOpen(false);
      return;
    }
    try {
      await api.vehicules.create(vehiculeForm);
      setVehiculeModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create vehicle failed');
    }
  };

  const handleDeleteVehicule = async (id: number) => {
    if (mode === 'demo') {
      demo.setVehicules((prev) => prev.filter((v) => v.id !== id));
      return;
    }
    try {
      await api.vehicules.remove(id);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Delete vehicle failed');
    }
  };

  const handleCreateAffectation = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      const veh = demo.vehicules.find((v) => v.id === Number(affForm.vehiculeId));
      const ch = demo.chauffeurs.find((c) => c.id === Number(affForm.chauffeurId));
      const next: AffectationVehiculeResponseDTO = {
        id: Date.now(),
        vehiculeId: Number(affForm.vehiculeId),
        vehiculeImmatriculation: veh?.immatriculation ?? `#${affForm.vehiculeId}`,
        chauffeurId: affForm.chauffeurId ? Number(affForm.chauffeurId) : null,
        chauffeur: ch ?? null,
        dateDebut: affForm.dateDebut,
        dateFin: affForm.dateFin ?? null,
        statut: affForm.statut,
      };
      demo.setAffectations((prev) => [next, ...prev]);
      setAffModalOpen(false);
      return;
    }
    try {
      await api.affectations.create(affForm);
      setAffModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create assignment failed');
    }
  };

  const handleCreateMaintenance = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      const veh = demo.vehicules.find((v) => v.id === Number(maintForm.vehiculeId));
      const next: MaintenanceResponseDTO = {
        id: Date.now(),
        vehiculeId: Number(maintForm.vehiculeId),
        vehiculeImmatriculation: veh?.immatriculation ?? `#${maintForm.vehiculeId}`,
        type: maintForm.type,
        dateDebut: maintForm.dateDebut,
        dateFin: maintForm.dateFin ?? null,
        statut: maintForm.statut,
      };
      demo.setMaintenances((prev) => [next, ...prev]);
      setMaintModalOpen(false);
      return;
    }
    try {
      await api.maintenances.create(maintForm);
      setMaintModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create maintenance failed');
    }
  };

  const filteredVehicules = filterStatut
    ? vehicules.filter((v) => v.statut === filterStatut)
    : vehicules;

  return (
    <div>
      <PageHeader
        title="Fleet & Maintenance"
        description="Manage vehicles, driver-vehicle assignments, and maintenance windows (vehicule service)."
        actions={
          <>
            {tab === 'vehicules' && (
              <button
                onClick={() => setVehiculeModalOpen(true)}
                className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
              >
                <Plus className="h-4 w-4" /> Add Vehicle
              </button>
            )}
            {tab === 'affectations' && (
              <button
                onClick={() => setAffModalOpen(true)}
                className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
              >
                <Calendar className="h-4 w-4" /> New Assignment
              </button>
            )}
            {tab === 'maintenances' && (
              <button
                onClick={() => setMaintModalOpen(true)}
                className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
              >
                <Wrench className="h-4 w-4" /> Schedule Maintenance
              </button>
            )}
          </>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      {/* Tabs */}
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-3">
        <div className="flex gap-2">
          {(
            [
              ['vehicules', `Vehicles (${vehicules.length})`],
              ['affectations', `Assignments (${affectations.length})`],
              ['maintenances', `Maintenances (${maintenances.length})`],
            ] as const
          ).map(([key, label]) => (
            <button
              key={key}
              onClick={() => setTab(key)}
              className={`rounded-lg px-3.5 py-1.5 text-sm font-medium transition-colors ${
                tab === key ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              {label}
            </button>
          ))}
        </div>

        {tab === 'vehicules' && (
          <select
            value={filterStatut}
            onChange={(e) => setFilterStatut(e.target.value)}
            className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm"
          >
            <option value="">All Statuses</option>
            {VEHICULE_STATUTS.map((s) => (
              <option key={s} value={s}>
                {s}
              </option>
            ))}
          </select>
        )}
      </div>

      {tab === 'vehicules' && (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Plate</th>
                  <th className="px-4 py-3">Type</th>
                  <th className="px-4 py-3">Capacity (kg / m³)</th>
                  <th className="px-4 py-3">Consumption</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {filteredVehicules.map((v) => (
                  <tr key={v.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">{v.immatriculation}</td>
                    <td className="px-4 py-3 text-slate-700">{v.type}</td>
                    <td className="px-4 py-3 text-slate-700">
                      {v.capaciteKg.toLocaleString()} kg · {v.capaciteM3} m³
                    </td>
                    <td className="px-4 py-3 text-slate-700">{v.consommation} L/100km</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={v.statut} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      <button
                        onClick={() => handleDeleteVehicule(v.id)}
                        className="rounded-md p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                        title="Delete vehicle"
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
      )}

      {tab === 'affectations' && (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Vehicle</th>
                  <th className="px-4 py-3">Driver</th>
                  <th className="px-4 py-3">Start</th>
                  <th className="px-4 py-3">End</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {affectations.map((a) => (
                  <tr key={a.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">{a.vehiculeImmatriculation}</td>
                    <td className="px-4 py-3 text-slate-700">
                      {a.chauffeur ? a.chauffeur.nom : a.chauffeurId ? `Driver #${a.chauffeurId}` : 'Unassigned'}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{formatDateTime(a.dateDebut)}</td>
                    <td className="px-4 py-3 text-slate-600">{formatDateTime(a.dateFin)}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={a.statut} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'maintenances' && (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Vehicle</th>
                  <th className="px-4 py-3">Type</th>
                  <th className="px-4 py-3">Start</th>
                  <th className="px-4 py-3">End</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {maintenances.map((m) => (
                  <tr key={m.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">{m.vehiculeImmatriculation}</td>
                    <td className="px-4 py-3 text-slate-700">{m.type}</td>
                    <td className="px-4 py-3 text-slate-600">{formatDateTime(m.dateDebut)}</td>
                    <td className="px-4 py-3 text-slate-600">{formatDateTime(m.dateFin)}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={m.statut} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Add Vehicle Modal */}
      <Modal open={vehiculeModalOpen} title="Add New Vehicle" onClose={() => setVehiculeModalOpen(false)}>
        <form onSubmit={handleCreateVehicule} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700">Registration Plate (Immatriculation)</label>
            <input
              required
              value={vehiculeForm.immatriculation}
              onChange={(e) => setVehiculeForm({ ...vehiculeForm, immatriculation: e.target.value })}
              placeholder="e.g. 55123-A-40"
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Type</label>
              <select
                value={vehiculeForm.type}
                onChange={(e) => setVehiculeForm({ ...vehiculeForm, type: e.target.value as VehiculeType })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {VEHICULE_TYPES.map((t) => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Status</label>
              <select
                value={vehiculeForm.statut}
                onChange={(e) => setVehiculeForm({ ...vehiculeForm, statut: e.target.value as VehiculeStatut })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {VEHICULE_STATUTS.map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Capacity (kg)</label>
              <input
                type="number"
                required
                min={0}
                value={vehiculeForm.capaciteKg}
                onChange={(e) => setVehiculeForm({ ...vehiculeForm, capaciteKg: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Capacity (m³)</label>
              <input
                type="number"
                required
                min={0}
                value={vehiculeForm.capaciteM3}
                onChange={(e) => setVehiculeForm({ ...vehiculeForm, capaciteM3: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">L / 100km</label>
              <input
                type="number"
                required
                min={0}
                step="0.1"
                value={vehiculeForm.consommation}
                onChange={(e) => setVehiculeForm({ ...vehiculeForm, consommation: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setVehiculeModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Create Vehicle
            </button>
          </div>
        </form>
      </Modal>

      {/* Add Assignment Modal */}
      <Modal open={affModalOpen} title="New Vehicle-Driver Assignment" onClose={() => setAffModalOpen(false)}>
        <form onSubmit={handleCreateAffectation} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Vehicle</label>
              <select
                value={affForm.vehiculeId}
                onChange={(e) => setAffForm({ ...affForm, vehiculeId: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {vehicules.map((v) => (
                  <option key={v.id} value={v.id}>{v.immatriculation} ({v.type})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Driver ID</label>
              <input
                type="number"
                value={affForm.chauffeurId ?? ''}
                onChange={(e) => setAffForm({ ...affForm, chauffeurId: e.target.value ? Number(e.target.value) : null })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Start</label>
              <input
                type="datetime-local"
                required
                value={affForm.dateDebut}
                onChange={(e) => setAffForm({ ...affForm, dateDebut: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">End</label>
              <input
                type="datetime-local"
                value={affForm.dateFin ?? ''}
                onChange={(e) => setAffForm({ ...affForm, dateFin: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Status</label>
            <select
              value={affForm.statut}
              onChange={(e) => setAffForm({ ...affForm, statut: e.target.value as AffectationStatut })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {AFFECTATION_STATUTS.map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setAffModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Assign
            </button>
          </div>
        </form>
      </Modal>

      {/* Add Maintenance Modal */}
      <Modal open={maintModalOpen} title="Schedule Maintenance" onClose={() => setMaintModalOpen(false)}>
        <form onSubmit={handleCreateMaintenance} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Vehicle</label>
              <select
                value={maintForm.vehiculeId}
                onChange={(e) => setMaintForm({ ...maintForm, vehiculeId: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {vehicules.map((v) => (
                  <option key={v.id} value={v.id}>{v.immatriculation}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Type</label>
              <select
                value={maintForm.type}
                onChange={(e) => setMaintForm({ ...maintForm, type: e.target.value as MaintenanceType })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {MAINTENANCE_TYPES.map((t) => (
                  <option key={t} value={t}>{t}</option>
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
                value={maintForm.dateDebut}
                onChange={(e) => setMaintForm({ ...maintForm, dateDebut: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">End</label>
              <input
                type="datetime-local"
                value={maintForm.dateFin ?? ''}
                onChange={(e) => setMaintForm({ ...maintForm, dateFin: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Status</label>
            <select
              value={maintForm.statut}
              onChange={(e) => setMaintForm({ ...maintForm, statut: e.target.value as MaintenanceStatut })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {MAINTENANCE_STATUTS.map((s) => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setMaintModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Schedule
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
