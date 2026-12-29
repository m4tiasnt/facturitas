import { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import {
  AlertCircle,
  AlertTriangle,
  ArrowRight,
  ArrowUpRight,
  ClipboardList,
  FilePlus2,
  Package,
  RefreshCw,
  TrendingUp,
  Users,
  Wallet,
} from 'lucide-react';
import { dashboardApi } from '../api/client';
import type { DashboardResumen } from '../types';
import {
  formatARS,
  formatARSCompact,
  formatDateAR,
  formatMesCorto,
  pluralize,
} from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { EstadoFacturaPill, FiscalStamp } from '../components/ui/StatusPill';

export function DashboardPage() {
  const navigate = useNavigate();
  const { user, perms } = useAuth();
  const [data, setData] = useState<DashboardResumen | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [hoveredMonth, setHoveredMonth] = useState<number | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await dashboardApi.resumen();
      setData(res);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos cargar el resumen.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const monotributoStats = useMemo(() => {
    if (!data || !perms.canViewMonotributo) return null;
    const isMono = (data.condicionIvaEmisor ?? 'MONOTRIBUTO').toUpperCase() === 'MONOTRIBUTO';
    if (!isMono || !data.topeAnualMonotributo || data.topeAnualMonotributo <= 0) return null;
    const acumulado = Number(data.facturadoUltimos12Meses ?? 0);
    const tope = Number(data.topeAnualMonotributo);
    const pct = Math.max(0, (acumulado / tope) * 100);
    const barPct = Math.min(100, pct);
    const restante = Math.max(0, tope - acumulado);
    const level: 'ok' | 'warn' | 'danger' = pct >= 95 ? 'danger' : pct >= 80 ? 'warn' : 'ok';
    return {
      categoria: data.categoriaMonotributo || '—',
      acumulado,
      tope,
      pct,
      barPct,
      restante,
      level,
    };
  }, [data, perms.canViewMonotributo]);

  const attentionItems = useMemo(() => {
    if (!data) return [];
    const list: { label: string; count: number; to: string; tone: 'danger' | 'warn' | 'info' }[] = [];
    if (data.cantidadRechazadas > 0) {
      list.push({
        label: data.cantidadRechazadas === 1 ? 'comprobante rechazado' : 'comprobantes rechazados',
        count: data.cantidadRechazadas,
        to: '/comprobantes?tab=RECHAZADA',
        tone: 'danger',
      });
    }
    if (data.cantidadBorradores > 0) {
      list.push({
        label: data.cantidadBorradores === 1 ? 'borrador sin autorizar' : 'borradores sin autorizar',
        count: data.cantidadBorradores,
        to: '/comprobantes?tab=BORRADOR',
        tone: 'warn',
      });
    }
    if (data.cantidadPendientesCobro > 0) {
      list.push({
        label: data.cantidadPendientesCobro === 1 ? 'factura por cobrar' : 'facturas por cobrar',
        count: data.cantidadPendientesCobro,
        to: '/comprobantes?tab=POR_COBRAR',
        tone: 'warn',
      });
    }
    if (data.cantidadArticulosStockBajo > 0) {
      list.push({
        label: data.cantidadArticulosStockBajo === 1 ? 'artículo con stock bajo' : 'artículos con stock bajo',
        count: data.cantidadArticulosStockBajo,
        to: '/articulos?stockBajo=1',
        tone: 'danger',
      });
    }
    if (data.cantidadPresupuestosActivos > 0) {
      list.push({
        label: data.cantidadPresupuestosActivos === 1 ? 'presupuesto activo' : 'presupuestos activos',
        count: data.cantidadPresupuestosActivos,
        to: '/presupuestos',
        tone: 'info',
      });
    }
    return list;
  }, [data]);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="h-9 w-56 animate-pulse rounded-lg bg-[#E7EBE4]" />
        <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
          {[0, 1, 2].map((i) => (
            <div key={i} className="h-32 animate-pulse rounded-2xl border border-[#E2E6DF] bg-white" />
          ))}
        </div>
        <div className="h-72 animate-pulse rounded-2xl border border-[#E2E6DF] bg-white" />
      </div>
    );
  }

  if (error || !data) {
    return (
      <div className="rounded-2xl border border-[#FECACA] bg-white p-8 text-center">
        <AlertCircle className="mx-auto h-8 w-8 text-[#B91C1C]" />
        <h2 className="mt-3 text-[16px] font-semibold text-[#111A17]">No pudimos cargar el panel</h2>
        <p className="mt-1 text-[13.5px] text-[#65766F]">{error}</p>
        <button
          type="button"
          onClick={load}
          className="mt-4 inline-flex h-9 items-center gap-2 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          Reintentar
        </button>
      </div>
    );
  }

  const months = data.facturacionMensual ?? [];
  const maxMonthVal = Math.max(1, ...months.map((m) => Math.abs(Number(m.totalFacturado ?? 0))));

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-6"
    >
      {/* Page Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">
            {perms.canViewFinances ? 'Inicio' : `Hola, ${user?.nombre ?? ''}`}
          </h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            {perms.canViewFinances
              ? 'Estado general de facturación, cobranzas e inventario.'
              : 'Pendientes operativos del día y últimos comprobantes.'}
          </p>
        </div>
        {perms.canEmitDocuments && (
          <div className="flex items-center gap-2.5">
            <Link
              to="/presupuestos"
              className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3.5 text-[13px] font-medium text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8]"
            >
              <ClipboardList className="h-4 w-4 text-[#65766F]" />
              Presupuestos
            </Link>
            <Link
              to="/comprobantes/nuevo"
              className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542] active:scale-[0.99]"
            >
              <FilePlus2 className="h-4 w-4" />
              Nuevo comprobante
            </Link>
          </div>
        )}
      </div>

      {/* Actionable Attention Strip */}
      {attentionItems.length > 0 && (
        <div className="flex flex-wrap items-center gap-2 rounded-2xl border border-[#E2E6DF] bg-white px-4 py-3">
          <span className="mr-1 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
            Requiere atención
          </span>
          {attentionItems.map((item) => {
            const pillTone =
              item.tone === 'danger'
                ? 'border-[#FECACA] bg-[#FEF2F2] text-[#B91C1C] hover:bg-[#FEE2E2]'
                : item.tone === 'warn'
                  ? 'border-[#FDE68A] bg-[#FFFBEB] text-[#B45309] hover:bg-[#FEF3C7]'
                  : 'border-[#BFDBFE] bg-[#EFF6FF] text-[#1D4ED8] hover:bg-[#DBEAFE]';
            return (
              <Link
                key={item.to + item.label}
                to={item.to}
                className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-[12.5px] font-medium transition ${pillTone}`}
              >
                <span className="font-bold tabular">{item.count}</span>
                <span>{item.label}</span>
                <ArrowUpRight className="h-3.5 w-3.5" />
              </Link>
            );
          })}
        </div>
      )}

      {/* FINANCIAL SECTION: Only ADMIN & CONTADOR */}
      {perms.canViewFinances ? (
        <>
          <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
            <div className="rounded-2xl border border-[#E2E6DF] bg-white p-5">
              <div className="flex items-center justify-between">
                <span className="text-[12.5px] font-medium text-[#65766F]">Facturado neto este mes</span>
                <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#EBF7F3] text-[#0F6B54]">
                  <TrendingUp className="h-4 w-4" />
                </span>
              </div>
              <div className="mt-3 text-[28px] font-semibold tracking-[-0.025em] text-[#111A17] tabular">
                {formatARS(data.totalFacturadoMesActual)}
              </div>
              <div className="mt-2 flex items-center gap-2 text-[12px] text-[#65766F] tabular">
                <span>{pluralize(data.cantidadAutorizadas, 'autorizado', 'autorizados')}</span>
                <span>·</span>
                <span>Acum. total {formatARSCompact(data.totalFacturadoTotal)}</span>
              </div>
            </div>

            <div className="rounded-2xl border border-[#E2E6DF] bg-white p-5">
              <div className="flex items-center justify-between">
                <span className="text-[12.5px] font-medium text-[#65766F]">Cobrado este mes</span>
                <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#ECFDF5] text-[#047857]">
                  <Wallet className="h-4 w-4" />
                </span>
              </div>
              <div className="mt-3 text-[28px] font-semibold tracking-[-0.025em] text-[#111A17] tabular">
                {formatARS(data.totalCobradoMesActual)}
              </div>
              <div className="mt-2 text-[12px] text-[#65766F]">
                <Link to="/cobros" className="inline-flex items-center gap-1 font-medium text-[#0F6B54] hover:underline">
                  Ver cobranzas <ArrowRight className="h-3 w-3" />
                </Link>
              </div>
            </div>

            <div className="rounded-2xl border border-[#E2E6DF] bg-white p-5">
              <div className="flex items-center justify-between">
                <span className="text-[12.5px] font-medium text-[#65766F]">Saldo por cobrar</span>
                <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-[#FFFBEB] text-[#B45309]">
                  <AlertTriangle className="h-4 w-4" />
                </span>
              </div>
              <div className="mt-3 text-[28px] font-semibold tracking-[-0.025em] text-[#111A17] tabular">
                {formatARS(data.totalPendienteCobro)}
              </div>
              <div className="mt-2 flex items-center justify-between text-[12px] text-[#65766F] tabular">
                <span>{pluralize(data.cantidadPendientesCobro, 'comprobante pendiente', 'comprobantes pendientes')}</span>
                <Link to="/comprobantes?tab=POR_COBRAR" className="font-medium text-[#0F6B54] hover:underline">
                  Ver pendientes
                </Link>
              </div>
            </div>
          </div>

          {/* Chart + Monotributo Meter */}
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
            <div
              className={`rounded-2xl border border-[#E2E6DF] bg-white p-5 ${
                monotributoStats ? 'lg:col-span-8' : 'lg:col-span-12'
              }`}
            >
              <div className="flex items-center justify-between gap-2">
                <div>
                  <h2 className="text-[15px] font-semibold text-[#111A17]">Evolución de facturación</h2>
                  <p className="text-[12.5px] text-[#65766F]">Últimos 6 meses (neto de notas de crédito)</p>
                </div>
                {hoveredMonth !== null && months[hoveredMonth] && (
                  <div className="rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3 py-1 text-right text-[12px]">
                    <span className="font-semibold text-[#0B5542] tabular">
                      {formatARS(months[hoveredMonth].totalFacturado)}
                    </span>
                    <span className="ml-2 text-[#41514B] tabular">
                      ({pluralize(months[hoveredMonth].cantidadFacturas, 'comprobante', 'comprobantes')})
                    </span>
                  </div>
                )}
              </div>

              <div className="mt-6 grid h-48 grid-cols-6 items-end gap-3 pt-4">
                {months.length === 0 ? (
                  <div className="col-span-6 flex h-full items-center justify-center text-[13px] text-[#65766F]">
                    Sin movimientos autorizados en los últimos 6 meses.
                  </div>
                ) : (
                  months.map((m, idx) => {
                    const val = Number(m.totalFacturado ?? 0);
                    const isNeg = val < 0;
                    const heightPct = val === 0 ? 4 : Math.max(8, Math.round((Math.abs(val) / maxMonthVal) * 100));
                    const isLast = idx === months.length - 1;
                    const isHovered = hoveredMonth === idx;
                    return (
                      <div
                        key={m.mes}
                        onMouseEnter={() => setHoveredMonth(idx)}
                        onMouseLeave={() => setHoveredMonth(null)}
                        className="group flex h-full cursor-pointer flex-col items-center justify-end gap-2"
                      >
                        <span
                          className={`text-[11px] font-medium tabular transition-opacity ${
                            isNeg
                              ? 'text-[#B45309] opacity-100'
                              : isHovered || isLast
                                ? 'text-[#111A17] opacity-100'
                                : 'text-[#65766F] opacity-75'
                          }`}
                        >
                          {val !== 0 ? formatARSCompact(val) : '$ 0'}
                        </span>
                        <div className="flex h-32 w-full items-end justify-center">
                          <motion.div
                            initial={{ height: 0 }}
                            animate={{ height: `${heightPct}%` }}
                            transition={{ duration: 0.35, delay: idx * 0.04, ease: [0.16, 1, 0.3, 1] }}
                            className={`w-full max-w-[48px] rounded-t-lg transition-colors ${
                              isNeg
                                ? 'bg-[#F59E0B]/70 group-hover:bg-[#D97706]'
                                : isLast
                                  ? 'bg-[#0F6B54] group-hover:bg-[#0B5542]'
                                  : isHovered
                                    ? 'bg-[#5FD1A8]'
                                    : 'bg-[#DCE8E3]'
                            }`}
                          />
                        </div>
                        <span className="text-[12px] font-medium text-[#65766F]">
                          {formatMesCorto(m.mes)}
                        </span>
                      </div>
                    );
                  })
                )}
              </div>
            </div>

            {monotributoStats && (
              <div className="flex flex-col justify-between rounded-2xl border border-[#E2E6DF] bg-white p-5 lg:col-span-4">
                <div>
                  <div className="flex items-start justify-between gap-3">
                    <h2 className="text-[15px] font-semibold leading-snug text-[#111A17]">Recategorización Monotributo</h2>
                    <span className="shrink-0 whitespace-nowrap rounded-md border border-[#B5DFD2] bg-[#EBF7F3] px-2 py-0.5 text-[11.5px] font-bold text-[#0B5542]">
                      Cat. {monotributoStats.categoria}
                    </span>
                  </div>
                  <p className="mt-0.5 text-[12.5px] text-[#65766F]">
                    Facturación acumulada de los últimos 12 meses
                  </p>

                  <div className="mt-5">
                    <div className="flex items-baseline justify-between">
                      <span className="text-[22px] font-semibold tracking-tight text-[#111A17] tabular">
                        {formatARS(monotributoStats.acumulado)}
                      </span>
                      <span
                        className={`text-[13px] font-bold tabular ${
                          monotributoStats.level === 'danger'
                            ? 'text-[#B91C1C]'
                            : monotributoStats.level === 'warn'
                              ? 'text-[#B45309]'
                              : 'text-[#0F6B54]'
                        }`}
                      >
                        {monotributoStats.pct.toLocaleString('es-AR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })}%
                      </span>
                    </div>

                    <div className="mt-2.5 h-2.5 w-full overflow-hidden rounded-full bg-[#EDF0EA]">
                      <motion.div
                        initial={{ width: 0 }}
                        animate={{ width: `${monotributoStats.barPct}%` }}
                        transition={{ duration: 0.45, ease: [0.16, 1, 0.3, 1] }}
                        className={`h-full rounded-full ${
                          monotributoStats.level === 'danger'
                            ? 'bg-[#B91C1C]'
                            : monotributoStats.level === 'warn'
                              ? 'bg-[#D97706]'
                              : 'bg-[#0F6B54]'
                        }`}
                      />
                    </div>

                    <div className="mt-2.5 text-[12px] text-[#65766F] tabular">
                      Tope anual: {formatARS(monotributoStats.tope)}
                    </div>
                  </div>
                </div>

                <div className="mt-5 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3 text-[12.5px]">
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-[#65766F]">Margen disponible</span>
                    <span className="whitespace-nowrap font-semibold text-[#111A17] tabular">
                      {formatARS(monotributoStats.restante)}
                    </span>
                  </div>
                </div>
              </div>
            )}
          </div>
        </>
      ) : (
        /* OPERATIONAL SHORTCUTS: FACTURADOR & ENCARGADO (no global revenue / Monotributo) */
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
          <Link
            to="/comprobantes/nuevo"
            className="group rounded-2xl border border-[#B5DFD2] bg-[#EBF7F3]/70 p-4 transition hover:bg-[#EBF7F3]"
          >
            <FilePlus2 className="h-5 w-5 text-[#0F6B54]" />
            <div className="mt-3 text-[14.5px] font-semibold text-[#0B5542]">Emitir comprobante</div>
            <div className="mt-0.5 text-[12.5px] text-[#41514B]">Factura rápida o borrador</div>
          </Link>
          <Link
            to="/cobros"
            className="group rounded-2xl border border-[#E2E6DF] bg-white p-4 transition hover:border-[#C5CCC0]"
          >
            <Wallet className="h-5 w-5 text-[#0F6B54]" />
            <div className="mt-3 text-[14.5px] font-semibold text-[#111A17]">Registrar cobro</div>
            <div className="mt-0.5 text-[12.5px] text-[#65766F] tabular">
              {pluralize(data.cantidadPendientesCobro, 'factura con saldo pendiente', 'facturas con saldo pendiente')}
            </div>
          </Link>
          <Link
            to="/clientes"
            className="group rounded-2xl border border-[#E2E6DF] bg-white p-4 transition hover:border-[#C5CCC0]"
          >
            <Users className="h-5 w-5 text-[#0F6B54]" />
            <div className="mt-3 text-[14.5px] font-semibold text-[#111A17]">Clientes</div>
            <div className="mt-0.5 text-[12.5px] text-[#65766F] tabular">
              {data.cantidadClientesActivos} activos en directorio
            </div>
          </Link>
          <Link
            to="/articulos"
            className="group rounded-2xl border border-[#E2E6DF] bg-white p-4 transition hover:border-[#C5CCC0]"
          >
            <Package className="h-5 w-5 text-[#0F6B54]" />
            <div className="mt-3 text-[14.5px] font-semibold text-[#111A17]">Artículos y stock</div>
            <div className="mt-0.5 text-[12.5px] text-[#65766F] tabular">
              {data.cantidadArticulosStockBajo > 0
                ? `${data.cantidadArticulosStockBajo} con stock bajo`
                : `${data.cantidadArticulosActivos} artículos activos`}
            </div>
          </Link>
        </div>
      )}

      {/* Recent Invoices + Top Clients (Top Clients only when financial view enabled) */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        <div
          className={`overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white ${
            perms.canViewFinances ? 'lg:col-span-8' : 'lg:col-span-12'
          }`}
        >
          <div className="flex items-center justify-between border-b border-[#E2E6DF] px-5 py-4">
            <h2 className="text-[15px] font-semibold text-[#111A17]">Últimos comprobantes</h2>
            <Link
              to="/comprobantes"
              className="inline-flex items-center gap-1 text-[12.5px] font-semibold text-[#0F6B54] hover:underline"
            >
              Ver todos <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full border-collapse text-left">
              <thead>
                <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8]">
                  <th className="px-5 py-2.5 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                    Comprobante
                  </th>
                  <th className="px-4 py-2.5 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                    Cliente
                  </th>
                  <th className="px-4 py-2.5 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                    Estado
                  </th>
                  <th className="px-5 py-2.5 text-right text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                    Importe
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E2E6DF]/70">
                {(data.ultimasFacturas ?? []).length === 0 ? (
                  <tr>
                    <td colSpan={4} className="px-5 py-10 text-center text-[13.5px] text-[#65766F]">
                      Sin comprobantes registrados todavía.
                    </td>
                  </tr>
                ) : (
                  data.ultimasFacturas.map((f) => (
                    <tr
                      key={f.id}
                      onClick={() => navigate(`/comprobantes?ver=${f.id}`)}
                      className="cursor-pointer transition-colors hover:bg-[#F9FAF8]"
                    >
                      <td className="whitespace-nowrap px-5 py-3">
                        <div className="flex items-center gap-2.5">
                          <FiscalStamp code={f.tipoComprobanteCodigoCorto} tipo={f.tipoComprobante} />
                          <div>
                            <div className="text-[13px] font-semibold text-[#111A17] tabular">
                              {f.numeroComprobante || `Borrador #${f.id}`}
                            </div>
                            <div className="text-[11.5px] text-[#65766F] tabular">
                              {formatDateAR(f.fechaEmision)}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <div
                          title={f.clienteDenominacion}
                          className="max-w-[200px] truncate text-[13px] font-medium text-[#111A17]"
                        >
                          {f.clienteDenominacion}
                        </div>
                      </td>
                      <td className="whitespace-nowrap px-4 py-3">
                        <EstadoFacturaPill estado={f.estado} />
                      </td>
                      <td className="whitespace-nowrap px-5 py-3 text-right text-[13.5px] font-semibold text-[#111A17] tabular">
                        {formatARS(f.importeTotal)}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        {perms.canViewFinances && (
          <div className="flex flex-col justify-between rounded-2xl border border-[#E2E6DF] bg-white lg:col-span-4">
            <div>
              <div className="flex items-center justify-between border-b border-[#E2E6DF] px-5 py-4">
                <h2 className="text-[15px] font-semibold text-[#111A17]">Principales clientes</h2>
                <Link to="/clientes" className="text-[12.5px] font-semibold text-[#0F6B54] hover:underline">
                  Directorio
                </Link>
              </div>
              <div className="divide-y divide-[#E2E6DF]/70">
                {(data.topClientes ?? []).length === 0 ? (
                  <div className="px-5 py-10 text-center text-[13px] text-[#65766F]">
                    Sin clientes con facturación autorizada aún.
                  </div>
                ) : (
                  data.topClientes.slice(0, 5).map((c) => (
                    <div
                      key={c.clienteId}
                      onClick={() => navigate(`/cobros?clienteId=${c.clienteId}`)}
                      className="flex cursor-pointer items-center justify-between gap-3 px-5 py-3 transition hover:bg-[#F9FAF8]"
                    >
                      <div className="min-w-0">
                        <div title={c.denominacion} className="truncate text-[13px] font-medium text-[#111A17]">
                          {c.denominacion}
                        </div>
                        <div className="text-[11.5px] text-[#65766F] tabular">
                          {c.cantidadFacturas} {c.cantidadFacturas === 1 ? 'comprobante' : 'comprobantes'}
                        </div>
                      </div>
                      <div className="shrink-0 text-[13px] font-semibold text-[#111A17] tabular">
                        {formatARS(c.totalFacturado)}
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>

            <div className="grid grid-cols-2 divide-x divide-[#E2E6DF] border-t border-[#E2E6DF] bg-[#F9FAF8]/70">
              <Link to="/clientes" className="flex items-center gap-2.5 px-4 py-3 hover:bg-[#F5F6F3]">
                <Users className="h-4 w-4 text-[#65766F]" />
                <div>
                  <div className="text-[11px] text-[#65766F]">Clientes activos</div>
                  <div className="text-[14px] font-semibold text-[#111A17] tabular">
                    {data.cantidadClientesActivos}
                  </div>
                </div>
              </Link>
              <Link to="/articulos" className="flex items-center gap-2.5 px-4 py-3 hover:bg-[#F5F6F3]">
                <Package className="h-4 w-4 text-[#65766F]" />
                <div>
                  <div className="text-[11px] text-[#65766F]">Artículos activos</div>
                  <div className="text-[14px] font-semibold text-[#111A17] tabular">
                    {data.cantidadArticulosActivos}
                  </div>
                </div>
              </Link>
            </div>
          </div>
        )}
      </div>
    </motion.div>
  );
}
