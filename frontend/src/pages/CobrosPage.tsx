import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { motion } from 'motion/react';
import {
  AlertCircle,
  ArrowUpRight,
  BellRing,
  BookOpen,
  Download,
  MessageCircle,
  Plus,
  RefreshCw,
  Search,
  Trash2,
  Wallet,
  X,
} from 'lucide-react';
import { cobrosApi, facturasApi, fetchClientsForExplorer } from '../api/client';
import type {
  Cliente,
  Cobro,
  CuentaCorrienteCliente,
  FacturaVentaListado,
  MedioPago,
} from '../types';
import {
  MEDIO_PAGO_OPTIONS,
  buildWhatsappReceiptUrl,
  buildWhatsappReminderUrl,
  formatARS,
  formatCuit,
  formatDateAR,
  formatDateTimeAR,
  medioPagoLabel,
} from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { ConfirmModal, Modal } from '../components/ui/Modal';
import { EntityExplorerModal } from '../components/ui/EntityExplorerModal';
import { EmptyState, Pagination } from '../components/ui/Pagination';

type CobrosTab = 'COBROS' | 'CUENTA_CORRIENTE';

export function CobrosPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const navigate = useNavigate();
  const { perms, configEmisor } = useAuth();
  const toast = useToast();

  const initialClientParam = searchParams.get('clienteId');
  const [tab, setTab] = useState<CobrosTab>(initialClientParam ? 'CUENTA_CORRIENTE' : 'COBROS');

  // Cobros ledger
  const [cobros, setCobros] = useState<Cobro[]>([]);
  const [page, setPage] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loadingCobros, setLoadingCobros] = useState(true);
  const [filterCliente, setFilterCliente] = useState<Cliente | null>(null);

  // Cuenta corriente
  const [ccClienteId, setCcClienteId] = useState<number | null>(
    initialClientParam ? Number(initialClientParam) : null
  );
  const [ccData, setCcData] = useState<CuentaCorrienteCliente | null>(null);
  const [loadingCc, setLoadingCc] = useState(false);
  const [ccError, setCcError] = useState<string | null>(null);

  useEffect(() => {
    const param = searchParams.get('clienteId');
    if (param) {
      const parsed = Number(param);
      if (Number.isFinite(parsed) && parsed > 0) {
        setCcClienteId(parsed);
        setTab('CUENTA_CORRIENTE');
      }
    }
  }, [searchParams]);

  // Explorer mode
  const [explorerMode, setExplorerMode] = useState<'filter' | 'cc' | null>(null);

  // New Cobro modal
  const [newOpen, setNewOpen] = useState(false);
  const [loadingPending, setLoadingPending] = useState(false);
  const [pendingFacturas, setPendingFacturas] = useState<FacturaVentaListado[]>([]);
  const [selectedFacturaId, setSelectedFacturaId] = useState('');
  const [monto, setMonto] = useState('');
  const [medioPago, setMedioPago] = useState<MedioPago>('TRANSFERENCIA');
  const [referencia, setReferencia] = useState('');
  const [observaciones, setObservaciones] = useState('');
  const [saving, setSaving] = useState(false);

  // Annul confirm
  const [annulTarget, setAnnulTarget] = useState<Cobro | null>(null);
  const [annulling, setAnnulling] = useState(false);

  const loadCobros = useCallback(async () => {
    setLoadingCobros(true);
    try {
      const res = await cobrosApi.listar({
        clienteId: filterCliente?.id,
        pagina: page,
        tamanio: 20,
      });
      setCobros(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
    } catch (err) {
      toast.error('Error al cargar cobros', err instanceof Error ? err.message : undefined);
    } finally {
      setLoadingCobros(false);
    }
  }, [filterCliente, page, toast]);

  useEffect(() => {
    loadCobros();
  }, [loadCobros]);

  const loadCuentaCorriente = useCallback(
    async (clienteId: number) => {
      setLoadingCc(true);
      setCcError(null);
      try {
        const data = await cobrosApi.cuentaCorriente(clienteId);
        setCcData(data);
      } catch (err) {
        const msg = err instanceof Error ? err.message : 'Error al consultar la cuenta corriente';
        setCcError(msg);
        setCcData(null);
        toast.error('No pudimos cargar la cuenta corriente', msg);
      } finally {
        setLoadingCc(false);
      }
    },
    [toast]
  );

  useEffect(() => {
    if (ccClienteId) {
      loadCuentaCorriente(ccClienteId);
    }
  }, [ccClienteId, loadCuentaCorriente]);

  const openNewCobro = async () => {
    setNewOpen(true);
    setLoadingPending(true);
    setPendingFacturas([]);
    setSelectedFacturaId('');
    setMonto('');
    setMedioPago('TRANSFERENCIA');
    setReferencia('');
    setObservaciones('');
    try {
      // estadoCobro='PENDIENTE' ya incluye PENDIENTE y PARCIAL en backend; deduplicamos por id
      const res = await facturasApi.listar({ estado: 'AUTORIZADA', estadoCobro: 'PENDIENTE', pagina: 0, tamanio: 100 });
      const uniqueById = new Map<number, FacturaVentaListado>();
      for (const f of res.contenido) {
        if (f.importeSaldo > 0 && !uniqueById.has(f.id)) {
          uniqueById.set(f.id, f);
        }
      }
      const combined = Array.from(uniqueById.values());
      setPendingFacturas(combined);
      if (combined[0]) {
        setSelectedFacturaId(String(combined[0].id));
        setMonto(String(combined[0].importeSaldo));
      }
    } catch {
      setPendingFacturas([]);
    } finally {
      setLoadingPending(false);
    }
  };

  const selectedPendingFactura = pendingFacturas.find((x) => String(x.id) === selectedFacturaId) ?? null;

  const handleSaveCobro = async (e: React.FormEvent) => {
    e.preventDefault();
    const montoNum = Number(monto);
    if (!selectedFacturaId || !Number.isFinite(montoNum) || montoNum <= 0) {
      toast.warning('Elegí una factura y un monto válido');
      return;
    }
    if (selectedPendingFactura && montoNum > selectedPendingFactura.importeSaldo + 0.005) {
      toast.warning(`El monto no puede superar el saldo pendiente (${formatARS(selectedPendingFactura.importeSaldo)})`);
      return;
    }
    setSaving(true);
    try {
      await cobrosApi.registrar({
        facturaVentaId: Number(selectedFacturaId),
        monto: Number(monto),
        medioPago,
        referencia: referencia.trim() || null,
        observaciones: observaciones.trim() || null,
      });
      toast.success('Cobro registrado correctamente');
      setNewOpen(false);
      loadCobros();
      if (ccClienteId) loadCuentaCorriente(ccClienteId);
    } catch (err) {
      toast.error('No se pudo registrar el cobro', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const handleAnnul = async () => {
    if (!annulTarget) return;
    setAnnulling(true);
    try {
      await cobrosApi.anular(annulTarget.id);
      toast.success('Cobro anulado y saldo recalculado');
      setAnnulTarget(null);
      loadCobros();
      if (ccClienteId) loadCuentaCorriente(ccClienteId);
    } catch (err) {
      toast.error('No se pudo anular el cobro', err instanceof Error ? err.message : undefined);
    } finally {
      setAnnulling(false);
    }
  };

  const fetchClients = useCallback(async ({ query, page: p, size }: { query: string; page: number; size: number }) => {
    const res = await fetchClientsForExplorer(query, p, size);
    return { items: res.contenido, totalPages: res.totalPaginas, totalElements: res.totalElementos };
  }, []);

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5"
    >
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">
            Cobranzas
          </h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Cobros recibidos, pagos parciales y estado de cuenta corriente por cliente.
          </p>
        </div>
        {perms.canRecordPayments && (
          <button
            type="button"
            onClick={openNewCobro}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542]"
          >
            <Plus className="h-4 w-4" />
            Registrar cobro
          </button>
        )}
      </div>

      {/* Mode Switcher */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
          {[
            { key: 'COBROS' as const, label: 'Cobros recibidos', icon: Wallet },
            { key: 'CUENTA_CORRIENTE' as const, label: 'Cuenta corriente', icon: BookOpen },
          ].map((t) => {
            const active = tab === t.key;
            const Icon = t.icon;
            return (
              <button
                key={t.key}
                type="button"
                onClick={() => setTab(t.key)}
                className={`relative inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-[13px] font-medium transition-colors ${
                  active ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
                }`}
              >
                {active && (
                  <motion.span
                    layoutId="cobros-tab-pill"
                    transition={{ type: 'spring', stiffness: 450, damping: 35 }}
                    className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
                  />
                )}
                <Icon className="relative z-10 h-3.5 w-3.5" />
                <span className="relative z-10">{t.label}</span>
              </button>
            );
          })}
        </div>

        {tab === 'COBROS' ? (
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setExplorerMode('filter')}
              className="inline-flex h-9 items-center gap-2 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] text-[#41514B] hover:border-[#C5CCC0]"
            >
              <Search className="h-3.5 w-3.5 text-[#65766F]" />
              <span>{filterCliente ? filterCliente.denominacion : 'Filtrar por cliente'}</span>
            </button>
            {filterCliente && (
              <button
                type="button"
                aria-label="Quitar filtro de cliente"
                onClick={() => {
                  setFilterCliente(null);
                  setPage(0);
                }}
                className="flex h-9 w-9 items-center justify-center rounded-lg border border-[#E2E6DF] bg-white text-[#65766F] hover:bg-[#F5F6F3]"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            )}
          </div>
        ) : (
          <div className="flex flex-wrap items-center gap-2">
            {perms.canRecordPayments && ccData && ccData.saldoPendiente > 0 && (
              <a
                href={buildWhatsappReminderUrl({
                  telefono: ccData.clienteTelefono,
                  cliente: ccData.clienteDenominacion,
                  referencia: 'tu cuenta corriente',
                  saldo: ccData.saldoPendiente,
                  aliasCbu: configEmisor?.aliasCbu,
                  titularCuenta: configEmisor?.titularCuenta,
                })}
                target="_blank"
                rel="noreferrer"
                className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#FDE68A] bg-[#FFFBEB] px-3 text-[13px] font-semibold text-[#B45309] hover:bg-[#FEF3C7]"
              >
                <BellRing className="h-3.5 w-3.5" />
                Recordar saldo por WhatsApp
              </a>
            )}
            <button
              type="button"
              onClick={() => setExplorerMode('cc')}
              className="inline-flex h-9 items-center gap-2 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3.5 text-[13px] font-semibold text-[#0B5542] hover:bg-[#daf0e8]"
            >
              <Search className="h-3.5 w-3.5" />
              <span>{ccData ? `Cambiar cliente (${ccData.clienteDenominacion})` : 'Elegir cliente'}</span>
            </button>
          </div>
        )}
      </div>

      {/* TAB 1: Cobros Ledger */}
      {tab === 'COBROS' && (
        <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
          <div className="table-scroll-container">
            <table className="w-full min-w-[720px] border-collapse text-left">
              <thead>
                <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  <th className="px-4 py-3">Fecha</th>
                  <th className="px-3 py-3">Cliente</th>
                  <th className="px-3 py-3">Comprobante</th>
                  <th className="px-3 py-3">Medio / Referencia</th>
                  <th className="px-3 py-3 text-right">Monto</th>
                  <th className="px-4 py-3 text-right">Acciones</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E2E6DF]/70">
                {loadingCobros ? (
                  Array.from({ length: 5 }).map((_, i) => (
                    <tr key={i}>
                      <td colSpan={6} className="px-4 py-4">
                        <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                      </td>
                    </tr>
                  ))
                ) : cobros.length === 0 ? (
                  <tr>
                    <td colSpan={6}>
                      <EmptyState
                        icon={<Wallet className="h-6 w-6" />}
                        title="Sin cobros registrados"
                        description="Registrá pagos totales o parciales sobre facturas autorizadas."
                      />
                    </td>
                  </tr>
                ) : (
                  cobros.map((c) => (
                    <tr key={c.id} className="hover:bg-[#F9FAF8]">
                      <td className="whitespace-nowrap px-4 py-3.5 text-[13px] text-[#41514B] tabular">
                        {formatDateTimeAR(c.fecha)}
                      </td>
                      <td className="px-3 py-3.5">
                        <button
                          type="button"
                          onClick={() => {
                            setCcClienteId(c.clienteId);
                            setTab('CUENTA_CORRIENTE');
                          }}
                          className="text-left text-[13.5px] font-medium text-[#111A17] hover:text-[#0F6B54] hover:underline"
                        >
                          {c.clienteDenominacion}
                        </button>
                      </td>
                      <td className="whitespace-nowrap px-3 py-3.5">
                        <button
                          type="button"
                          onClick={() => navigate(`/comprobantes?ver=${c.facturaVentaId}`)}
                          className="inline-flex items-center gap-1 text-[13px] font-semibold text-[#0F6B54] tabular hover:underline"
                        >
                          {c.facturaNumero}
                          <ArrowUpRight className="h-3.5 w-3.5" />
                        </button>
                      </td>
                      <td className="px-3 py-3.5 text-[13px]">
                        <div className="font-medium text-[#111A17]">{medioPagoLabel(c.medioPago)}</div>
                        {c.referencia && <div className="text-[11.5px] text-[#65766F]">{c.referencia}</div>}
                      </td>
                      <td className="whitespace-nowrap px-3 py-3.5 text-right text-[13.5px] font-semibold text-[#047857] tabular">
                        {formatARS(c.monto)}
                      </td>
                      <td className="px-4 py-3.5 text-right">
                        <div className="inline-flex items-center justify-end gap-1">
                          <button
                            type="button"
                            title="Descargar Recibo X (PDF)"
                            onClick={() =>
                              cobrosApi
                                .descargarReciboPdf(c.id)
                                .catch((e) => toast.error('Error al descargar recibo', e instanceof Error ? e.message : undefined))
                            }
                            className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F0F2EE] hover:text-[#111A17]"
                          >
                            <Download className="h-4 w-4" />
                          </button>
                          {perms.canRecordPayments && (
                            <button
                              type="button"
                              aria-label="Descargar recibo y enviar por WhatsApp"
                              title="Descargar recibo y enviar por WhatsApp"
                              onClick={async () => {
                                let pdfOk = false;
                                try {
                                  await cobrosApi.descargarReciboPdf(c.id);
                                  pdfOk = true;
                                } catch {
                                  // abrir WhatsApp igual avisando honestamente
                                }
                                const url = buildWhatsappReceiptUrl({
                                  telefono: c.clienteTelefono,
                                  cliente: c.clienteDenominacion,
                                  reciboId: c.id,
                                  facturaNumero: c.facturaNumero,
                                  monto: c.monto,
                                  medioPago: c.medioPago,
                                  saldoRestante: c.facturaSaldoActual,
                                });
                                window.open(url, '_blank', 'noopener,noreferrer');
                                if (pdfOk) {
                                  toast.info('Recibo descargado y WhatsApp abierto');
                                } else {
                                  toast.warning('WhatsApp abierto sin descargar el recibo', 'Podés bajar el PDF manualmente desde el ícono de descarga.');
                                }
                              }}
                              className="rounded-lg p-1.5 text-[#0F6B54] transition hover:bg-[#EBF7F3]"
                            >
                              <MessageCircle className="h-4 w-4" />
                            </button>
                          )}
                          {perms.canAnnulPayments && (
                            <button
                              type="button"
                              onClick={() => setAnnulTarget(c)}
                              aria-label="Anular cobro"
                              title="Anular cobro"
                              className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#FEF2F2] hover:text-[#B91C1C]"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={totalElements}
            pageSize={20}
            onPageChange={setPage}
          />
        </div>
      )}

      {/* TAB 2: Cuenta Corriente por Cliente */}
      {tab === 'CUENTA_CORRIENTE' && (
        <div className="space-y-4">
          {!ccClienteId ? (
            <div className="rounded-2xl border border-[#E2E6DF] bg-white">
              <EmptyState
                icon={<BookOpen className="h-6 w-6" />}
                title="Elegí un cliente para consultar su cuenta corriente"
                description="Vas a ver todas sus facturas, notas de crédito, pagos aplicados y saldo acumulado."
                action={
                  <button
                    type="button"
                    onClick={() => setExplorerMode('cc')}
                    className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
                  >
                    <Search className="h-4 w-4" />
                    Explorar clientes
                  </button>
                }
              />
            </div>
          ) : loadingCc ? (
            <div className="h-64 animate-pulse rounded-2xl border border-[#E2E6DF] bg-white" />
          ) : ccError || !ccData ? (
            <div className="rounded-2xl border border-[#FECACA] bg-white p-8 text-center">
              <AlertCircle className="mx-auto h-7 w-7 text-[#B91C1C]" />
              <p className="mt-2.5 text-[14px] font-semibold text-[#111A17]">No pudimos cargar la cuenta corriente</p>
              {ccError && <p className="mt-1 text-[13px] text-[#65766F]">{ccError}</p>}
              <button
                type="button"
                onClick={() => ccClienteId && loadCuentaCorriente(ccClienteId)}
                className="mt-4 inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
              >
                <RefreshCw className="h-3.5 w-3.5" />
                Reintentar
              </button>
            </div>
          ) : (
            <>
              <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
                <div className="rounded-2xl border border-[#E2E6DF] bg-white p-5">
                  <div className="text-[12.5px] text-[#65766F]">Total facturado</div>
                  <div className="mt-1.5 text-[24px] font-semibold text-[#111A17] tabular">
                    {formatARS(ccData.totalFacturado)}
                  </div>
                  <div className="mt-1 text-[12px] text-[#65766F] tabular">
                    {ccData.clienteDenominacion} · {formatCuit(ccData.clienteCuitCuil)}
                  </div>
                </div>
                <div className="rounded-2xl border border-[#E2E6DF] bg-white p-5">
                  <div className="text-[12.5px] text-[#65766F]">Total cobrado / acreditado</div>
                  <div className="mt-1.5 text-[24px] font-semibold text-[#047857] tabular">
                    {formatARS(ccData.totalCobrado)}
                  </div>
                </div>
                <div className="rounded-2xl border border-[#E2E6DF] bg-white p-5">
                  <div className="text-[12.5px] text-[#65766F]">Saldo pendiente</div>
                  <div
                    className={`mt-1.5 text-[24px] font-semibold tabular ${
                      ccData.saldoPendiente > 0 ? 'text-[#B45309]' : 'text-[#047857]'
                    }`}
                  >
                    {formatARS(ccData.saldoPendiente)}
                  </div>
                </div>
              </div>

              <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
                <div className="table-scroll-container">
                  <table className="w-full min-w-[700px] border-collapse text-left">
                    <thead>
                      <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                        <th className="px-4 py-3">Fecha</th>
                        <th className="px-3 py-3">Comprobante / Movimiento</th>
                        <th className="px-3 py-3 text-right">Debe</th>
                        <th className="px-3 py-3 text-right">Haber</th>
                        <th className="px-4 py-3 text-right">Saldo</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-[#E2E6DF]/70 text-[13px]">
                      {ccData.movimientos.length === 0 ? (
                        <tr>
                          <td colSpan={5} className="px-4 py-10 text-center text-[#65766F]">
                            Este cliente no tiene movimientos registrados.
                          </td>
                        </tr>
                      ) : (
                        ccData.movimientos.map((m, idx) => (
                          <tr key={`${m.tipo}-${m.referenciaId}-${idx}`} className="hover:bg-[#F9FAF8]">
                            <td className="whitespace-nowrap px-4 py-3 text-[#41514B] tabular">
                              {formatDateAR(m.fecha)}
                            </td>
                            <td className="px-3 py-3">
                              <div className="font-medium text-[#111A17]">{m.comprobante}</div>
                              {m.detalle && <div className="text-[11.5px] text-[#65766F]">{m.detalle}</div>}
                            </td>
                            <td className="whitespace-nowrap px-3 py-3 text-right font-medium text-[#111A17] tabular">
                              {m.debe > 0 ? formatARS(m.debe) : '—'}
                            </td>
                            <td className="whitespace-nowrap px-3 py-3 text-right font-medium text-[#047857] tabular">
                              {m.haber > 0 ? formatARS(m.haber) : '—'}
                            </td>
                            <td className="whitespace-nowrap px-4 py-3 text-right font-semibold text-[#111A17] tabular">
                              {formatARS(m.saldoAcumulado)}
                            </td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
              </div>
            </>
          )}
        </div>
      )}

      {/* Register Cobro Modal */}
      <Modal
        open={newOpen}
        onClose={() => !saving && setNewOpen(false)}
        dismissible={!saving}
        title="Registrar cobro"
        subtitle="Imputá un pago total o parcial a una factura autorizada con saldo pendiente."
        size="md"
        footer={
          <>
            <button
              type="button"
              disabled={saving}
              onClick={() => setNewOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B] disabled:opacity-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="cobro-modal-form"
              disabled={saving || loadingPending || pendingFacturas.length === 0}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-50"
            >
              {saving ? 'Registrando...' : 'Confirmar cobro'}
            </button>
          </>
        }
      >
        <form id="cobro-modal-form" onSubmit={handleSaveCobro} className="space-y-4">
          {loadingPending ? (
            <div className="space-y-3 py-2">
              <div className="h-10 animate-pulse rounded-lg bg-[#F0F2EE]" />
              <div className="grid grid-cols-2 gap-3">
                <div className="h-10 animate-pulse rounded-lg bg-[#F0F2EE]" />
                <div className="h-10 animate-pulse rounded-lg bg-[#F0F2EE]" />
              </div>
            </div>
          ) : pendingFacturas.length === 0 ? (
            <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-5 text-center text-[13px] text-[#65766F]">
              ¡Al día! No hay facturas autorizadas con saldo pendiente de cobro.
            </div>
          ) : (
            <>
              <div>
                <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                  Comprobante pendiente
                </label>
                <Select
                  searchable
                  value={selectedFacturaId}
                  onChange={(v) => {
                    setSelectedFacturaId(v);
                    const f = pendingFacturas.find((x) => String(x.id) === v);
                    if (f) setMonto(String(f.importeSaldo));
                  }}
                  options={pendingFacturas.map((f) => ({
                    value: String(f.id),
                    label: `${f.tipoComprobanteCodigoCorto} ${f.numeroComprobante || `#${f.id}`} · ${f.clienteDenominacion}`,
                    sublabel: `Saldo pendiente: ${formatARS(f.importeSaldo)} (Total ${formatARS(f.importeTotal)})`,
                  }))}
                />
              </div>

              <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
                <div>
                  <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Monto ($)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0.01"
                    max={selectedPendingFactura?.importeSaldo}
                    value={monto}
                    onChange={(e) => setMonto(e.target.value)}
                    className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[14px] font-semibold tabular focus:border-[#0F6B54] focus:outline-none"
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Medio de pago</label>
                  <Select
                    value={medioPago}
                    onChange={(v) => setMedioPago(v as MedioPago)}
                    options={MEDIO_PAGO_OPTIONS}
                  />
                </div>
              </div>

              <div>
                <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                  Referencia (opcional)
                </label>
                <input
                  type="text"
                  value={referencia}
                  onChange={(e) => setReferencia(e.target.value)}
                  placeholder="Ej: Nro. operación bancaria, comprobante MP..."
                  className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>

              <div>
                <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                  Observaciones (opcional)
                </label>
                <textarea
                  rows={2}
                  value={observaciones}
                  onChange={(e) => setObservaciones(e.target.value)}
                  className="w-full rounded-lg border border-[#E2E6DF] p-3 text-[13px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
            </>
          )}
        </form>
      </Modal>

      <EntityExplorerModal<Cliente>
        open={explorerMode !== null}
        onClose={() => setExplorerMode(null)}
        title={explorerMode === 'cc' ? 'Consultar cuenta corriente' : 'Filtrar cobros por cliente'}
        searchPlaceholder="Razón social o CUIT..."
        fetchPage={fetchClients}
        getRowKey={(c) => c.id}
        onSelect={(c) => {
          if (explorerMode === 'cc') {
            setCcClienteId(c.id);
            const next = new URLSearchParams(searchParams);
            next.set('clienteId', String(c.id));
            setSearchParams(next, { replace: true });
          } else {
            setFilterCliente(c);
            setPage(0);
          }
        }}
        columns={[
          { key: 'd', header: 'Cliente', render: (c) => <span className="font-medium">{c.denominacion}</span> },
          { key: 'c', header: 'CUIT', render: (c) => <span className="tabular">{formatCuit(c.cuitCuil)}</span> },
        ]}
      />

      <ConfirmModal
        open={annulTarget !== null}
        onClose={() => setAnnulTarget(null)}
        onConfirm={handleAnnul}
        loading={annulling}
        tone="danger"
        title="Anular cobro"
        confirmLabel="Anular cobro"
        description={
          <>
            Vas a anular el cobro de <strong className="tabular">{formatARS(annulTarget?.monto)}</strong> imputado a{' '}
            <strong>{annulTarget?.facturaNumero}</strong>. El saldo de la factura volverá a quedar pendiente.
          </>
        }
      />
    </motion.div>
  );
}
