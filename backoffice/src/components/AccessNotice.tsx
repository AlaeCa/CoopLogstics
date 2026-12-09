import { Database, Lock, LogIn, ShieldOff } from 'lucide-react';
import type { AccessState } from '../auth/permissions';
import { useBackoffice } from '../context/BackofficeContext';

const CONTENT: Record<Exclude<AccessState, 'ok'>, { title: string; text: string }> = {
  'login-required': {
    title: 'Connexion requise',
    text: 'Cet écran interroge l’API protégée par Keycloak. Connectez-vous avec votre compte coopérative.',
  },
  forbidden: {
    title: 'Accès non autorisé',
    text: 'Votre rôle ne permet pas d’accéder à cet écran. Contactez un administrateur de la plateforme.',
  },
  'not-exposed': {
    title: 'Pas encore disponible en direct',
    text: 'La gateway ne publie pas encore les routes de ce service. L’écran reste consultable en mode démonstration.',
  },
};

export function AccessNotice({ state }: { state: Exclude<AccessState, 'ok'> }) {
  const { auth, setMode } = useBackoffice();
  const { title, text } = CONTENT[state];
  const Icon = state === 'login-required' ? LogIn : state === 'forbidden' ? ShieldOff : Lock;

  return (
    <div className="mx-auto mt-12 max-w-md rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm">
      <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-slate-100">
        <Icon className="h-6 w-6 text-slate-600" />
      </div>
      <h1 className="mt-4 text-lg font-semibold text-slate-900">{title}</h1>
      <p className="mt-2 text-sm leading-relaxed text-slate-600">{text}</p>
      <div className="mt-6 flex justify-center gap-3">
        {state === 'login-required' && (
          <button
            onClick={auth.login}
            className="inline-flex items-center gap-2 rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            <LogIn className="h-4 w-4" /> Se connecter
          </button>
        )}
        <button
          onClick={() => setMode('demo')}
          className="inline-flex items-center gap-2 rounded-lg border border-slate-300 px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
        >
          <Database className="h-4 w-4" /> Voir en démonstration
        </button>
      </div>
    </div>
  );
}
