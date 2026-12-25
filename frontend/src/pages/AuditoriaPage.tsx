import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'motion/react';
import {
  ArrowUpRight,
  Calendar,
  ChevronDown,
  Download,
  Filter,
  Search,
  ShieldAlert,
  X,
} from 'lucide-react';
import { auditoriaApi } from '../api/client';
import type { AuditoriaEvento, SeveridadAuditoria } from '../types';
import {
  cleanAuditResumen,
  formatARS,
  formatDateAR,
  formatDateTimeAR,
  formatNumber,
  medioPagoLabel,
  toIsoDate,
} from '../utils/format';
import { rolShortLabel } from '../utils/permissions';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { EmptyState, Pagination } from '../components/ui/Pagination';

type SevTab = 'TODOS' | SeveridadAuditoria;

const SEV_TABS: { key: SevTab; label: string }[] = [
  { key: 'TODOS', label: 'Todos' },
  { key: 'CRITICO', label: 'Críticos' },
  { key: 'IMPORTANTE', label: 'Importantes' },
];

const MODULO_OPTIONS = [
  { value: '', label: 'Todos los módulos' },
  { value: 'COMPROBANTES', label: 'Comprobantes' },
  { value: 'PRESUPUESTOS', label: 'Presupuestos' },
  { value: 'COBRANZAS', label: 'Cobranzas' },
  { value: 'CLIENTES', label: 'Clientes' },
  { value: 'ARTICULOS', label: 'Artículos' },
  { value: 'STOCK', label: 'Stock' },
  { value: 'PRECIOS', label: 'Precios' },
  { value: 'CONFIGURACION', label: 'Configuración fiscal' },
  { value: 'USUARIOS', label: 'Usuarios' },
  { value: 'ACCESO', label: 'Accesos' },
];

const MODULO_LABELS: Record<string, string> = {
  COMPROBANTES: 'Comprobantes',
  COBRANZAS: 'Cobranzas',
  STOCK: 'Stock',
  PRECIOS: 'Precios',
  CLIENTES: 'Clientes',
  ARTICULOS: 'Artículos',
  PRESUPUESTOS: 'Presupuestos',
  CONFIGURACION: 'Configuración fiscal',
  USUARIOS: 'Usuarios',
  ACCESO: 'Accesos',
};

const DIFF_FIELD_LABELS: Record<string, string> = {
  razonSocial: 'Razón social',
  cuit: 'CUIT',
  condicionIva: 'Condición IVA',
  categoriaMonotributo: 'Categoría Monotributo',
  topeAnualMonotributo: 'Tope anual Monotributo',
  aliasCbu: 'Alias / CBU',
  rol: 'Rol',
  activo: 'Estado',
  porcentaje: 'Porcentaje aplicado',
  redondeo: 'Múltiplo de redondeo',
  articulosAfectados: 'Artículos afectados',
  stockAnterior: 'Stock anterior',
  stockPosterior: 'Stock posterior',
  motivo: 'Motivo',
  cae: 'CAE',
  importeTotal: 'Importe total',
  monto: 'Monto',
  medioPago: 'Medio de pago',
  saldoRestante: 'Saldo restante',
  notaCreditoId: 'ID nota de crédito',
  cobroId: 'ID cobro',
  tipo: 'Tipo',
  periodo: 'Período',
  cantidad: 'Cantidad generada',
  frecuencia: 'Frecuencia',
  diaEmision: 'Día de emisión',
  cliente: 'Cliente',
  numero: 'Número',
  estadoAnterior: 'Estado anterior',
  estadoNuevo: 'Estado nuevo',
  comentario: 'Comentario del cliente',
};

const ARS_DIFF_KEYS = new Set(['importeTotal', 'monto', 'saldoRestante', 'topeAnualMonotributo']);
const NUMBER_DIFF_KEYS = new Set(['stockAnterior', 'stockPosterior', 'redondeo']);

