import React, { useState } from 'react';
import { NavLink, Outlet, useLocation } from 'react-router-dom';
import {
  Building2,
  Calculator,
  CheckSquare,
  Database,
  LayoutDashboard,
  Lock,
  LogIn,
  LogOut,
  Menu,
  Navigation,
  Package,
  PieChart,
  Radio,
  Route,
  Settings,
  ShieldCheck,
  Truck,
  UserCheck,
  X,
} from 'lucide-react';
import { useBackoffice } from '../context/BackofficeContext';
import { PAGE_ACCESS, ROLE_LABELS, accessFor } from '../auth/permissions';
import { AccessNotice } from './AccessNotice';

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
}

const NAV_SECTIONS: Array<{ label: string; items: NavItem[] }> = [
  {
    label: 'Pilotage',
    items: [{ to: '/', label: 'Tableau de bord', icon: <LayoutDashboard className="h-4 w-4" /> }],
  },
  {
    label: 'Coopératives',
    items: [
      { to: '/cooperatives', label: 'Coopératives & adresses', icon: <Building2 className="h-4 w-4" /> },
      { to: '/orders', label: 'Commandes & réclamations', icon: <Package className="h-4 w-4" /> },
    ],
  },
  {
    label: 'Flotte',
    items: [
      { to: '/fleet', label: 'Véhicules & maintenance', icon: <Truck className="h-4 w-4" /> },
      { to: '/drivers', label: 'Chauffeurs & disponibilités', icon: <UserCheck className="h-4 w-4" /> },
    ],
  },
  {
    label: 'Mutualisation',
    items: [
      { to: '/simulations', label: 'Simulations', icon: <Calculator className="h-4 w-4" /> },
      { to: '/routes', label: 'Tournées', icon: <Route className="h-4 w-4" /> },
      { to: '/validations', label: 'Validations', icon: <CheckSquare className="h-4 w-4" /> },
      { to: '/cost-allocation', label: 'Répartition des coûts', icon: <PieChart className="h-4 w-4" /> },
      { to: '/deliveries', label: 'Livraisons', icon: <Navigation className="h-4 w-4" /> },
    ],
  },
  {
    label: 'Système',
    items: [{ to: '/settings', label: 'Connexion & paramètres', icon: <Settings className="h-4 w-4" /> }],
  },
];

