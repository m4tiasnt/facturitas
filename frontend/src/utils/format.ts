import type { MedioPago, TipoComprobante } from '../types';

const arsFormatter = new Intl.NumberFormat('es-AR', {
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const intFormatter = new Intl.NumberFormat('es-AR', {
  maximumFractionDigits: 0,
});

const qtyFormatter = new Intl.NumberFormat('es-AR', {
  minimumFractionDigits: 0,
  maximumFractionDigits: 2,
});

export function formatARS(value: number | null | undefined, symbol = '$'): string {
  const num = Number(value ?? 0);
  if (Number.isNaN(num)) return `${symbol} 0,00`;
  const sign = num < 0 ? '-' : '';
  return `${sign}${symbol} ${arsFormatter.format(Math.abs(num))}`;
}

export function formatARSCompact(value: number | null | undefined): string {
  const num = Number(value ?? 0);
  const sign = num < 0 ? '-' : '';
  const abs = Math.abs(num);
  if (abs >= 1_000_000) {
    return `${sign}$ ${(abs / 1_000_000).toLocaleString('es-AR', { maximumFractionDigits: 1 })}M`;
  }
  if (abs >= 1_000) {
    return `${sign}$ ${(abs / 1_000).toLocaleString('es-AR', { maximumFractionDigits: 0 })}k`;
  }
  return `${sign}$ ${intFormatter.format(abs)}`;
}

export function formatNumber(value: number | null | undefined): string {
  return qtyFormatter.format(Number(value ?? 0));
}

export function formatDateAR(value: string | Date | null | undefined): string {
  if (!value) return '—';
  if (typeof value === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(value)) {
    const [y, m, d] = value.split('-');
    return `${d}/${m}/${y}`;
  }
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  const d = String(date.getDate()).padStart(2, '0');
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const y = date.getFullYear();
  return `${d}/${m}/${y}`;
}

export function formatDateTimeAR(value: string | Date | null | undefined): string {
  if (!value) return '—';
  const date = value instanceof Date ? value : new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  const hh = String(date.getHours()).padStart(2, '0');
  const mm = String(date.getMinutes()).padStart(2, '0');
  return `${formatDateAR(date)} ${hh}:${mm}`;
}

export function toIsoDate(date: Date): string {
  const y = date.getFullYear();
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  return `${y}-${m}-${d}`;
}

export function formatCuit(raw: string | null | undefined): string {
  if (!raw) return '—';
  const digits = raw.replace(/\D/g, '');
  if (digits.length === 11) {
    return `${digits.slice(0, 2)}-${digits.slice(2, 10)}-${digits.slice(10)}`;
  }
  return raw;
}

export interface CuitValidationResult {
  status: 'empty' | 'incomplete' | 'valid' | 'dni' | 'invalid';
  formatted?: string;
  message?: string;
}

const VALID_CUIT_PREFIXES = new Set(['20', '23', '24', '25', '26', '27', '30', '33', '34']);
const CUIT_WEIGHTS = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];

/** Valida CUIT/CUIL argentino con dígito verificador (algoritmo Módulo 11 de ARCA/AFIP) */
export function validateCuitCuil(raw: string, options?: { allowDni?: boolean }): CuitValidationResult {
  const digits = raw.replace(/\D/g, '');
  if (!digits) return { status: 'empty' };

  if (options?.allowDni && (digits.length === 7 || digits.length === 8)) {
    return { status: 'dni', formatted: digits, message: 'DNI válido (solo para Consumidor Final)' };
  }

  if (digits.length < 11) {
    return {
      status: 'incomplete',
      message: options?.allowDni
        ? `${digits.length}/11 dígitos (CUIT/CUIL) o 7–8 dígitos (DNI)`
        : `${digits.length}/11 dígitos`,
    };
  }

  if (digits.length > 11) {
    return { status: 'invalid', message: 'El CUIT/CUIL no puede superar los 11 dígitos' };
  }

  const prefix = digits.slice(0, 2);
  if (!VALID_CUIT_PREFIXES.has(prefix)) {
    return { status: 'invalid', message: `Prefijo "${prefix}" no corresponde a un CUIT/CUIL válido` };
  }

  let sum = 0;
  for (let i = 0; i < 10; i++) {
    sum += Number(digits[i]) * CUIT_WEIGHTS[i];
  }
  const mod = 11 - (sum % 11);
  const expected = mod === 11 ? 0 : mod === 10 ? 9 : mod;
  const actual = Number(digits[10]);

  if (actual !== expected) {
    return {
      status: 'invalid',
      message: 'Dígito verificador incorrecto (revisá el número)',
    };
  }

  return {
    status: 'valid',
    formatted: `${digits.slice(0, 2)}-${digits.slice(2, 10)}-${digits.slice(10)}`,
    message: 'CUIT/CUIL válido',
  };
}

export function formatPtoVta(num: number | null | undefined): string {
  if (num == null) return '0000';
  return String(num).padStart(4, '0');
}

export function resolverTipoComprobanteFactura(
  condicionEmisor: string | null | undefined,
  condicionReceptorCodigoAfip: number | null | undefined
): TipoComprobante {
  const emisor = (condicionEmisor ?? 'MONOTRIBUTO').toUpperCase();
  if (emisor === 'RESPONSABLE_INSCRIPTO') {
    // 1 = Responsable Inscripto, 6 = Monotributo (RG 5003 -> Factura A)
    if (condicionReceptorCodigoAfip === 1 || condicionReceptorCodigoAfip === 6) {
      return 'FACTURA_A';
    }
    return 'FACTURA_B';
  }
  return 'FACTURA_C';
}

export function tipoComprobanteLabel(tipo: TipoComprobante | string | null | undefined): string {
  switch (tipo) {
    case 'FACTURA_A': return 'Factura A';
    case 'FACTURA_B': return 'Factura B';
    case 'FACTURA_C': return 'Factura C';
    case 'NOTA_CREDITO_A': return 'Nota de crédito A';
    case 'NOTA_CREDITO_B': return 'Nota de crédito B';
    case 'NOTA_CREDITO_C': return 'Nota de crédito C';
    case 'NOTA_DEBITO_A': return 'Nota de débito A';
    case 'NOTA_DEBITO_B': return 'Nota de débito B';
    case 'NOTA_DEBITO_C': return 'Nota de débito C';
    default: return 'Comprobante';
  }
}

export function medioPagoLabel(medio: MedioPago | string): string {
  switch (medio) {
    case 'EFECTIVO': return 'Efectivo';
    case 'TRANSFERENCIA': return 'Transferencia';
    case 'TARJETA_DEBITO': return 'Tarjeta de débito';
    case 'TARJETA_CREDITO': return 'Tarjeta de crédito';
    case 'MERCADOPAGO': return 'Mercado Pago / QR';
    case 'CHEQUE': return 'Cheque';
    default: return 'Otro';
  }
}

export const MEDIO_PAGO_OPTIONS: { value: MedioPago; label: string }[] = [
  { value: 'EFECTIVO', label: 'Efectivo' },
  { value: 'TRANSFERENCIA', label: 'Transferencia' },
  { value: 'MERCADOPAGO', label: 'Mercado Pago / QR' },
  { value: 'TARJETA_DEBITO', label: 'Tarjeta de débito' },
  { value: 'TARJETA_CREDITO', label: 'Tarjeta de crédito' },
  { value: 'CHEQUE', label: 'Cheque' },
  { value: 'OTRO', label: 'Otro' },
];

export function isMacPlatform(): boolean {
  if (typeof navigator === 'undefined') return false;
  const uaDataPlatform = (navigator as Navigator & { userAgentData?: { platform?: string } }).userAgentData?.platform;
  const source = uaDataPlatform || navigator.platform || navigator.userAgent || '';
  return /mac|iphone|ipad|ipod/i.test(source);
}

export function cleanAuditResumen(text: string): string {
  return text
    .replace(/\bFACTURA_([ABC])\b/g, 'Factura $1')
    .replace(/\bNOTA_CREDITO_([ABC])\b/g, 'Nota de crédito $1')
    .replace(/\bNOTA_DEBITO_([ABC])\b/g, 'Nota de débito $1');
}

export function pluralize(count: number, singular: string, plural: string): string {
  return `${count} ${count === 1 ? singular : plural}`;
}

function buildWaUrl(telefono: string | null | undefined, lines: string[]): string {
  const text = encodeURIComponent(lines.join('\n'));
  let cleanPhone = (telefono ?? '').replace(/\D/g, '');
  if (cleanPhone.length >= 8) {
    if (cleanPhone.startsWith('0')) {
      cleanPhone = cleanPhone.slice(1);
    }
    const arPhone = cleanPhone.startsWith('54') ? cleanPhone : `549${cleanPhone}`;
    return `https://wa.me/${arPhone}?text=${text}`;
  }
  return `https://wa.me/?text=${text}`;
}

export function buildWhatsappShareUrl(params: {
  telefono?: string | null;
  cliente: string;
  comprobante: string;
  total: number;
  cae?: string | null;
  saldoPendiente?: number;
  aliasCbu?: string | null;
  titularCuenta?: string | null;
  enlacePublico?: string | null;
}): string {
  const lines = [
    `Hola ${params.cliente}, te compartimos el comprobante *${params.comprobante}* por un total de *${formatARS(params.total)}*.`,
  ];
  if (params.cae) {
    lines.push(`CAE ARCA: ${params.cae}`);
  }
  if (params.enlacePublico) {
    lines.push(`Ver y descargar comprobante: ${params.enlacePublico}`);
  }
  if (params.saldoPendiente && params.saldoPendiente > 0 && params.aliasCbu) {
    lines.push(
      `Datos para transferencia: *${params.aliasCbu}*${params.titularCuenta ? ` (${params.titularCuenta})` : ''}`
    );
  }
  return buildWaUrl(params.telefono, lines);
}

export function buildWhatsappReminderUrl(params: {
  telefono?: string | null;
  cliente: string;
  referencia: string;
  saldo: number;
  aliasCbu?: string | null;
  titularCuenta?: string | null;
}): string {
  const lines = [
    `Hola ${params.cliente}, te escribimos para recordarte que registrás un saldo pendiente de *${formatARS(params.saldo)}* correspondiente a *${params.referencia}*.`,
  ];
  if (params.aliasCbu) {
    lines.push(
      `Podés abonar por transferencia a: *${params.aliasCbu}*${params.titularCuenta ? ` (Titular: ${params.titularCuenta})` : ''}.`
    );
  }
  lines.push('Si ya realizaste el pago, por favor envianos el comprobante. ¡Muchas gracias!');
  return buildWaUrl(params.telefono, lines);
}

export function buildWhatsappReceiptUrl(params: {
  telefono?: string | null;
  cliente: string;
  reciboId: number;
  facturaNumero: string;
  monto: number;
  medioPago: MedioPago | string;
  saldoRestante?: number;
}): string {
  const nro = `REC-${String(params.reciboId).padStart(8, '0')}`;
  const lines = [
    `Hola ${params.cliente}, confirmamos la recepción de tu pago de *${formatARS(params.monto)}* (${medioPagoLabel(params.medioPago)}) imputado a *${params.facturaNumero}*.`,
    `Recibo N°: ${nro}`,
  ];
  if (params.saldoRestante != null) {
    lines.push(
      params.saldoRestante > 0
        ? `Saldo restante del comprobante: ${formatARS(params.saldoRestante)}`
        : 'Comprobante cancelado en su totalidad. ¡Gracias!'
    );
  }
  return buildWaUrl(params.telefono, lines);
}

export function buildWhatsappQuoteUrl(params: {
  telefono?: string | null;
  cliente: string;
  numero: string;
  total: number;
  validez?: string | null;
  enlacePublico?: string | null;
}): string {
  const lines = [
    `Hola ${params.cliente}, te enviamos el presupuesto *${params.numero}* por un total de *${formatARS(params.total)}*.`,
  ];
  if (params.validez) {
    lines.push(`Válido hasta: ${formatDateAR(params.validez)}`);
  }
  if (params.enlacePublico) {
    lines.push(`Podés verlo, descargar el PDF y confirmarlo online acá: ${params.enlacePublico}`);
  }
  lines.push('Cualquier consulta quedamos a disposición.');
  return buildWaUrl(params.telefono, lines);
}

export function formatMesCorto(ym: string): string {
  // Expects "2026-04" or "Abr 26"
  if (!/^\d{4}-\d{2}$/.test(ym)) return ym;
  const [, m] = ym.split('-');
  const names = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic'];
  const idx = Number(m) - 1;
  return names[idx] ?? ym;
}