function formatDiffValue(key: string, value: unknown): string {
  if (value === null || value === undefined || value === '') return '—';
  if (typeof value === 'boolean') return value ? 'Sí' : 'No';
  if (key === 'activo' && (value === 'true' || value === 'false')) {
    return value === 'true' ? 'Activo' : 'Inactivo';
  }
  if (key === 'medioPago' && typeof value === 'string') {
    return medioPagoLabel(value);
  }
  if (key === 'rol' && typeof value === 'string') {
    return rolShortLabel(value);
  }
  if (key === 'porcentaje' && (typeof value === 'number' || !Number.isNaN(Number(value)))) {
    return `${formatNumber(Number(value))}%`;
  }
  if (ARS_DIFF_KEYS.has(key) && (typeof value === 'number' || !Number.isNaN(Number(value)))) {
    return formatARS(Number(value));
  }
  if (NUMBER_DIFF_KEYS.has(key) && (typeof value === 'number' || !Number.isNaN(Number(value)))) {
    return formatNumber(Number(value));
  }
  return cleanAuditResumen(String(value));
}

function formatCompactTimestamp(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '—';
  const now = new Date();
  const hh = String(date.getHours()).padStart(2, '0');
  const mm = String(date.getMinutes()).padStart(2, '0');
  const sameDay =
    date.getFullYear() === now.getFullYear() &&
    date.getMonth() === now.getMonth() &&
    date.getDate() === now.getDate();
  if (sameDay) return `Hoy ${hh}:${mm}`;
  const dd = String(date.getDate()).padStart(2, '0');
  const mo = String(date.getMonth() + 1).padStart(2, '0');
  return `${dd}/${mo} ${hh}:${mm}`;
}

function parseDetalle(json: string | null): Record<string, unknown> | null {
  if (!json) return null;
  try {
    const parsed = JSON.parse(json);
    if (parsed && typeof parsed === 'object' && !Array.isArray(parsed) && Object.keys(parsed).length > 0) {
      return parsed as Record<string, unknown>;
    }
    return null;
  } catch {
    return null;
  }
}

