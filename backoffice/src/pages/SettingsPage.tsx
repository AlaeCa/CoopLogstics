import React, { useState } from 'react';
import { CheckCircle2, KeyRound, Server, ShieldAlert } from 'lucide-react';
import { PageHeader } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';

const MICROSERVICES = [
  { name: 'api-gateway', port: '8080', routes: 'Routes all /api/** and /deliveries/**' },
  { name: 'chauffeur-service', port: '8081', routes: '/api/chauffeurs/**, /api/disponibilites/**' },
  { name: 'vehicule', port: '8082', routes: '/api/vehicules/**, /api/affectations/**, /api/maintenances/**' },
  { name: 'tournee', port: '8083', routes: '/api/tournees/**, /api/validations-mutualisation/**' },
  { name: 'order-coop-service', port: '8084', routes: '/api/cooperatives/**, /api/adresses/**, /api/commandes/**, /api/reclamations/**, /api/factures/**' },
  { name: 'simulation-service', port: '8085', routes: '/api/simulations/**' },
  { name: 'cost-allocation', port: '8086', routes: '/api/repartitions-cout/**' },
  { name: 'delivery-service', port: '8094', routes: '/deliveries/** (Node.js + Express + Prisma)' },
];

export function SettingsPage() {
  const { mode, setMode, gatewayUrl, setGatewayUrl, authToken, setAuthToken } = useBackoffice();
  const [urlInput, setUrlInput] = useState(gatewayUrl);
  const [tokenInput, setTokenInput] = useState(authToken);
  const [saved, setSaved] = useState(false);

  const handleSave = (e: React.FormEvent) => {
    e.preventDefault();
    setGatewayUrl(urlInput.trim());
    setAuthToken(tokenInput.trim());
    setSaved(true);
    setTimeout(() => setSaved(false), 2500);
  };

  return (
    <div className="max-w-4xl">
      <PageHeader
        title="Gateway & Authentication Settings"
        description="Configure API Gateway connection, Keycloak JWT token, and data mode."
      />

      <div className="grid gap-6">
        <form onSubmit={handleSave} className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs space-y-5">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Connection Configuration</h2>
            <span className="rounded-full bg-slate-100 px-3 py-1 text-xs font-medium text-slate-700">
              Current mode: {mode === 'demo' ? 'Demo Data' : 'Live Gateway'}
            </span>
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">Data Source Mode</label>
            <div className="mt-2 flex gap-3">
              <button
                type="button"
                onClick={() => setMode('demo')}
                className={`rounded-lg border px-4 py-2 text-sm font-medium ${
                  mode === 'demo'
                    ? 'border-emerald-600 bg-emerald-50 text-emerald-700'
                    : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                Demo Data (Offline Mock)
              </button>
              <button
                type="button"
                onClick={() => setMode('live')}
                className={`rounded-lg border px-4 py-2 text-sm font-medium ${
                  mode === 'live'
                    ? 'border-emerald-600 bg-emerald-50 text-emerald-700'
                    : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                Live API Gateway
              </button>
            </div>
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">
              API Gateway Base URL
            </label>
            <input
              type="text"
              value={urlInput}
              onChange={(e) => setUrlInput(e.target.value)}
              placeholder="Leave blank to use Vite dev proxy (http://127.0.0.1:8080)"
              className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
            <p className="mt-1 text-xs text-slate-500">
              By default, Vite proxies <code>/api/*</code> and <code>/deliveries/*</code> to <code>http://127.0.0.1:8080</code>.
            </p>
          </div>

          <div>
            <label className="flex items-center gap-1.5 text-sm font-medium text-slate-700">
              <KeyRound className="h-4 w-4 text-slate-400" />
              Keycloak OAuth2 Bearer Token (JWT)
            </label>
            <textarea
              rows={3}
              value={tokenInput}
              onChange={(e) => setTokenInput(e.target.value)}
              placeholder="Paste eyJhbGciOi... token from http://localhost:8180/realms/cooplogistics"
              className="mt-1.5 w-full rounded-lg border border-slate-300 px-3 py-2 font-mono text-xs focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
            <p className="mt-1 text-xs text-slate-500">
              Sent as <code>Authorization: Bearer &lt;token&gt;</code> alongside an auto-generated <code>X-Correlation-ID</code>.
            </p>
          </div>

          <div className="flex items-center gap-3">
            <button
              type="submit"
              className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
            >
              Save Settings
            </button>
            {saved && (
              <span className="inline-flex items-center gap-1 text-sm text-emerald-600">
                <CheckCircle2 className="h-4 w-4" /> Saved
              </span>
            )}
          </div>
        </form>

        <div className="rounded-xl border border-amber-200 bg-amber-50 p-5 text-sm text-amber-900">
          <div className="flex items-start gap-2.5">
            <ShieldAlert className="mt-0.5 h-5 w-5 shrink-0 text-amber-600" />
            <div>
              <p className="font-semibold">Backend Gateway Security Note</p>
              <p className="mt-1 text-xs leading-relaxed text-amber-800">
                In <code>api-gateway/GatewaySecurity.java</code>, only <code>/actuator/health</code> and{' '}
                <code>order-coop-service</code> paths are currently permitted; other service paths fall through to{' '}
                <code>.anyExchange().denyAll()</code> (403) until opened in gateway security config. Also set{' '}
                <code>GATEWAY_CORS_ORIGINS=http://localhost:5173</code> if bypassing the Vite proxy.
              </p>
            </div>
          </div>
        </div>

        <div className="rounded-xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="mb-4 flex items-center gap-2 text-base font-semibold text-slate-900">
            <Server className="h-4 w-4 text-slate-500" />
            Registered Microservices Inventory
          </h2>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm">
              <thead className="border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="py-2 pr-4">Service</th>
                  <th className="py-2 pr-4">Port</th>
                  <th className="py-2">Gateway Routes</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {MICROSERVICES.map((svc) => (
                  <tr key={svc.name}>
                    <td className="py-2.5 pr-4 font-mono text-xs font-semibold text-slate-800">{svc.name}</td>
                    <td className="py-2.5 pr-4 font-mono text-xs text-slate-600">{svc.port}</td>
                    <td className="py-2.5 font-mono text-xs text-slate-600">{svc.routes}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  );
}
