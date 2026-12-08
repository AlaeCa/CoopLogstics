import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  Building2,
  Calculator,
  CheckSquare,
  Navigation,
  Package,
  PieChart,
  Route,
  Truck,
  UserCheck,
} from 'lucide-react';
import { ErrorBanner, PageHeader, StatCard, StatusBadge, formatCurrency, formatDateTime } from '../components/ui';
import { useBackoffice } from '../context/BackofficeContext';

export function DashboardPage() {
  const { mode, api, demo } = useBackoffice();
  const [error, setError] = useState<string | null>(null);
  const [liveCounts, setLiveCounts] = useState<{
    coops: number;
    vehicules: number;
    chauffeurs: number;
    tournees: number;
    simulations: number;
    deliveries: number;
  } | null>(null);

  useEffect(() => {
    if (mode === 'demo') {
      setError(null);
      setLiveCounts(null);
      return;
    }
    let cancelled = false;
    (async () => {
      try {
        setError(null);
        const [coops, vehicules, chauffeurs, tournees, simulations, deliveries] = await Promise.all([
          api.cooperatives.list({ size: 1 }),
          api.vehicules.list({ size: 1 }),
          api.chauffeurs.list({ size: 1 }),
          api.tournees.list({ size: 1 }),
          api.simulations.list({ size: 1 }),
          api.deliveries.list(),
        ]);
        if (!cancelled) {
          setLiveCounts({
            coops: coops.totalElements,
            vehicules: vehicules.totalElements,
            chauffeurs: chauffeurs.totalElements,
            tournees: tournees.totalElements,
            simulations: simulations.totalElements,
            deliveries: deliveries.length,
          });
        }
      } catch (err) {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'Failed to fetch live dashboard metrics');
        }
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [mode, api]);

  const totalSavings = demo.simulations.reduce((acc, s) => acc + s.economieEstimee, 0);
  const pendingValidations = demo.validations.filter((v) => v.statut === 'EN_ATTENTE').length;

  return (
    <div>
      <PageHeader
        title="Operations Dashboard"
        description="Unified overview across all 7 CoopLogistics transport pooling microservices."
      />

      <ErrorBanner message={error} onDismiss={() => setError(null)} />

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          title="Cooperatives"
          value={liveCounts ? liveCounts.coops : demo.cooperatives.length}
          subtitle={`${demo.cooperatives.filter((c) => c.statut === 'ACTIVE').length} active in pool`}
          icon={<Building2 className="h-5 w-5" />}
          accent="bg-emerald-50 text-emerald-600"
        />
        <StatCard
          title="Fleet Vehicles"
          value={liveCounts ? liveCounts.vehicules : demo.vehicules.length}
          subtitle={`${demo.vehicules.filter((v) => v.statut === 'DISPONIBLE').length} available`}
          icon={<Truck className="h-5 w-5" />}
          accent="bg-sky-50 text-sky-600"
        />
        <StatCard
          title="Active Drivers"
          value={liveCounts ? liveCounts.chauffeurs : demo.chauffeurs.length}
          subtitle={`${demo.chauffeurs.filter((c) => c.statut === 'ACTIF').length} active`}
          icon={<UserCheck className="h-5 w-5" />}
          accent="bg-indigo-50 text-indigo-600"
        />
        <StatCard
          title="Estimated Savings"
          value={formatCurrency(totalSavings)}
          subtitle={`Across ${liveCounts ? liveCounts.simulations : demo.simulations.length} simulations`}
          icon={<Calculator className="h-5 w-5" />}
          accent="bg-amber-50 text-amber-600"
        />
      </div>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        {/* Active Routes */}
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-900">
              <Route className="h-4 w-4 text-emerald-600" />
              Recent Pooled Routes (Tournées)
            </h2>
            <Link to="/routes" className="text-xs font-medium text-emerald-600 hover:text-emerald-700">
              View all →
            </Link>
          </div>
          <div className="divide-y divide-slate-100">
            {demo.tournees.map((t) => (
              <div key={t.id} className="flex items-center justify-between py-3">
                <div>
                  <p className="text-sm font-semibold text-slate-800">{t.reference}</p>
                  <p className="text-xs text-slate-500">
                    Depart: {formatDateTime(t.dateDepart)} · {t.distanceTotale} km · {formatCurrency(t.coutTotal)}
                  </p>
                </div>
                <StatusBadge status={t.statut} />
              </div>
            ))}
          </div>
        </div>

        {/* Deliveries & Validations */}
        <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="flex items-center gap-2 text-sm font-semibold text-slate-900">
              <Navigation className="h-4 w-4 text-sky-600" />
              Live Deliveries
            </h2>
            <Link to="/deliveries" className="text-xs font-medium text-emerald-600 hover:text-emerald-700">
              Manage →
            </Link>
          </div>
          <div className="divide-y divide-slate-100">
            {demo.deliveries.map((d) => (
              <div key={d.id} className="flex items-center justify-between py-3">
                <div>
                  <p className="text-sm font-semibold text-slate-800">
                    Delivery #{d.id} · Order #{d.commandeId}
                  </p>
                  <p className="text-xs text-slate-500">
                    Route #{d.tourneeId} · Updated {formatDateTime(d.dateMaj)}
                  </p>
                </div>
                <StatusBadge status={d.statut} />
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Quick Navigation Cards */}
      <div className="mt-6 grid gap-4 sm:grid-cols-3">
        <Link
          to="/orders"
          className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs transition-colors hover:border-emerald-300"
        >
          <div className="rounded-lg bg-emerald-50 p-2.5 text-emerald-600">
            <Package className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-semibold text-slate-900">Orders & Claims</p>
            <p className="text-xs text-slate-500">{demo.commandes.length} orders · {demo.reclamations.length} claims</p>
          </div>
        </Link>

        <Link
          to="/validations"
          className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs transition-colors hover:border-emerald-300"
        >
          <div className="rounded-lg bg-amber-50 p-2.5 text-amber-600">
            <CheckSquare className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-semibold text-slate-900">Pool Validations</p>
            <p className="text-xs text-slate-500">{pendingValidations} awaiting cooperative approval</p>
          </div>
        </Link>

        <Link
          to="/cost-allocation"
          className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-4 shadow-xs transition-colors hover:border-emerald-300"
        >
          <div className="rounded-lg bg-indigo-50 p-2.5 text-indigo-600">
            <PieChart className="h-5 w-5" />
          </div>
          <div>
            <p className="text-sm font-semibold text-slate-900">Cost Allocation</p>
            <p className="text-xs text-slate-500">Prorata weight, volume, equal & custom splits</p>
          </div>
        </Link>
      </div>
    </div>
  );
}
