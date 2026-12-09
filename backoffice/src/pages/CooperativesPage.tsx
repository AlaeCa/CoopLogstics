import React, { useEffect, useState } from 'react';
import { MapPin, Plus } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { AdresseRequest, AdresseResponse, CooperativeRequest, CooperativeResponse } from '../types/api';

export function CooperativesPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [coops, setCoops] = useState<CooperativeResponse[]>(demo.cooperatives);
  const [adresses, setAdresses] = useState<AdresseResponse[]>(demo.adresses);

  const [coopModalOpen, setCoopModalOpen] = useState(false);
  const [coopForm, setCoopForm] = useState<CooperativeRequest>({
    nom: '',
    ice: '',
    adresseSiege: '',
    ville: '',
    telephone: '',
    statut: 'ACTIVE',
  });

  const [addrModalOpen, setAddrModalOpen] = useState(false);
  const [addrForm, setAddrForm] = useState<AdresseRequest>({
    libelle: '',
    ville: '',
    latitude: 33.5731,
    longitude: -7.5898,
    contact: '',
  });

  const loadData = async () => {
    if (mode === 'demo') {
      setCoops(demo.cooperatives);
      setAdresses(demo.adresses);
      setError(null);
      return;
    }
    try {
      setError(null);
      const [c, a] = await Promise.all([
        api.cooperatives.list({ size: 50 }),
        api.adresses.list({ size: 50 }),
      ]);
      setCoops(c.content);
      setAdresses(a.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load cooperatives & addresses');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, demo.cooperatives, demo.adresses]);

  const handleCreateCoop = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      demo.setCooperatives((prev) => [{ id: Date.now(), ...coopForm }, ...prev]);
      setCoopModalOpen(false);
      return;
    }
    try {
      await api.cooperatives.create(coopForm);
      setCoopModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create cooperative failed');
    }
  };

  const handleCreateAddr = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      demo.setAdresses((prev) => [{ id: Date.now(), ...addrForm }, ...prev]);
      setAddrModalOpen(false);
      return;
    }
    try {
      await api.adresses.create(addrForm);
      setAddrModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create address failed');
    }
  };

  return (
    <div>
      <PageHeader
        title="Coopératives & adresses"
        description="Coopératives membres et adresses de collecte / livraison (order-coop-service)."
        actions={
          <>
            <button
              onClick={() => setAddrModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              <MapPin className="h-4 w-4" /> Add Address
            </button>
            <button
              onClick={() => setCoopModalOpen(true)}
              className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
            >
              <Plus className="h-4 w-4" /> Add Cooperative
            </button>
          </>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="space-y-6">
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="border-b border-slate-100 px-5 py-3.5">
            <h2 className="text-sm font-semibold text-slate-900">Member Cooperatives ({coops.length})</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Name</th>
                  <th className="px-4 py-3">ICE</th>
                  <th className="px-4 py-3">City</th>
                  <th className="px-4 py-3">Headquarters</th>
                  <th className="px-4 py-3">Phone</th>
                  <th className="px-4 py-3">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {coops.map((c) => (
                  <tr key={c.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-medium text-slate-900">{c.nom}</td>
                    <td className="px-4 py-3 font-mono text-xs text-slate-600">{c.ice}</td>
                    <td className="px-4 py-3 text-slate-700">{c.ville}</td>
                    <td className="px-4 py-3 text-slate-600">{c.adresseSiege}</td>
                    <td className="px-4 py-3 text-slate-600">{c.telephone}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={c.statut} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="border-b border-slate-100 px-5 py-3.5">
            <h2 className="text-sm font-semibold text-slate-900">Logistics Addresses & Hubs ({adresses.length})</h2>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Label</th>
                  <th className="px-4 py-3">City</th>
                  <th className="px-4 py-3">Coordinates</th>
                  <th className="px-4 py-3">Contact</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {adresses.map((a) => (
                  <tr key={a.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-medium text-slate-900">{a.libelle}</td>
                    <td className="px-4 py-3 text-slate-700">{a.ville}</td>
                    <td className="px-4 py-3 font-mono text-xs text-slate-600">
                      {a.latitude.toFixed(4)}, {a.longitude.toFixed(4)}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{a.contact}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>

      {/* Add Cooperative Modal */}
      <Modal open={coopModalOpen} title="Register Cooperative" onClose={() => setCoopModalOpen(false)}>
        <form onSubmit={handleCreateCoop} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Name</label>
              <input
                required
                value={coopForm.nom}
                onChange={(e) => setCoopForm({ ...coopForm, nom: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">ICE</label>
              <input
                required
                value={coopForm.ice}
                onChange={(e) => setCoopForm({ ...coopForm, ice: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Headquarters Address</label>
            <input
              required
              value={coopForm.adresseSiege}
              onChange={(e) => setCoopForm({ ...coopForm, adresseSiege: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">City</label>
              <input
                required
                value={coopForm.ville}
                onChange={(e) => setCoopForm({ ...coopForm, ville: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Phone</label>
              <input
                required
                value={coopForm.telephone}
                onChange={(e) => setCoopForm({ ...coopForm, telephone: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Status</label>
              <select
                value={coopForm.statut}
                onChange={(e) => setCoopForm({ ...coopForm, statut: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                <option value="ACTIVE">ACTIVE</option>
                <option value="SUSPENDUE">SUSPENDUE</option>
              </select>
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setCoopModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Create Cooperative
            </button>
          </div>
        </form>
      </Modal>

      {/* Add Address Modal */}
      <Modal open={addrModalOpen} title="Add Logistics Address" onClose={() => setAddrModalOpen(false)}>
        <form onSubmit={handleCreateAddr} className="space-y-4">
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Label</label>
              <input
                required
                value={addrForm.libelle}
                onChange={(e) => setAddrForm({ ...addrForm, libelle: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">City</label>
              <input
                required
                value={addrForm.ville}
                onChange={(e) => setAddrForm({ ...addrForm, ville: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Latitude</label>
              <input
                type="number"
                step="0.0001"
                required
                value={addrForm.latitude}
                onChange={(e) => setAddrForm({ ...addrForm, latitude: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Longitude</label>
              <input
                type="number"
                step="0.0001"
                required
                value={addrForm.longitude}
                onChange={(e) => setAddrForm({ ...addrForm, longitude: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Contact</label>
            <input
              required
              value={addrForm.contact}
              onChange={(e) => setAddrForm({ ...addrForm, contact: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setAddrModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Save Address
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
