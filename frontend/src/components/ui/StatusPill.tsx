import { motion } from 'motion/react';
import type {
  EstadoCobro,
  EstadoFactura,
  EstadoPresupuesto,
  TipoComprobante,
  TipoMovimientoStock,
} from '../../types';

export function FiscalStamp({
  code,
  tipo,
  animate = false,
}: {
  code?: string;
  tipo?: TipoComprobante | string;
  animate?: boolean;
}) {
  const label =
    code ||
    (tipo === 'FACTURA_A'
      ? 'FC A'
      : tipo === 'FACTURA_B'
        ? 'FC B'
        : tipo === 'FACTURA_C'
          ? 'FC C'
          : tipo === 'NOTA_CREDITO_A'
            ? 'NC A'
            : tipo === 'NOTA_CREDITO_B'
              ? 'NC B'
              : tipo === 'NOTA_CREDITO_C'
                ? 'NC C'
                : tipo === 'NOTA_DEBITO_A'
                  ? 'ND A'
                  : tipo === 'NOTA_DEBITO_B'
                    ? 'ND B'
                    : tipo === 'NOTA_DEBITO_C'
                      ? 'ND C'
                      : 'DOC');

  const isNC = label.startsWith('NC');
  const isND = label.startsWith('ND');
  const isPRE = label.startsWith('PRE');

  const colorClass = isNC
    ? 'border-[#F59E0B] bg-[#FFFBEB] text-[#B45309]'
    : isND
      ? 'border-[#3B82F6] bg-[#EFF6FF] text-[#1D4ED8]'
      : isPRE
        ? 'border-[#65766F] bg-[#F5F6F3] text-[#41514B]'
        : 'border-[#0F6B54] bg-[#EBF7F3] text-[#0B5542]';

  if (animate) {
    return (
      <motion.span
        initial={{ scale: 1.24, opacity: 0.4, rotate: -3 }}
        animate={{ scale: 1, opacity: 1, rotate: 0 }}
        transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
        className={`fiscal-stamp ${colorClass}`}
      >
        {label}
      </motion.span>
    );
  }

  return <span className={`fiscal-stamp ${colorClass}`}>{label}</span>;
}

export function EstadoFacturaPill({ estado }: { estado: EstadoFactura }) {
  const cfg: Record<EstadoFactura, { label: string; dot: string; cls: string }> = {
    AUTORIZADA: {
      label: 'Autorizada',
      dot: 'bg-[#047857]',
      cls: 'bg-[#ECFDF5] text-[#047857] border-[#A7F3D0]',
    },
    BORRADOR: {
      label: 'Borrador',
      dot: 'bg-[#65766F]',
      cls: 'bg-[#F5F6F3] text-[#41514B] border-[#E2E6DF]',
    },
    EN_PROCESO: {
      label: 'Procesando',
      dot: 'bg-[#1D4ED8]',
      cls: 'bg-[#EFF6FF] text-[#1D4ED8] border-[#BFDBFE]',
    },
    RECHAZADA: {
      label: 'Rechazada',
      dot: 'bg-[#B91C1C]',
      cls: 'bg-[#FEF2F2] text-[#B91C1C] border-[#FECACA]',
    },
    ANULADA: {
      label: 'Anulada',
      dot: 'bg-[#65766F]',
      cls: 'bg-[#F5F6F3] text-[#65766F] border-[#E2E6DF] line-through',
    },
  };
  const item = cfg[estado] ?? cfg.BORRADOR;
  return (
    <span className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11.5px] font-semibold ${item.cls}`}>
      <span className={`h-1.5 w-1.5 rounded-full ${item.dot}`} />
      {item.label}
    </span>
  );
}

export function EstadoCobroPill({
  estado,
  hideWhenPaid = false,
}: {
  estado: EstadoCobro;
  hideWhenPaid?: boolean;
}) {
  if (estado === 'NO_APLICA' || (hideWhenPaid && estado === 'COBRADA')) return null;
  const cfg: Record<Exclude<EstadoCobro, 'NO_APLICA'>, { label: string; cls: string }> = {
    COBRADA: { label: 'Cobrada', cls: 'bg-[#ECFDF5] text-[#047857] border-[#A7F3D0]' },
    PARCIAL: { label: 'Parcial', cls: 'bg-[#FFFBEB] text-[#B45309] border-[#FDE68A]' },
    PENDIENTE: { label: 'Por cobrar', cls: 'bg-[#FFFBEB] text-[#B45309] border-[#FDE68A]' },
    ACREDITADA: { label: 'Acreditada', cls: 'bg-[#EFF6FF] text-[#1D4ED8] border-[#BFDBFE]' },
  };
  const item = cfg[estado];
  if (!item) return null;
  return (
    <span className={`inline-flex items-center rounded-full border px-2 py-0.5 text-[11px] font-medium ${item.cls}`}>
      {item.label}
    </span>
  );
}

export function EstadoPresupuestoPill({ estado }: { estado: EstadoPresupuesto }) {
  const cfg: Record<EstadoPresupuesto, { label: string; cls: string }> = {
    BORRADOR: { label: 'Borrador', cls: 'bg-[#F5F6F3] text-[#41514B] border-[#E2E6DF]' },
    ENVIADO: { label: 'Enviado', cls: 'bg-[#EFF6FF] text-[#1D4ED8] border-[#BFDBFE]' },
    ACEPTADO: { label: 'Aceptado', cls: 'bg-[#ECFDF5] text-[#047857] border-[#A7F3D0]' },
    FACTURADO: { label: 'Facturado', cls: 'bg-[#EBF7F3] text-[#0B5542] border-[#B5DFD2]' },
    VENCIDO: { label: 'Vencido', cls: 'bg-[#FFFBEB] text-[#B45309] border-[#FDE68A]' },
    RECHAZADO: { label: 'Rechazado', cls: 'bg-[#FEF2F2] text-[#B91C1C] border-[#FECACA]' },
  };
  const item = cfg[estado] ?? cfg.BORRADOR;
  return (
    <span className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11.5px] font-semibold ${item.cls}`}>
      {item.label}
    </span>
  );
}

export function TipoMovimientoStockPill({ tipo }: { tipo: TipoMovimientoStock }) {
  const cfg: Record<TipoMovimientoStock, { label: string; cls: string }> = {
    INGRESO: { label: 'Ingreso', cls: 'bg-[#ECFDF5] text-[#047857] border-[#A7F3D0]' },
    DEVOLUCION_NC: { label: 'Dev. NC', cls: 'bg-[#EFF6FF] text-[#1D4ED8] border-[#BFDBFE]' },
    VENTA: { label: 'Venta', cls: 'bg-[#FFFBEB] text-[#B45309] border-[#FDE68A]' },
    EGRESO: { label: 'Egreso', cls: 'bg-[#FEF2F2] text-[#B91C1C] border-[#FECACA]' },
    AJUSTE: { label: 'Ajuste', cls: 'bg-[#F5F6F3] text-[#41514B] border-[#E2E6DF]' },
  };
  const item = cfg[tipo] ?? cfg.AJUSTE;
  return (
    <span className={`inline-flex items-center rounded-full border px-2 py-0.5 text-[11px] font-semibold ${item.cls}`}>
      {item.label}
    </span>
  );
}
