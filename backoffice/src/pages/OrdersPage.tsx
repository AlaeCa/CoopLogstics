import React, { useEffect, useState } from 'react';
import { Check, Plus, X } from 'lucide-react';
import { ErrorBanner, Modal, PageHeader, StatusBadge, formatCurrency, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import type { Bill, Claim, ClaimDecision, CommandeStatut, CommandeSummary } from '../types/api';

type Tab = 'commandes' | 'reclamations' | 'factures';
const ORDER_STATUTS: CommandeStatut[] = ['EN_ATTENTE', 'EN_COURS', 'LIVREE', 'ECHEC', 'ANNULEE'];

export function OrdersPage() {
  const { mode, api, demo } = useBackoffice();
  const [tab, setTab] = useState<Tab>('commandes');
  const [error, setError] = useState<string | null>(null);
  const [selectedCoopId, setSelectedCoopId] = useState<number>(demo.cooperatives[0]?.id ?? 1);

  const [commandes, setCommandes] = useState<CommandeSummary[]>(demo.commandes);
  const [reclamations, setReclamations] = useState<Claim[]>(demo.reclamations);
  const [factures, setFactures] = useState<Bill[]>(demo.factures);

  const [orderModalOpen, setOrderModalOpen] = useState(false);
  const [orderForm, setOrderForm] = useState({
    cooperativeId: 1,
    adresseOrigineId: 1,
    adresseDestinationId: 2,
    livraisonSouhaitee: '2026-12-12T16:00',
    designation: 'Agrumes — Palettes',
    poids: 2400,
    volume: 9.5,
    typeProduit: 'AGROALIMENTAIRE',
    fragile: false,
    perissable: true,
  });

  const loadData = async () => {
    if (mode === 'demo') {
      setCommandes(demo.commandes);
      setReclamations(demo.reclamations);
      setFactures(demo.factures);
      setError(null);
      return;
    }
    try {
      setError(null);
      const [c, r, f] = await Promise.all([
        api.commandes.list({ cooperativeId: selectedCoopId, size: 50 }),
        api.reclamations.list({ cooperativeId: selectedCoopId, size: 50 }),
        api.factures.list({ cooperativeId: selectedCoopId, size: 50 }),
      ]);
      setCommandes(c.content);
      setReclamations(r.content);
      setFactures(f.content);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load orders data');
    }
  };

  useEffect(() => {
    loadData();
  }, [mode, selectedCoopId, demo.commandes, demo.reclamations, demo.factures]);

  const handleCreateOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (mode === 'demo') {
      const next: CommandeSummary = {
        id: Date.now(),
        reference: `CMD-2026-${Math.floor(1000 + Math.random() * 9000)}`,
        cooperativeId: Number(orderForm.cooperativeId),
        statut: 'EN_ATTENTE',
        poidsTotal: Number(orderForm.poids),
        volumeTotal: Number(orderForm.volume),
        dateCreation: new Date().toISOString(),
        livraisonSouhaitee: orderForm.livraisonSouhaitee,
      };
      demo.setCommandes((prev) => [next, ...prev]);
      setOrderModalOpen(false);
      return;
    }
    try {
      await api.commandes.create({
        cooperativeId: Number(orderForm.cooperativeId),
        adresseOrigineId: Number(orderForm.adresseOrigineId),
        adresseDestinationId: Number(orderForm.adresseDestinationId),
        livraisonSouhaitee: orderForm.livraisonSouhaitee,
        colis: [
          {
            designation: orderForm.designation,
            poids: Number(orderForm.poids),
            volume: Number(orderForm.volume),
            fragile: orderForm.fragile,
            perissable: orderForm.perissable,
            typeProduit: orderForm.typeProduit,
          },
        ],
      });
      setOrderModalOpen(false);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Create order failed');
    }
  };

  const handleOrderStatus = async (order: CommandeSummary, statut: CommandeStatut) => {
    if (mode === 'demo') {
      demo.setCommandes((prev) => prev.map((o) => (o.id === order.id ? { ...o, statut } : o)));
      return;
    }
    try {
      await api.commandes.updateStatut(order.id, order.cooperativeId, statut);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Update order status failed');
    }
  };

  const handleClaimDecision = async (claim: Claim, decision: ClaimDecision) => {
    if (mode === 'demo') {
      demo.setReclamations((prev) =>
        prev.map((c) => (c.id === claim.id ? { ...c, statut: decision } : c))
      );
      return;
    }
    try {
      await api.reclamations.decide(claim.id, decision, selectedCoopId);
      await loadData();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Claim decision failed');
    }
  };

  return (
    <div>
      <PageHeader
        title="Commandes, réclamations & factures"
        description="Commandes de transport des coopératives, réclamations et factures (order-coop-service)."
        actions={
          <button
            onClick={() => setOrderModalOpen(true)}
            className="inline-flex items-center gap-1.5 rounded-lg bg-emerald-600 px-3.5 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            <Plus className="h-4 w-4" /> New Order
          </button>
        }
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="mb-5 flex flex-wrap items-center justify-between gap-3 border-b border-slate-200 pb-3">
        <div className="flex gap-2">
          {(
            [
              ['commandes', `Orders (${commandes.length})`],
              ['reclamations', `Claims (${reclamations.length})`],
              ['factures', `Bills (${factures.length})`],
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

        <div className="flex items-center gap-2 text-sm">
          <span className="text-slate-500">Cooperative scope:</span>
          <select
            value={selectedCoopId}
            onChange={(e) => setSelectedCoopId(Number(e.target.value))}
            className="rounded-lg border border-slate-300 bg-white px-3 py-1.5 text-sm"
          >
            {demo.cooperatives.map((c) => (
              <option key={c.id} value={c.id}>
                {c.nom} (#{c.id})
              </option>
            ))}
          </select>
        </div>
      </div>

      {tab === 'commandes' && (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Reference</th>
                  <th className="px-4 py-3">Cooperative</th>
                  <th className="px-4 py-3">Cargo (kg / m³)</th>
                  <th className="px-4 py-3">Desired Delivery</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Update Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {commandes.map((o) => {
                  const coop = demo.cooperatives.find((c) => c.id === o.cooperativeId);
                  return (
                    <tr key={o.id} className="hover:bg-slate-50/70">
                      <td className="px-4 py-3 font-mono font-semibold text-slate-900">{o.reference}</td>
                      <td className="px-4 py-3 text-slate-700">{coop ? coop.nom : `Coop #${o.cooperativeId}`}</td>
                      <td className="px-4 py-3 text-slate-700">
                        {o.poidsTotal.toLocaleString()} kg · {o.volumeTotal} m³
                      </td>
                      <td className="px-4 py-3 text-slate-600">{formatDateTime(o.livraisonSouhaitee)}</td>
                      <td className="px-4 py-3">
                        <StatusBadge status={o.statut} />
                      </td>
                      <td className="px-4 py-3 text-right">
                        <select
                          value={o.statut}
                          onChange={(e) => handleOrderStatus(o, e.target.value as CommandeStatut)}
                          className="rounded-md border border-slate-300 bg-white px-2 py-1 text-xs"
                        >
                          {ORDER_STATUTS.map((s) => (
                            <option key={s} value={s}>{s}</option>
                          ))}
                        </select>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'reclamations' && (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Claim #</th>
                  <th className="px-4 py-3">Order</th>
                  <th className="px-4 py-3">Type</th>
                  <th className="px-4 py-3">Description</th>
                  <th className="px-4 py-3">Status</th>
                  <th className="px-4 py-3 text-right">Decision</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {reclamations.map((r) => (
                  <tr key={r.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">#{r.id}</td>
                    <td className="px-4 py-3 font-mono text-xs text-slate-700">CMD #{r.commandeId}</td>
                    <td className="px-4 py-3 text-slate-700">{r.type}</td>
                    <td className="px-4 py-3 max-w-md text-slate-600">{r.description}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={r.statut} />
                    </td>
                    <td className="px-4 py-3 text-right">
                      {r.statut === 'OUVERTE' ? (
                        <div className="inline-flex gap-1.5">
                          <button
                            onClick={() => handleClaimDecision(r, 'RESOLUE')}
                            className="inline-flex items-center gap-1 rounded-md bg-emerald-50 px-2.5 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-100"
                          >
                            <Check className="h-3.5 w-3.5" /> Resolve
                          </button>
                          <button
                            onClick={() => handleClaimDecision(r, 'REJETEE')}
                            className="inline-flex items-center gap-1 rounded-md bg-rose-50 px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-100"
                          >
                            <X className="h-3.5 w-3.5" /> Reject
                          </button>
                        </div>
                      ) : (
                        <span className="text-xs text-slate-400">Closed</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {tab === 'factures' && (
        <div className="overflow-hidden rounded-xl border border-slate-200 bg-white shadow-xs">
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 bg-slate-50 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-4 py-3">Invoice #</th>
                  <th className="px-4 py-3">Order</th>
                  <th className="px-4 py-3">Amount</th>
                  <th className="px-4 py-3">Issued</th>
                  <th className="px-4 py-3">Payment Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {factures.map((f) => (
                  <tr key={f.id} className="hover:bg-slate-50/70">
                    <td className="px-4 py-3 font-mono font-semibold text-slate-900">{f.numero}</td>
                    <td className="px-4 py-3 font-mono text-xs text-slate-700">CMD #{f.commandeId}</td>
                    <td className="px-4 py-3 font-semibold text-slate-900">
                      {formatCurrency(f.montantTotal, f.devise)}
                    </td>
                    <td className="px-4 py-3 text-slate-600">{formatDateTime(f.dateEmission)}</td>
                    <td className="px-4 py-3">
                      <StatusBadge status={f.statutPaiement} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Create Order Modal */}
      <Modal open={orderModalOpen} title="Create Cooperative Order" onClose={() => setOrderModalOpen(false)}>
        <form onSubmit={handleCreateOrder} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-slate-700">Cooperative</label>
            <select
              value={orderForm.cooperativeId}
              onChange={(e) => setOrderForm({ ...orderForm, cooperativeId: Number(e.target.value) })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            >
              {demo.cooperatives.map((c) => (
                <option key={c.id} value={c.id}>{c.nom}</option>
              ))}
            </select>
          </div>
          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Origin Hub</label>
              <select
                value={orderForm.adresseOrigineId}
                onChange={(e) => setOrderForm({ ...orderForm, adresseOrigineId: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {demo.adresses.map((a) => (
                  <option key={a.id} value={a.id}>{a.libelle} ({a.ville})</option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Destination Hub</label>
              <select
                value={orderForm.adresseDestinationId}
                onChange={(e) => setOrderForm({ ...orderForm, adresseDestinationId: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              >
                {demo.adresses.map((a) => (
                  <option key={a.id} value={a.id}>{a.libelle} ({a.ville})</option>
                ))}
              </select>
            </div>
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-700">Parcel Designation</label>
            <input
              required
              value={orderForm.designation}
              onChange={(e) => setOrderForm({ ...orderForm, designation: e.target.value })}
              className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="grid grid-cols-3 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-700">Weight (kg)</label>
              <input
                type="number"
                required
                min={1}
                value={orderForm.poids}
                onChange={(e) => setOrderForm({ ...orderForm, poids: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Volume (m³)</label>
              <input
                type="number"
                required
                min={0}
                step="0.1"
                value={orderForm.volume}
                onChange={(e) => setOrderForm({ ...orderForm, volume: Number(e.target.value) })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-700">Desired Delivery</label>
              <input
                type="datetime-local"
                required
                value={orderForm.livraisonSouhaitee}
                onChange={(e) => setOrderForm({ ...orderForm, livraisonSouhaitee: e.target.value })}
                className="mt-1 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
              />
            </div>
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setOrderModalOpen(false)} className="rounded-lg border border-slate-300 px-4 py-2 text-sm">
              Cancel
            </button>
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Create Order
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
