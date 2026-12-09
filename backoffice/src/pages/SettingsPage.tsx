import React, { useState } from 'react';
import { CheckCircle2, LogIn, LogOut, Server, ShieldCheck, UserRound } from 'lucide-react';
import { PageHeader, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';
import { PAGE_ACCESS, ROLE_LABELS } from '../auth/permissions';
import { keycloakBaseUrl } from '../auth/oidc';

const MICROSERVICES = [
  { name: 'order-coop-service', routes: '/api/cooperatives, /api/adresses, /api/commandes, /api/reclamations, /api/factures', page: '/orders' },
  { name: 'chauffeur-service', routes: '/api/chauffeurs, /api/disponibilites', page: '/drivers' },
  { name: 'vehicule', routes: '/api/vehicules, /api/affectations, /api/maintenances', page: '/fleet' },
  { name: 'tournee', routes: '/api/tournees, /api/validations-mutualisation', page: '/routes' },
  { name: 'simulation-service', routes: '/api/simulations', page: '/simulations' },
  { name: 'cost-allocation', routes: '/api/repartitions-cout', page: '/cost-allocation' },
  { name: 'delivery-service', routes: '/deliveries', page: '/deliveries' },
];

export function SettingsPage() {
  const { mode, setMode, gatewayUrl, setGatewayUrl, auth } = useBackoffice();
  const [urlInput, setUrlInput] = useState(gatewayUrl);
  const [saved, setSaved] = useState(false);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    setGatewayUrl(urlInput.trim());
    setSaved(true);
    setTimeout(() => setSaved(false), 2500);
  };

  return (
    <div className="max-w-4xl">
      <PageHeader
        title="Connexion & paramètres"
        description="Session Keycloak, source des données et routes publiées par la gateway."
      />

      <div className="grid gap-6">
        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="flex items-center gap-2 text-base font-semibold text-slate-900">
            <ShieldCheck className="h-4 w-4 text-emerald-600" /> Session
          </h2>
          {auth.user ? (
            <div className="mt-4 flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex items-center gap-3">
                <div className="flex h-11 w-11 items-center justify-center rounded-full bg-emerald-100">
                  <UserRound className="h-5 w-5 text-emerald-700" />
                </div>
                <div>
                  <p className="font-medium text-slate-900">
                    {auth.user.name} <span className="text-sm font-normal text-slate-500">({auth.user.username})</span>
                  </p>
                  <div className="mt-1 flex flex-wrap gap-1.5">
                    {auth.user.roles.filter((r) => ROLE_LABELS[r]).map((r) => (
                      <span key={r} className="rounded-full bg-emerald-50 px-2 py-0.5 text-xs font-medium text-emerald-700 ring-1 ring-inset ring-emerald-600/20">
                        {ROLE_LABELS[r]}
                      </span>
                    ))}
                    {!auth.user.roles.some((r) => ROLE_LABELS[r]) && (
                      <span className="text-xs text-amber-700">Aucun rôle métier dans le jeton</span>
                    )}
                  </div>
                  {auth.expiresAt && (
                    <p className="mt-1 text-xs text-slate-500">
                      Jeton valable jusqu'à {formatDateTime(new Date(auth.expiresAt).toISOString())} (renouvelé automatiquement)
                    </p>
                  )}
                </div>
              </div>
              <button
                onClick={auth.logout}
                className="inline-flex items-center gap-2 self-start rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
              >
                <LogOut className="h-4 w-4" /> Se déconnecter
              </button>
            </div>
          ) : (
            <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <p className="text-sm text-slate-600">
                Non connecté. La connexion passe par Keycloak (code d'autorisation + PKCE) ; aucun mot de passe
                n'est saisi dans le backoffice.
              </p>
              <button
                onClick={auth.login}
                className="inline-flex items-center gap-2 self-start rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
              >
                <LogIn className="h-4 w-4" /> Se connecter
              </button>
            </div>
          )}
          <p className="mt-4 text-xs text-slate-500">
            Fournisseur d'identité : <code>{keycloakBaseUrl()}/realms/cooplogistics</code>
          </p>
        </section>

        <form onSubmit={handleSave} className="space-y-5 rounded-xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-base font-semibold text-slate-900">Source des données</h2>
          <div className="flex gap-3">
            {(['demo', 'live'] as const).map((m) => (
              <button
                key={m}
                type="button"
                onClick={() => setMode(m)}
                className={`rounded-lg border px-4 py-2 text-sm font-medium ${
                  mode === m
                    ? 'border-emerald-600 bg-emerald-50 text-emerald-700'
                    : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                {m === 'demo' ? 'Démonstration (hors ligne)' : 'API en direct'}
              </button>
            ))}
          </div>

          <div>
            <label htmlFor="gateway-url" className="block text-sm font-medium text-slate-700">
              URL de la gateway
            </label>
            <input
              id="gateway-url"
              type="url"
              value={urlInput}
              onChange={(e) => setUrlInput(e.target.value)}
              placeholder="Vide = même origine que le backoffice (recommandé)"
              className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
            <p className="mt-1 text-xs text-slate-500">
              En production, CloudFront relaie <code>/api</code> et <code>/deliveries</code> vers la gateway. En local,
              le proxy Vite les envoie vers <code>http://127.0.0.1:8080</code>.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <button type="submit" className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700">
              Enregistrer
            </button>
            {saved && (
              <span className="inline-flex items-center gap-1 text-sm text-emerald-600">
                <CheckCircle2 className="h-4 w-4" /> Enregistré
              </span>
            )}
          </div>
        </form>

        <section className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="mb-4 flex items-center gap-2 text-base font-semibold text-slate-900">
            <Server className="h-4 w-4 text-slate-500" /> Services et routes de la gateway
          </h2>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="py-2 pr-4">Service</th>
                  <th className="py-2 pr-4">Routes</th>
                  <th className="py-2">En direct</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {MICROSERVICES.map((svc) => {
                  const exposed = PAGE_ACCESS[svc.page]?.gateway;
                  return (
                    <tr key={svc.name}>
                      <td className="py-2.5 pr-4 font-mono text-xs font-semibold text-slate-800">{svc.name}</td>
                      <td className="py-2.5 pr-4 font-mono text-xs text-slate-600">{svc.routes}</td>
                      <td className="py-2.5">
                        <span
                          className={`rounded-full px-2 py-0.5 text-xs font-medium ring-1 ring-inset ${
                            exposed
                              ? 'bg-emerald-50 text-emerald-700 ring-emerald-600/20'
                              : 'bg-slate-100 text-slate-600 ring-slate-500/20'
                          }`}
                        >
                          {exposed ? 'Publié' : 'Bloqué par la gateway'}
                        </span>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </div>
  );
}