export function AuditoriaPage() {
  const navigate = useNavigate();
  const toast = useToast();

  const [sevTab, setSevTab] = useState<SevTab>('TODOS');
  const [modulo, setModulo] = useState('');
  const [search, setSearch] = useState('');
  const [debounced, setDebounced] = useState('');
  const [fechaDesde, setFechaDesde] = useState('');
  const [fechaHasta, setFechaHasta] = useState('');
  const [page, setPage] = useState(0);

  const [filtersOpen, setFiltersOpen] = useState(false);
  const filterRef = useRef<HTMLDivElement>(null);

  const [rows, setRows] = useState<AuditoriaEvento[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);
  const [expandedId, setExpandedId] = useState<number | null>(null);
  const [exporting, setExporting] = useState(false);

  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      if (filterRef.current && !filterRef.current.contains(e.target as Node)) setFiltersOpen(false);
    };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, []);

  useEffect(() => {
    const t = setTimeout(() => {
      setDebounced(search.trim());
      setPage(0);
    }, 240);
    return () => clearTimeout(t);
  }, [search]);

  const queryObj = useMemo(
    () => ({
      modulo: modulo || undefined,
      severidad: sevTab === 'TODOS' ? undefined : sevTab,
      fechaDesde: fechaDesde || undefined,
      fechaHasta: fechaHasta || undefined,
      busqueda: debounced || undefined,
      pagina: page,
      tamanio: 25,
    }),
    [modulo, sevTab, fechaDesde, fechaHasta, debounced, page]
  );

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await auditoriaApi.listar(queryObj);
      setRows(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
    } catch (err) {
      toast.error('Error al cargar el registro de auditoría', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [queryObj, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const activeFilterCount = (modulo ? 1 : 0) + (fechaDesde || fechaHasta ? 1 : 0);

  const clearFilters = () => {
    setModulo('');
    setFechaDesde('');
    setFechaHasta('');
    setPage(0);
  };

  const applyPreset = (preset: 'hoy' | '7d' | 'mes') => {
    const now = new Date();
    if (preset === 'hoy') {
      const iso = toIsoDate(now);
      setFechaDesde(iso);
      setFechaHasta(iso);
    } else if (preset === '7d') {
      const d = new Date(now);
      d.setDate(d.getDate() - 6);
      setFechaDesde(toIsoDate(d));
      setFechaHasta(toIsoDate(now));
    } else {
      const start = new Date(now.getFullYear(), now.getMonth(), 1);
      setFechaDesde(toIsoDate(start));
      setFechaHasta(toIsoDate(now));
    }
    setPage(0);
  };

  const handleExport = async () => {
    setExporting(true);
    try {
      await auditoriaApi.exportarCsv(queryObj);
      toast.success('Auditoría exportada en CSV');
    } catch (err) {
      toast.error('No se pudo exportar la auditoría', err instanceof Error ? err.message : undefined);
    } finally {
      setExporting(false);
    }
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5"
    >
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">Auditoría</h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Actividad reciente del sistema, autorizaciones ARCA y cambios sensibles.
          </p>
        </div>
        <button
          type="button"
          disabled={exporting}
          onClick={handleExport}
          className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3.5 text-[13px] font-medium text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8] disabled:opacity-50"
        >
          <Download className="h-4 w-4 text-[#65766F]" />
          {exporting ? 'Exportando...' : 'Exportar CSV'}
        </button>
      </div>

      {/* Single Unified Toolbar (matches Comprobantes grammar) */}
      <div className="space-y-2.5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
            {SEV_TABS.map((t) => {
              const active = sevTab === t.key;
              return (
                <button
                  key={t.key}
                  type="button"
                  onClick={() => {
                    setSevTab(t.key);
                    setPage(0);
                  }}
                  className={`relative rounded-lg px-3 py-1.5 text-[13px] font-medium transition-colors ${
                    active ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="auditoria-sev-pill"
                      transition={{ type: 'spring', stiffness: 450, damping: 35 }}
                      className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
                    />
                  )}
                  <span className="relative z-10">{t.label}</span>
                </button>
              );
            })}
          </div>

          <div className="flex flex-1 items-center justify-end gap-2 sm:flex-initial">
            <div className="relative w-full min-w-[220px] sm:w-80">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Usuario, comprobante o detalle..."
                className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white pl-9 pr-8 text-[13px] text-[#111A17] placeholder:text-[#65766F] focus:border-[#0F6B54] focus:outline-none"
              />
              {search && (
                <button
                  type="button"
                  onClick={() => setSearch('')}
                  aria-label="Limpiar búsqueda"
                  className="absolute right-2 top-1/2 -translate-y-1/2 text-[#65766F]"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              )}
            </div>

            <div ref={filterRef} className="relative">
              <button
                type="button"
                onClick={() => setFiltersOpen((v) => !v)}
                className={`inline-flex h-9 items-center gap-1.5 rounded-lg border px-3 text-[13px] font-medium transition ${
                  activeFilterCount > 0 || filtersOpen
                    ? 'border-[#0F6B54] bg-[#EBF7F3] text-[#0B5542]'
                    : 'border-[#E2E6DF] bg-white text-[#41514B] hover:border-[#C5CCC0]'
                }`}
              >
                <Filter className="h-3.5 w-3.5" />
                <span>Filtros</span>
                {activeFilterCount > 0 && (
                  <span className="flex h-4.5 min-w-[18px] items-center justify-center rounded-full bg-[#0F6B54] px-1 text-[11px] font-bold text-white tabular">
                    {activeFilterCount}
                  </span>
                )}
              </button>

              <AnimatePresence>
                {filtersOpen && (
                  <motion.div
                    initial={{ opacity: 0, y: -6, scale: 0.98 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    exit={{ opacity: 0, y: -6, scale: 0.98 }}
                    transition={{ duration: 0.15 }}
                    className="absolute right-0 z-40 mt-2 w-[330px] max-w-[92vw] rounded-2xl border border-[#E2E6DF] bg-white p-4 shadow-2xl shadow-black/15"
                  >
                    <div className="mb-3 flex items-center justify-between">
                      <span className="text-[13px] font-semibold text-[#111A17]">Filtrar actividad</span>
                      {activeFilterCount > 0 && (
                        <button
                          type="button"
                          onClick={clearFilters}
                          className="text-[12px] font-medium text-[#0F6B54] hover:underline"
                        >
                          Limpiar
                        </button>
                      )}
                    </div>

                    <div className="space-y-3.5">
                      <div>
                        <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Módulo</label>
                        <Select
                          size="sm"
                          value={modulo}
                          onChange={(v) => {
                            setModulo(v);
                            setPage(0);
                          }}
                          options={MODULO_OPTIONS}
                        />
                      </div>

                      <div>
                        <label className="mb-1.5 flex items-center gap-1.5 text-[12px] font-medium text-[#41514B]">
                          <Calendar className="h-3.5 w-3.5 text-[#65766F]" />
                          Período
                        </label>
                        <div className="mb-2 flex flex-wrap gap-1.5">
                          {[
                            { id: 'hoy' as const, label: 'Hoy' },
                            { id: '7d' as const, label: '7 días' },
                            { id: 'mes' as const, label: 'Este mes' },
                          ].map((p) => (
                            <button
                              key={p.id}
                              type="button"
                              onClick={() => applyPreset(p.id)}
                              className="rounded-md border border-[#E2E6DF] bg-[#F9FAF8] px-2.5 py-1 text-[11.5px] font-medium text-[#41514B] hover:border-[#B5DFD2] hover:bg-[#EBF7F3] hover:text-[#0B5542]"
                            >
                              {p.label}
                            </button>
                          ))}
                        </div>
                        <div className="grid grid-cols-2 gap-2">
                          <input
                            type="date"
                            aria-label="Fecha desde"
                            value={fechaDesde}
                            onChange={(e) => {
                              setFechaDesde(e.target.value);
                              setPage(0);
                            }}
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-[12px] text-[#111A17] tabular focus:border-[#0F6B54] focus:outline-none"
                          />
                          <input
                            type="date"
                            aria-label="Fecha hasta"
                            value={fechaHasta}
                            onChange={(e) => {
                              setFechaHasta(e.target.value);
                              setPage(0);
                            }}
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-[12px] text-[#111A17] tabular focus:border-[#0F6B54] focus:outline-none"
                          />
                        </div>
                      </div>

                      <div className="flex justify-end pt-1">
                        <button
                          type="button"
                          onClick={() => setFiltersOpen(false)}
                          className="h-8 rounded-lg bg-[#0F6B54] px-3.5 text-[12.5px] font-semibold text-white hover:bg-[#0B5542]"
                        >
                          Aplicar
                        </button>
                      </div>
                    </div>
                  </motion.div>
                )}
              </AnimatePresence>
            </div>
          </div>
        </div>

        {activeFilterCount > 0 && (
          <div className="flex flex-wrap items-center gap-1.5">
            {modulo && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542]">
                Módulo: {MODULO_LABELS[modulo] ?? modulo}
                <button
                  type="button"
                  onClick={() => {
                    setModulo('');
                    setPage(0);
                  }}
                  aria-label="Quitar filtro módulo"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
            {(fechaDesde || fechaHasta) && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542] tabular">
                {fechaDesde ? formatDateAR(fechaDesde) : '…'} → {fechaHasta ? formatDateAR(fechaHasta) : '…'}
                <button
                  type="button"
                  onClick={() => {
                    setFechaDesde('');
                    setFechaHasta('');
                    setPage(0);
                  }}
                  aria-label="Quitar filtro período"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
          </div>
        )}
      </div>

      {/* Calm, Scannable 4-Column Activity Ledger */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[740px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="w-36 px-5 py-3">Fecha</th>
                <th className="px-3 py-3">Actividad</th>
                <th className="w-36 px-3 py-3">Módulo</th>
                <th className="w-28 px-5 py-3 text-right">Cambios</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 7 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={4} className="px-5 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={4}>
                    <EmptyState
                      icon={<ShieldAlert className="h-6 w-6" />}
                      title="Sin eventos registrados"
                      description="No encontramos actividad con los filtros seleccionados."
                    />
                  </td>
                </tr>
              ) : (
                rows.map((ev) => {
                  const detailObj = parseDetalle(ev.detalleJson);
                  const isExpanded = expandedId === ev.id && detailObj !== null;
                  const isInvoiceLink = ev.entidadTipo === 'FACTURA_VENTA' && ev.entidadId != null;

                  const dotColor =
                    ev.severidad === 'CRITICO'
                      ? 'bg-[#B91C1C]'
                      : ev.severidad === 'IMPORTANTE'
                        ? 'bg-[#0F6B54]'
                        : 'bg-[#CBD5CE]';

                  return (
                    <React.Fragment key={ev.id}>
                      <tr className="hover:bg-[#F9FAF8]">
                        <td
                          title={formatDateTimeAR(ev.fecha)}
                          className="whitespace-nowrap px-5 py-3 text-[12.5px] text-[#65766F] tabular"
                        >
                          {formatCompactTimestamp(ev.fecha)}
                        </td>
                        <td className="px-3 py-3">
                          <div className="flex items-start gap-2.5">
                            <span
                              title={ev.severidad === 'CRITICO' ? 'Evento crítico' : ev.severidad === 'IMPORTANTE' ? 'Evento importante' : 'Informativo'}
                              className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${dotColor}`}
                            />
                            <div className="min-w-0">
                              <div className="text-[13.5px] text-[#111A17]">
                                {cleanAuditResumen(ev.resumen)}
                              </div>
                              <div className="mt-0.5 flex flex-wrap items-center gap-x-2 gap-y-0.5 text-[12px] text-[#65766F]">
                                <span className="font-medium text-[#41514B]">@{ev.usuarioNombre}</span>
                                {ev.usuarioRol && <span>· {rolShortLabel(ev.usuarioRol)}</span>}
                                {ev.referencia && (
                                  <>
                                    <span>·</span>
                                    {isInvoiceLink ? (
                                      <button
                                        type="button"
                                        onClick={() => navigate(`/comprobantes?ver=${ev.entidadId}`)}
                                        className="inline-flex items-center gap-0.5 font-semibold text-[#0F6B54] tabular hover:underline"
                                      >
                                        {ev.referencia}
                                        <ArrowUpRight className="h-3 w-3" />
                                      </button>
                                    ) : (
                                      <span className="mono-code text-[11.5px]">{ev.referencia}</span>
                                    )}
                                  </>
                                )}
                              </div>
                            </div>
                          </div>
                        </td>
                        <td className="whitespace-nowrap px-3 py-3 text-[12.5px] font-medium text-[#41514B]">
                          {MODULO_LABELS[ev.modulo] ?? ev.modulo}
                        </td>
                        <td className="whitespace-nowrap px-5 py-3 text-right">
                          {detailObj ? (
                            <button
                              type="button"
                              onClick={() => setExpandedId(isExpanded ? null : ev.id)}
                              className="inline-flex items-center gap-1 rounded-lg px-2 py-1 text-[12px] font-medium text-[#0F6B54] hover:bg-[#EBF7F3]"
                            >
                              <span>{isExpanded ? 'Ocultar' : 'Detalle'}</span>
                              <ChevronDown
                                className={`h-3.5 w-3.5 transition-transform ${isExpanded ? 'rotate-180' : ''}`}
                              />
                            </button>
                          ) : (
                            <span className="text-[12px] text-[#C5CCC0]">—</span>
                          )}
                        </td>
                      </tr>

                      {isExpanded && detailObj && (
                        <tr className="bg-[#F9FAF8]/90">
                          <td colSpan={4} className="px-6 py-3">
                            <div className="grid grid-cols-1 gap-2 rounded-xl border border-[#E2E6DF] bg-white p-3.5 sm:grid-cols-2 lg:grid-cols-3">
                              {Object.entries(detailObj).map(([k, v]) => {
                                const label = DIFF_FIELD_LABELS[k] ?? k;
                                const isDiff =
                                  v !== null &&
                                  typeof v === 'object' &&
                                  'antes' in (v as Record<string, unknown>) &&
                                  'despues' in (v as Record<string, unknown>);
                                return (
                                  <div
                                    key={k}
                                    className="rounded-lg border border-[#E2E6DF]/80 bg-[#F9FAF8] px-3 py-2 text-[12.5px]"
                                  >
                                    <div className="text-[11px] font-medium text-[#65766F]">{label}</div>
                                    {isDiff ? (
                                      <div className="mt-0.5 flex flex-wrap items-center gap-1.5 tabular">
                                        <span className="text-[#65766F] line-through">
                                          {formatDiffValue(k, (v as { antes: unknown }).antes)}
                                        </span>
                                        <span className="text-[#93ABA2]">→</span>
                                        <span className="font-semibold text-[#0B5542]">
                                          {formatDiffValue(k, (v as { despues: unknown }).despues)}
                                        </span>
                                      </div>
                                    ) : (
                                      <div className="mt-0.5 font-semibold text-[#111A17] tabular">
                                        {formatDiffValue(k, v)}
                                      </div>
                                    )}
                                  </div>
                                );
                              })}
                            </div>
                          </td>
                        </tr>
                      )}
                    </React.Fragment>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
        <Pagination
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          pageSize={25}
          onPageChange={setPage}
        />
      </div>
    </motion.div>
  );
}
