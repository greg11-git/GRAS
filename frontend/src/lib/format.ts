const currency = import.meta.env.VITE_CURRENCY || 'XOF';

export function formatMoney(value: number | string | null | undefined) {
  const amount = Number(value || 0);
  try {
    return new Intl.NumberFormat('fr-FR', {
      style: 'currency',
      currency,
      maximumFractionDigits: 0,
    }).format(amount);
  } catch {
    return `${new Intl.NumberFormat('fr-FR').format(amount)} ${currency}`;
  }
}

export function formatDate(value?: string | null, options?: Intl.DateTimeFormatOptions) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';
  return new Intl.DateTimeFormat('fr-FR', options || { dateStyle: 'medium', timeStyle: 'short' }).format(date);
}

export function formatDuration(totalSeconds?: number | null) {
  const seconds = Math.max(0, Math.floor(Number(totalSeconds || 0)));
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);
  const remainder = seconds % 60;
  if (hours > 0) return `${hours.toString().padStart(2, '0')} h ${minutes.toString().padStart(2, '0')} min`;
  return `${minutes.toString().padStart(2, '0')} min ${remainder.toString().padStart(2, '0')} s`;
}

export function formatDateInput(date: Date) {
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 10);
}

export function initials(value: string) {
  return value.trim().split(/\s+/).slice(0, 2).map((part) => part[0]?.toUpperCase() || '').join('') || 'G';
}

export function parseDetails(value?: string | null): string {
  if (!value) return 'Aucun détail';
  try {
    return JSON.stringify(JSON.parse(value), null, 2);
  } catch {
    return value;
  }
}
