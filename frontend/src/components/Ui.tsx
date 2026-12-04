import { useEffect, useRef, type FormEvent, type ReactNode } from 'react';
import { Icon } from './Icon';

export function Modal({
  title,
  description,
  onClose,
  children,
  size = 'regular',
}: {
  title: string;
  description?: string;
  onClose: () => void;
  children: ReactNode;
  size?: 'regular' | 'wide';
}) {
  const dialogRef = useRef<HTMLElement>(null);
  useEffect(() => {
    const previousFocus = document.activeElement as HTMLElement | null;
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const dialog = dialogRef.current;
    dialog?.focus();
    const keepFocus = (event: KeyboardEvent) => {
      if (event.key !== 'Tab' || !dialog) return;
      const targets = [...dialog.querySelectorAll<HTMLElement>('button:not(:disabled), input:not(:disabled), select:not(:disabled), textarea:not(:disabled), a[href]')].filter(el => el.getClientRects().length);
      const first = targets[0], last = targets.at(-1);
      if (!first || !last) { event.preventDefault(); return; }
      if (event.shiftKey && (document.activeElement === first || document.activeElement === dialog)) { event.preventDefault(); last.focus(); }
      else if (!event.shiftKey && (document.activeElement === last || document.activeElement === dialog)) { event.preventDefault(); first.focus(); }
    };
    dialog?.addEventListener('keydown', keepFocus);
    return () => { document.body.style.overflow = previousOverflow; dialog?.removeEventListener('keydown', keepFocus); previousFocus?.focus(); };
  }, []);
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => { if (event.key === 'Escape') onClose(); };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [onClose]);

  return (
    <div className="modal-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose(); }}>
      <section ref={dialogRef} tabIndex={-1} className={`modal-card ${size === 'wide' ? 'modal-wide' : ''}`} role="dialog" aria-modal="true" aria-labelledby="modal-title">
        <div className="modal-heading">
          <div>
            <h2 id="modal-title">{title}</h2>
            {description && <p>{description}</p>}
          </div>
          <button className="icon-button subtle" type="button" aria-label="Fermer" onClick={onClose}><Icon name="close" /></button>
        </div>
        {children}
      </section>
    </div>
  );
}

const statusLabels: Record<string, string> = {
  EN_COURS: 'En cours', EN_PAUSE: 'En pause', EN_ATTENTE: 'En attente', TERMINEE: 'Terminée',
  ONLINE: 'En ligne', OFFLINE: 'Hors ligne', ERREUR: 'Erreur', PAYEE: 'Payée',
  ENVOYEE: 'Envoyée', ACKNOWLEDGEE: 'Reçue', EXECUTEE: 'Exécutée',
  DISPONIBLE: 'Disponible', OCCUPE: 'Occupé', MAINTENANCE: 'Maintenance',
};

export function StatusBadge({ value }: { value?: string | null }) {
  const status = (value || 'INCONNU').toUpperCase();
  const tone = ['EN_COURS', 'ONLINE', 'PAYEE', 'EXECUTEE', 'DISPONIBLE'].includes(status) ? 'success'
    : ['EN_PAUSE', 'EN_ATTENTE', 'ENVOYEE', 'ACKNOWLEDGEE', 'OCCUPE'].includes(status) ? 'warning'
      : ['OFFLINE', 'TERMINEE'].includes(status) ? 'neutral' : 'danger';
  return <span className={`status-pill status-${tone}`}><span className="status-dot" />{statusLabels[status] || status.replaceAll('_', ' ')}</span>;
}

export function PageHeading({
  eyebrow,
  title,
  description,
  action,
}: { eyebrow?: string; title: string; description?: string; action?: ReactNode }) {
  return (
    <div className="page-heading">
      <div>
        {eyebrow && <div className="eyebrow">{eyebrow}</div>}
        <h1>{title}</h1>
        {description && <p>{description}</p>}
      </div>
      {action && <div className="page-heading-action">{action}</div>}
    </div>
  );
}

export function LoadingState({ label = 'Chargement des données…' }: { label?: string }) {
  return <div className="loading-state"><span className="spinner" />{label}</div>;
}

export function EmptyState({ title, detail, action }: { title: string; detail?: string; action?: ReactNode }) {
  return (
    <div className="empty-state">
      <div className="empty-icon"><Icon name="spark" size={22} /></div>
      <h3>{title}</h3>
      {detail && <p>{detail}</p>}
      {action}
    </div>
  );
}

export function SearchInput({ value, onChange, placeholder = 'Rechercher…' }: {
  value: string; onChange: (value: string) => void; placeholder?: string;
}) {
  return (
    <label className="search-field">
      <Icon name="search" size={17} />
      <input value={value} onChange={(event) => onChange(event.target.value)} placeholder={placeholder} />
    </label>
  );
}

export function Form({ onSubmit, children, className = '' }: {
  onSubmit: (event: FormEvent<HTMLFormElement>) => void; children: ReactNode; className?: string;
}) {
  return <form className={className} onSubmit={onSubmit}>{children}</form>;
}
