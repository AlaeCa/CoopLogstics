import React from 'react';
import { AlertTriangle, X } from 'lucide-react';

const STATUS_STYLES: Record<string, string> = {
  // Green / positive
  ACTIF: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  ACTIVE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  DISPONIBLE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  LIVREE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  ACCEPTEE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  TERMINEE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  RESOLUE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  PAYEE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',
  CONVERTIE: 'bg-emerald-50 text-emerald-700 ring-emerald-600/20',

  // Blue / active progress
  EN_COURS: 'bg-sky-50 text-sky-700 ring-sky-600/20',
  PLANIFIEE: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',
  SIMULEE: 'bg-indigo-50 text-indigo-700 ring-indigo-600/20',

  // Amber / pending
  EN_ATTENTE: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  EN_ATTENTE_VALIDATION: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  EN_MAINTENANCE: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  EN_CONGE: 'bg-amber-50 text-amber-700 ring-amber-600/20',
  OUVERTE: 'bg-amber-50 text-amber-700 ring-amber-600/20',

  // Slate / neutral
  BROUILLON: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  INACTIF: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  INDISPONIBLE: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  ARCHIVEE: 'bg-slate-100 text-slate-700 ring-slate-500/20',
  ANNULEE: 'bg-slate-100 text-slate-600 ring-slate-500/20',

  // Red / error
  ECHEC: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  REFUSEE: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  REJETEE: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  SUSPENDU: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  SUSPENDUE: 'bg-rose-50 text-rose-700 ring-rose-600/20',
  HORS_SERVICE: 'bg-rose-50 text-rose-700 ring-rose-600/20',
};

export function StatusBadge({ status }: { status: string }) {
  const cls = STATUS_STYLES[status] ?? 'bg-slate-100 text-slate-700 ring-slate-500/20';
  return (
    <span className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-xs font-medium ring-1 ring-inset ${cls}`}>
      {status.replaceAll('_', ' ')}
    </span>
  );
}

export function StatCard({
  title,
  value,
  subtitle,
  icon,
  accent = 'bg-emerald-50 text-emerald-600',
}: {
  title: string;
  value: string | number;
  subtitle?: string;
  icon: React.ReactNode;
  accent?: string;
}) {
  return (
    <div className="rounded-xl border border-slate-200 bg-white p-5 shadow-xs">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-medium uppercase tracking-wider text-slate-500">{title}</p>
          <p className="mt-2 text-2xl font-bold text-slate-900">{value}</p>
          {subtitle && <p className="mt-1 text-xs text-slate-500">{subtitle}</p>}
        </div>
        <div className={`rounded-lg p-2.5 ${accent}`}>{icon}</div>
      </div>
    </div>
  );
}

export function PageHeader({
  title,
  description,
  actions,
}: {
  title: string;
  description: string;
  actions?: React.ReactNode;
}) {
  return (
    <div className="mb-6 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
      <div>
        <h1 className="text-xl font-bold text-slate-900">{title}</h1>
        <p className="mt-0.5 text-sm text-slate-500">{description}</p>
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2">{actions}</div>}
    </div>
  );
}

export function ErrorBanner({ message, onDismiss }: { message: string | null; onDismiss?: () => void }) {
  if (!message) return null;
  return (
    <div className="mb-4 flex items-start justify-between gap-3 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
      <div className="flex items-start gap-2.5">
        <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
        <span>{message}</span>
      </div>
      {onDismiss && (
        <button onClick={onDismiss} className="text-rose-500 hover:text-rose-700">
          <X className="h-4 w-4" />
        </button>
      )}
    </div>
  );
}

export function Modal({
  open,
  title,
  onClose,
  children,
  wide = false,
}: {
  open: boolean;
  title: string;
  onClose: () => void;
  children: React.ReactNode;
  wide?: boolean;
}) {
  if (!open) return null;
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-[1px]">
      <div
        className={`max-h-[90vh] w-full overflow-y-auto rounded-2xl border border-slate-200 bg-white shadow-xl ${
          wide ? 'max-w-3xl' : 'max-w-lg'
        }`}
      >
        <div className="flex items-center justify-between border-b border-slate-100 px-6 py-4">
          <h2 className="text-base font-semibold text-slate-900">{title}</h2>
          <button
            onClick={onClose}
            className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        <div className="p-6">{children}</div>
      </div>
    </div>
  );
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '—';
  const d = new Date(value);
  if (Number.isNaN(d.getTime())) return value;
  return d.toLocaleString('fr-FR', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatCurrency(amount: number, currency = 'MAD'): string {
  return `${amount.toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })} ${currency}`;
}
