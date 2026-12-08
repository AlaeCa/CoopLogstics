import React, { useState } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import {
  Building2,
  Calculator,
  CheckSquare,
  LayoutDashboard,
  Menu,
  Package,
  PieChart,
  Route,
  Settings,
  Truck,
  UserCheck,
  Wifi,
  WifiOff,
  X,
  Navigation,
} from 'lucide-react';
import { useBackoffice } from '../context/BackofficeContext';

interface NavSection {
  label: string;
  items: Array<{ to: string; label: string; icon: React.ReactNode }>;
}

const NAV_SECTIONS: NavSection[] = [
  {
    label: 'Overview',
    items: [{ to: '/', label: 'Dashboard', icon: <LayoutDashboard className="h-4 w-4" /> }],
  },
  {
    label: 'Cooperatives & Orders',
    items: [
      { to: '/cooperatives', label: 'Cooperatives & Addresses', icon: <Building2 className="h-4 w-4" /> },
      { to: '/orders', label: 'Orders, Claims & Bills', icon: <Package className="h-4 w-4" /> },
    ],
  },
  {
    label: 'Fleet & Drivers',
    items: [
      { to: '/fleet', label: 'Fleet & Maintenance', icon: <Truck className="h-4 w-4" /> },
      { to: '/drivers', label: 'Drivers & Availability', icon: <UserCheck className="h-4 w-4" /> },
    ],
  },
  {
    label: 'Pooling & Execution',
    items: [
      { to: '/simulations', label: 'Simulations', icon: <Calculator className="h-4 w-4" /> },
      { to: '/routes', label: 'Routes (Tournées)', icon: <Route className="h-4 w-4" /> },
      { to: '/validations', label: 'Pool Validations', icon: <CheckSquare className="h-4 w-4" /> },
      { to: '/cost-allocation', label: 'Cost Allocation', icon: <PieChart className="h-4 w-4" /> },
      { to: '/deliveries', label: 'Deliveries', icon: <Navigation className="h-4 w-4" /> },
    ],
  },
  {
    label: 'System',
    items: [{ to: '/settings', label: 'Gateway & Auth', icon: <Settings className="h-4 w-4" /> }],
  },
];

export function Layout() {
  const { mode, setMode, gatewayUrl } = useBackoffice();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const navContent = (
    <div className="flex h-full flex-col">
      <div className="flex h-16 items-center gap-3 border-b border-slate-800 px-5">
        <div className="flex h-9 w-9 items-center justify-center rounded-lg bg-emerald-500 text-white font-bold shadow-sm">
          CL
        </div>
        <div>
          <p className="text-sm font-bold text-white leading-tight">CoopLogistics</p>
          <p className="text-[11px] text-slate-400">Pooling Backoffice</p>
        </div>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {NAV_SECTIONS.map((section) => (
          <div key={section.label}>
            <p className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-wider text-slate-500">
              {section.label}
            </p>
            <div className="space-y-0.5">
              {section.items.map((item) => (
                <NavLink
                  key={item.to}
                  to={item.to}
                  end={item.to === '/'}
                  onClick={() => setSidebarOpen(false)}
                  className={({ isActive }) =>
                    `flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors ${
                      isActive
                        ? 'bg-emerald-600/20 text-emerald-400'
                        : 'text-slate-300 hover:bg-slate-800/80 hover:text-white'
                    }`
                  }
                >
                  {item.icon}
                  <span>{item.label}</span>
                </NavLink>
              ))}
            </div>
          </div>
        ))}
      </nav>

      <div className="border-t border-slate-800 p-4 text-xs text-slate-400">
        <p className="font-medium text-slate-300">7 Microservices Wired</p>
        <p className="mt-0.5 truncate">
          Gateway: {gatewayUrl || 'Vite Proxy → :8080'}
        </p>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-slate-50">
      {/* Desktop sidebar */}
      <aside className="hidden w-64 shrink-0 bg-slate-900 lg:block">{navContent}</aside>

      {/* Mobile sidebar */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-900/60" onClick={() => setSidebarOpen(false)} />
          <aside className="relative z-10 w-64 bg-slate-900">
            <button
              onClick={() => setSidebarOpen(false)}
              className="absolute right-3 top-4 rounded-lg p-1 text-slate-400 hover:text-white"
            >
              <X className="h-5 w-5" />
            </button>
            {navContent}
          </aside>
        </div>
      )}

      {/* Main content */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white/95 px-4 backdrop-blur-xs sm:px-6">
          <div className="flex items-center gap-3">
            <button
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 lg:hidden"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="hidden text-sm font-medium text-slate-500 sm:inline">
              Collaborative Transport Pooling Platform
            </span>
          </div>

          <div className="flex items-center gap-3">
            <div className="flex items-center rounded-lg border border-slate-200 bg-slate-100 p-0.5 text-xs font-medium">
              <button
                onClick={() => setMode('demo')}
                className={`flex items-center gap-1.5 rounded-md px-3 py-1.5 transition-colors ${
                  mode === 'demo'
                    ? 'bg-white text-slate-900 shadow-xs'
                    : 'text-slate-500 hover:text-slate-800'
                }`}
              >
                <WifiOff className="h-3.5 w-3.5 text-amber-500" />
                Demo Data
              </button>
              <button
                onClick={() => setMode('live')}
                className={`flex items-center gap-1.5 rounded-md px-3 py-1.5 transition-colors ${
                  mode === 'live'
                    ? 'bg-emerald-600 text-white shadow-xs'
                    : 'text-slate-500 hover:text-slate-800'
                }`}
              >
                <Wifi className="h-3.5 w-3.5" />
                Live Gateway
              </button>
            </div>
          </div>
        </header>

        {mode === 'demo' && (
          <div className="border-b border-amber-200 bg-amber-50/90 px-4 py-2 text-xs text-amber-800 sm:px-6">
            <strong>Demo Mode active:</strong> Displaying interactive in-memory data matching all 7 backend microservices. Switch to <strong>Live Gateway</strong> in the top bar when your Spring Boot &amp; Node services are running.
          </div>
        )}

        <main className="flex-1 p-4 sm:p-6">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
