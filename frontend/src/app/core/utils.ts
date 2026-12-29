import { PARCEL_STATUS_CLASSES, PARCEL_STATUS_LABELS, ParcelStatus } from './models';

export function money(value: number | null | undefined): string {
  const n = Number(value ?? 0);
  return new Intl.NumberFormat('fr-TN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 3
  }).format(n) + ' DT';
}

export function dateFR(value: string | null | undefined, withTime = false): string {
  if (!value) return '—';
  const d = new Date(value.includes('T') ? value : value + 'T12:00:00');
  if (isNaN(d.getTime())) return value;
  return new Intl.DateTimeFormat('fr-FR', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    ...(withTime ? { hour: '2-digit', minute: '2-digit' } : {})
  }).format(d);
}

export function dateTimeFR(value: string | null | undefined): string {
  return dateFR(value, true);
}

export function statusClass(status: ParcelStatus | string): string {
  return PARCEL_STATUS_CLASSES[status as ParcelStatus] ?? 'badge-slate';
}

export function statusLabel(status: ParcelStatus | string): string {
  return PARCEL_STATUS_LABELS[status as ParcelStatus] ?? status;
}

export function initials(name: string): string {
  return (name || '?')
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map(p => p[0].toUpperCase())
    .join('');
}

export function telHref(phone: string | null | undefined): string {
  return 'tel:' + (phone ?? '').replace(/[^+\d]/g, '');
}

export function smsHref(phone: string | null | undefined, text = ''): string {
  return 'sms:' + (phone ?? '').replace(/[^+\d]/g, '') + (text ? '?body=' + encodeURIComponent(text) : '');
}

export function whatsappHref(phone: string | null | undefined, text = ''): string {
  const clean = (phone ?? '').replace(/[^\d]/g, '');
  return 'https://wa.me/' + clean + (text ? '?text=' + encodeURIComponent(text) : '');
}

export function todayISO(): string {
  return new Date().toISOString().slice(0, 10);
}

export function addDaysISO(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

export function downloadBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function errorMessage(err: unknown): string {
  const e = err as { error?: { message?: string; error?: string }; message?: string };
  return e?.error?.message || e?.error?.error || e?.message || 'Une erreur est survenue';
}