function initials(name: string): string {
  return name
    .split(/[\s._-]+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((p) => p[0]!.toUpperCase())
    .join('');
}

export function Layout() {
  const { mode, setMode, auth } = useBackoffice();
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const location = useLocation();
  const live = mode === 'live';
  const roles = auth.user?.roles ?? [];
  const businessRoles = roles.filter((r) => ROLE_LABELS[r]);
  const access = live ? accessFor(location.pathname, !!auth.user, roles) : 'ok';

  const navContent = (
    <div className="flex h-full flex-col">
      <div className="flex h-16 items-center gap-3 border-b border-white/10 px-5">
        <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-gradient-to-br from-emerald-400 to-teal-600 text-sm font-bold text-white shadow-md shadow-emerald-900/30">
          CL
        </div>
        <div>
          <p className="text-sm font-semibold leading-tight text-white">CoopLogistics</p>
          <p className="text-[11px] text-slate-400">Backoffice de mutualisation</p>
        </div>
      </div>

      <nav className="flex-1 space-y-5 overflow-y-auto px-3 py-4" aria-label="Navigation principale">
        {NAV_SECTIONS.map((section) => (
          <div key={section.label}>
            <p className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              {section.label}
            </p>
            <div className="space-y-0.5">
              {section.items.map((item) => {
                const notExposed = live && PAGE_ACCESS[item.to]?.gateway === false;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    end={item.to === '/'}
                    onClick={() => setSidebarOpen(false)}
                    className={({ isActive }) =>
                      `group flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                        isActive
                          ? 'bg-emerald-500/15 text-emerald-300 ring-1 ring-inset ring-emerald-500/30'
                          : 'text-slate-300 hover:bg-white/5 hover:text-white'
                      }`
                    }
                  >
                    {item.icon}
                    <span className="flex-1 truncate">{item.label}</span>
                    {notExposed && (
                      <Lock className="h-3.5 w-3.5 text-slate-500" aria-label="Non publié par la gateway" />
                    )}
                  </NavLink>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="border-t border-white/10 p-4 text-xs text-slate-400">
        <div className="flex items-center gap-2">
          <span className={`h-2 w-2 rounded-full ${live ? 'bg-emerald-400' : 'bg-amber-400'}`} />
          <span className="font-medium text-slate-300">{live ? 'API en direct' : 'Données de démonstration'}</span>
        </div>
        <p className="mt-1 truncate">{live ? window.location.host : 'Aucun appel réseau'}</p>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-slate-50">
      <aside className="sticky top-0 hidden h-screen w-64 shrink-0 bg-slate-900 lg:block">{navContent}</aside>

      {sidebarOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-900/60" onClick={() => setSidebarOpen(false)} />
          <aside className="relative z-10 w-64 bg-slate-900">
            <button
              onClick={() => setSidebarOpen(false)}
              className="absolute right-3 top-4 rounded-lg p-1 text-slate-400 hover:text-white"
              aria-label="Fermer le menu"
            >
              <X className="h-5 w-5" />
            </button>
            {navContent}
          </aside>
        </div>
      )}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-3 border-b border-slate-200 bg-white/90 px-4 backdrop-blur sm:px-6">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 lg:hidden"
              aria-label="Ouvrir le menu"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div
              className="flex items-center rounded-lg border border-slate-200 bg-slate-100 p-0.5 text-xs font-medium"
              role="group"
              aria-label="Source des données"
            >
              <button
                onClick={() => setMode('demo')}
                aria-pressed={!live}
                className={`flex items-center gap-1.5 rounded-md px-3 py-1.5 transition-colors ${
                  !live ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-500 hover:text-slate-800'
                }`}
              >
                <Database className="h-3.5 w-3.5 text-amber-500" />
                Démo
              </button>
              <button
                onClick={() => setMode('live')}
                aria-pressed={live}
                className={`flex items-center gap-1.5 rounded-md px-3 py-1.5 transition-colors ${
                  live ? 'bg-emerald-600 text-white shadow-xs' : 'text-slate-500 hover:text-slate-800'
                }`}
              >
                <Radio className="h-3.5 w-3.5" />
                Direct
              </button>
            </div>
          </div>

          {auth.user ? (
            <div className="flex items-center gap-3">
              <div className="hidden text-right sm:block">
                <p className="text-sm font-medium leading-tight text-slate-900">{auth.user.name}</p>
                <p className="text-[11px] text-slate-500">
                  {businessRoles.length ? businessRoles.map((r) => ROLE_LABELS[r]).join(' · ') : 'Aucun rôle métier'}
                </p>
              </div>
              <div className="flex h-9 w-9 items-center justify-center rounded-full bg-emerald-100 text-xs font-semibold text-emerald-700">
                {initials(auth.user.name)}
              </div>
              <button
                onClick={auth.logout}
                className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 hover:text-slate-800"
                title="Se déconnecter"
                aria-label="Se déconnecter"
              >
                <LogOut className="h-4 w-4" />
              </button>
            </div>
          ) : (
            <button
              onClick={auth.login}
              className="inline-flex items-center gap-2 rounded-lg bg-slate-900 px-3.5 py-2 text-sm font-medium text-white hover:bg-slate-800"
            >
              <LogIn className="h-4 w-4" />
              Se connecter
            </button>
          )}
        </header>

        {!live && (
          <div className="border-b border-amber-200 bg-amber-50 px-4 py-2 text-xs text-amber-800 sm:px-6">
            <strong>Mode démonstration :</strong> les données sont simulées dans le navigateur et ne sont pas
            enregistrées. Passez en <strong>Direct</strong> et connectez-vous pour utiliser l'API.
          </div>
        )}
        {auth.error && (
          <div className="border-b border-rose-200 bg-rose-50 px-4 py-2 text-xs text-rose-800 sm:px-6">
            <ShieldCheck className="mr-1 inline h-3.5 w-3.5" />
            Connexion impossible : {auth.error}
          </div>
        )}

        <main className="mx-auto w-full max-w-7xl flex-1 p-4 sm:p-6 lg:p-8">
          {access === 'ok' ? <Outlet /> : <AccessNotice state={access} />}
        </main>
      </div>
    </div>
  );
}
