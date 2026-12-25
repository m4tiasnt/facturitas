import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'motion/react';
import {
  AlertCircle,
  Ban,
  BellRing,
  BookOpen,
  Calendar,
  CalendarClock,
  Check,
  ChevronDown,
  Copy,
  Download,
  FilePlus2,
  FileSpreadsheet,
  FileText,
  Filter,
  History,
  Link2,
  MessageCircle,
  Pencil,
  Repeat,
  RotateCcw,
  Search,
  Send,
  Trash2,
  Wallet,
  X,
} from 'lucide-react';
import {
  abonosApi,
  auditoriaApi,
  cobrosApi,
  facturasApi,
  fetchClientsExplorerPage,
  puntosVentaApi,
  reportesApi,
  type FacturasQuery,
} from '../api/client';
import type {
  AuditoriaEvento,
  Cliente,
  Cobro,
  EstadoFactura,
  FacturaVenta,
  FacturaVentaListado,
  MedioPago,
  PuntoVenta,
  TipoComprobante,
} from '../types';
import {
  buildWhatsappReceiptUrl,
  buildWhatsappReminderUrl,
  buildWhatsappShareUrl,
  cleanAuditResumen,
  formatARS,
  formatCuit,
  formatDateAR,
  formatDateTimeAR,
  formatNumber,
  formatPtoVta,
  MEDIO_PAGO_OPTIONS,
  medioPagoLabel,
  pluralize,
  tipoComprobanteLabel,
  toIsoDate,
} from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { EntityExplorerModal } from '../components/ui/EntityExplorerModal';
import { ConfirmModal, Modal } from '../components/ui/Modal';
import { SlideOver } from '../components/ui/SlideOver';
import { CopyButton } from '../components/ui/CopyButton';
import { EmptyState, Pagination } from '../components/ui/Pagination';
import { EstadoCobroPill, EstadoFacturaPill, FiscalStamp } from '../components/ui/StatusPill';
import { LibroIvaModal } from '../components/comprobantes/LibroIvaModal';
import { AbonosSection } from '../components/comprobantes/AbonosSection';
import { SharePublicLinkModal } from '../components/ui/SharePublicLinkModal';

type StatusTab = 'TODOS' | 'POR_COBRAR' | 'AUTORIZADA' | 'BORRADOR' | 'RECHAZADA';

const STATUS_TABS: { key: StatusTab; label: string }[] = [
  { key: 'TODOS', label: 'Todos' },
  { key: 'POR_COBRAR', label: 'Por cobrar' },
  { key: 'AUTORIZADA', label: 'Autorizados' },
  { key: 'BORRADOR', label: 'Borradores' },
  { key: 'RECHAZADA', label: 'Rechazados' },
];

const TIPO_OPTIONS = [
  { value: '', label: 'Todos los tipos' },
  { value: 'FACTURA_A', label: 'Factura A' },
  { value: 'FACTURA_B', label: 'Factura B' },
  { value: 'FACTURA_C', label: 'Factura C' },
  { value: 'NOTA_CREDITO_A', label: 'Nota de crédito A' },
  { value: 'NOTA_CREDITO_B', label: 'Nota de crédito B' },
  { value: 'NOTA_CREDITO_C', label: 'Nota de crédito C' },
  { value: 'NOTA_DEBITO_A', label: 'Nota de débito A' },
  { value: 'NOTA_DEBITO_B', label: 'Nota de débito B' },
  { value: 'NOTA_DEBITO_C', label: 'Nota de débito C' },
];

export function ComprobantesPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const { perms, configEmisor } = useAuth();
  const toast = useToast();

  const [section, setSection] = useState<'COMPROBANTES' | 'ABONOS'>(
    searchParams.get('vista') === 'abonos' ? 'ABONOS' : 'COMPROBANTES'
  );
  const [pendingAbonosCount, setPendingAbonosCount] = useState(0);
  const [libroIvaOpen, setLibroIvaOpen] = useState(
    perms.canViewFinances && searchParams.get('libroIva') === '1'
  );
  const [creatingAbono, setCreatingAbono] = useState(false);

  const initialTab = (searchParams.get('tab') as StatusTab) || 'TODOS';
  const [tab, setTab] = useState<StatusTab>(
    STATUS_TABS.some((t) => t.key === initialTab) ? initialTab : 'TODOS'
  );
  const [searchInput, setSearchInput] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [page, setPage] = useState(0);

  // Advanced filter popover
  const [filtersOpen, setFiltersOpen] = useState(false);
  const filterRef = useRef<HTMLDivElement>(null);
  const [exportOpen, setExportOpen] = useState(false);
  const exportRef = useRef<HTMLDivElement>(null);

  const [selectedCliente, setSelectedCliente] = useState<Cliente | null>(null);
  const [clienteExplorerOpen, setClienteExplorerOpen] = useState(false);
  const [puntoVentaId, setPuntoVentaId] = useState('');
  const [tipoComprobante, setTipoComprobante] = useState('');
  const [fechaDesde, setFechaDesde] = useState('');
  const [fechaHasta, setFechaHasta] = useState('');
  const [montoMinimo, setMontoMinimo] = useState('');
  const [montoMaximo, setMontoMaximo] = useState('');

  // Data
  const [puntosVenta, setPuntosVenta] = useState<PuntoVenta[]>([]);
  const [rows, setRows] = useState<FacturaVentaListado[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  // Selection for Batch ARCA
  const [selectedIds, setSelectedIds] = useState<number[]>([]);
  const [batchConfirmOpen, setBatchConfirmOpen] = useState(false);
  const [batchSubmitting, setBatchSubmitting] = useState(false);
  const [recentlyStampedIds, setRecentlyStampedIds] = useState<number[]>([]);

  // Detail Drawer
  const [detailId, setDetailId] = useState<number | null>(null);
  const [detail, setDetail] = useState<FacturaVenta | null>(null);
  const [detailCobros, setDetailCobros] = useState<Cobro[]>([]);
  const [detailAudit, setDetailAudit] = useState<AuditoriaEvento[]>([]);
  const [detailLoading, setDetailLoading] = useState(false);
  const [justAuthorizedDetail, setJustAuthorizedDetail] = useState(false);

  // Inline Cobro inside drawer
  const [cobroFormOpen, setCobroFormOpen] = useState(false);
  const [cobroMonto, setCobroMonto] = useState('');
  const [cobroMedio, setCobroMedio] = useState<MedioPago>('TRANSFERENCIA');
  const [cobroRef, setCobroRef] = useState('');
  const [cobroSaving, setCobroSaving] = useState(false);

  // Nota de Crédito modal
  const [ncModalOpen, setNcModalOpen] = useState(false);
  const [ncMotivo, setNcMotivo] = useState('');
  const [ncAutoArca, setNcAutoArca] = useState(true);
  const [ncSubmitting, setNcSubmitting] = useState(false);

  // Single action confirmations
  const [confirmAction, setConfirmAction] = useState<{
    type: 'autorizar' | 'anular' | 'eliminar';
    id: number;
    label: string;
  } | null>(null);
  const [actionBusy, setActionBusy] = useState(false);
  const [shareLinkOpen, setShareLinkOpen] = useState(false);

  useEffect(() => {
    puntosVentaApi.listar(false).then(setPuntosVenta).catch(() => {});
    abonosApi
      .listar()
      .then((list) => setPendingAbonosCount(list.filter((a) => a.pendientePeriodoActual).length))
      .catch(() => {});
  }, []);

  // Handle query shortcuts (?ver=ID, ?libroIva=1, ?vista=abonos, ?tab=...)
  useEffect(() => {
    const next = new URLSearchParams(searchParams);
    let changed = false;
    const ver = next.get('ver');
    if (ver && !Number.isNaN(Number(ver))) {
      setSection('COMPROBANTES');
      setDetailId(Number(ver));
      next.delete('ver');
      changed = true;
    }
    if (next.get('libroIva') === '1') {
      if (perms.canViewFinances) setLibroIvaOpen(true);
      next.delete('libroIva');
      changed = true;
    }
    if (next.get('vista') === 'abonos') {
      setSection('ABONOS');
      next.delete('vista');
      changed = true;
    }
    const tabParam = next.get('tab') as StatusTab | null;
    if (tabParam && STATUS_TABS.some((t) => t.key === tabParam)) {
      setSection('COMPROBANTES');
      setTab(tabParam);
      setPage(0);
      next.delete('tab');
      changed = true;
    }
    if (changed) {
      setSearchParams(next, { replace: true });
    }
  }, [searchParams, setSearchParams, perms.canViewFinances]);

  // Debounce search
  useEffect(() => {
    const t = setTimeout(() => {
      setDebouncedSearch(searchInput.trim());
      setPage(0);
    }, 240);
    return () => clearTimeout(t);
  }, [searchInput]);

  // Close popovers on outside click
  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      if (filterRef.current && !filterRef.current.contains(e.target as Node)) setFiltersOpen(false);
      if (exportRef.current && !exportRef.current.contains(e.target as Node)) setExportOpen(false);
    };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, []);

  const buildQueryObj = useCallback((): FacturasQuery => {
    const q: FacturasQuery = {
      pagina: page,
      tamanio: 20,
    };
    if (debouncedSearch) q.busqueda = debouncedSearch;
    if (tab === 'POR_COBRAR') {
      q.estado = 'AUTORIZADA';
      q.estadoCobro = 'PENDIENTE';
    } else if (tab !== 'TODOS') {
      q.estado = tab as EstadoFactura;
    }
    if (selectedCliente) q.clienteId = selectedCliente.id;
    if (puntoVentaId) q.puntoVentaId = Number(puntoVentaId);
    if (tipoComprobante) q.tipoComprobante = tipoComprobante as TipoComprobante;
    if (fechaDesde) q.fechaDesde = fechaDesde;
    if (fechaHasta) q.fechaHasta = fechaHasta;
    if (montoMinimo) q.montoMinimo = Number(montoMinimo);
    if (montoMaximo) q.montoMaximo = Number(montoMaximo);
    return q;
  }, [
    page,
    debouncedSearch,
    tab,
    selectedCliente,
    puntoVentaId,
    tipoComprobante,
    fechaDesde,
    fechaHasta,
    montoMinimo,
    montoMaximo,
  ]);

  const fetchList = useCallback(async () => {
    setLoading(true);
    try {
      const res = await facturasApi.listar(buildQueryObj());
      setRows(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
      setSelectedIds((prev) =>
        prev.filter((id) =>
          res.contenido.some((r) => r.id === id && (r.estado === 'BORRADOR' || r.estado === 'RECHAZADA'))
        )
      );
    } catch (err) {
      toast.error('Error al cargar comprobantes', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [buildQueryObj, toast]);

  useEffect(() => {
    fetchList();
  }, [fetchList]);

  const loadDetail = useCallback(async (id: number) => {
    setDetailLoading(true);
    setCobroFormOpen(false);
    setJustAuthorizedDetail(false);
    try {
      const [fac, cobs, auditEvs] = await Promise.all([
        facturasApi.obtener(id),
        cobrosApi.listarPorFactura(id).catch(() => []),
        auditoriaApi.porEntidad('FACTURA_VENTA', id).catch(() => []),
      ]);
      setDetail(fac);
      setDetailCobros(cobs);
      setDetailAudit(auditEvs);
      setCobroMonto(fac.importeSaldo > 0 ? String(fac.importeSaldo) : '');
    } catch (err) {
      toast.error('No pudimos abrir el comprobante', err instanceof Error ? err.message : undefined);
      setDetailId(null);
    } finally {
      setDetailLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    if (detailId !== null) {
      loadDetail(detailId);
    } else {
      setDetail(null);
      setDetailCobros([]);
      setDetailAudit([]);
    }
  }, [detailId, loadDetail]);

  const activeFilterCount = useMemo(() => {
    let n = 0;
    if (selectedCliente) n++;
    if (puntoVentaId) n++;
    if (tipoComprobante) n++;
    if (fechaDesde || fechaHasta) n++;
    if (montoMinimo || montoMaximo) n++;
    return n;
  }, [selectedCliente, puntoVentaId, tipoComprobante, fechaDesde, fechaHasta, montoMinimo, montoMaximo]);

  const clearAllFilters = () => {
    setSelectedCliente(null);
    setPuntoVentaId('');
    setTipoComprobante('');
    setFechaDesde('');
    setFechaHasta('');
    setMontoMinimo('');
    setMontoMaximo('');
    setPage(0);
  };

  const applyDatePreset = (preset: 'hoy' | '7d' | 'mes' | 'mes_ant') => {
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
    } else if (preset === 'mes') {
      const start = new Date(now.getFullYear(), now.getMonth(), 1);
      setFechaDesde(toIsoDate(start));
      setFechaHasta(toIsoDate(now));
    } else {
      const start = new Date(now.getFullYear(), now.getMonth() - 1, 1);
      const end = new Date(now.getFullYear(), now.getMonth(), 0);
      setFechaDesde(toIsoDate(start));
      setFechaHasta(toIsoDate(end));
    }
    setPage(0);
  };

  const informableRows = useMemo(
    () =>
      perms.canEmitDocuments
        ? rows.filter((r) => r.estado === 'BORRADOR' || r.estado === 'RECHAZADA')
        : [],
    [rows, perms.canEmitDocuments]
  );

  const selectedTotal = useMemo(
    () =>
      rows
        .filter((r) => selectedIds.includes(r.id))
        .reduce((acc, r) => acc + Number(r.importeTotal ?? 0), 0),
    [rows, selectedIds]
  );

  const toggleSelect = (id: number) => {
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

  const toggleSelectAll = () => {
    if (informableRows.length === 0) return;
    if (selectedIds.length === informableRows.length) {
      setSelectedIds([]);
    } else {
      setSelectedIds(informableRows.map((r) => r.id));
    }
  };

  const handleBatchAuthorize = async () => {
    setBatchSubmitting(true);
    try {
      const results = await facturasApi.informarArcaLote(selectedIds);
      const ok = results.filter((r) => r.estado === 'AUTORIZADA');
      const fail = results.filter((r) => r.estado !== 'AUTORIZADA');
      if (ok.length > 0) {
        setRecentlyStampedIds(ok.map((r) => r.id));
        setTimeout(() => setRecentlyStampedIds([]), 2400);
        toast.success(
          `${ok.length} ${ok.length === 1 ? 'comprobante autorizado' : 'comprobantes autorizados'} ante ARCA`,
          fail.length > 0 ? `${fail.length} presentaron observaciones.` : undefined
        );
      } else {
        toast.error('No se autorizó ningún comprobante', fail[0]?.motivoRechazo || fail[0]?.mensaje);
      }
      setSelectedIds([]);
      setBatchConfirmOpen(false);
      fetchList();
    } catch (err) {
      toast.error('Error al autorizar lote', err instanceof Error ? err.message : undefined);
    } finally {
      setBatchSubmitting(false);
    }
  };

  const executeSingleAction = async () => {
    if (!confirmAction) return;
    setActionBusy(true);
    try {
      if (confirmAction.type === 'autorizar') {
        const res = await facturasApi.informarArca(confirmAction.id);
        if (res.estado === 'AUTORIZADA') {
          setRecentlyStampedIds([res.id]);
          setTimeout(() => setRecentlyStampedIds([]), 2400);
          toast.success('Comprobante autorizado ante ARCA', res.cae ? `CAE ${res.cae}` : undefined);
          if (detailId === confirmAction.id) {
            await loadDetail(confirmAction.id);
            setJustAuthorizedDetail(true);
          }
        } else {
          toast.error('Comprobante rechazado por ARCA', res.motivoRechazo || res.mensaje);
          if (detailId === confirmAction.id) await loadDetail(confirmAction.id);
        }
      } else if (confirmAction.type === 'anular') {
        await facturasApi.anular(confirmAction.id);
        toast.success('Comprobante anulado');
        if (detailId === confirmAction.id) await loadDetail(confirmAction.id);
      } else if (confirmAction.type === 'eliminar') {
        await facturasApi.eliminar(confirmAction.id);
        toast.success('Borrador eliminado');
        if (detailId === confirmAction.id) setDetailId(null);
      }
      setConfirmAction(null);
      fetchList();
    } catch (err) {
      toast.error('No se pudo completar la acción', err instanceof Error ? err.message : undefined);
    } finally {
      setActionBusy(false);
    }
  };

  const handleDuplicate = async (id: number) => {
    try {
      const copy = await facturasApi.duplicar(id);
      toast.success('Comprobante duplicado como borrador');
      navigate(`/comprobantes/${copy.id}/editar`);
    } catch (err) {
      toast.error('No se pudo duplicar', err instanceof Error ? err.message : undefined);
    }
  };

  const handleRepeatMonthly = async (fac: FacturaVenta) => {
    setCreatingAbono(true);
    try {
      await abonosApi.crearDesdeFactura(fac.id);
      toast.success('Abono mensual creado', 'Lo encontrás en la pestaña Abonos mensuales.');
      setDetailId(null);
      setSection('ABONOS');
    } catch (err) {
      toast.error('No se pudo crear el abono', err instanceof Error ? err.message : undefined);
    } finally {
      setCreatingAbono(false);
    }
  };

  const handlePdfAndWhatsapp = async (fac: FacturaVenta) => {
    const numLabel = fac.numeroComprobante || `borrador-${fac.id}`;
    let enlacePublico = fac.tokenPublico ? `${window.location.origin}/c/${fac.tokenPublico}` : null;
    if (!enlacePublico && perms.canEmitDocuments && fac.estado === 'AUTORIZADA') {
      try {
        const link = await facturasApi.generarEnlacePublico(fac.id);
        enlacePublico = `${window.location.origin}${link.rutaPublica}`;
        setDetail((prev) => (prev && prev.id === fac.id ? { ...prev, tokenPublico: link.tokenPublico } : prev));
      } catch {
        // continuar sin enlace público si falla
      }
    }
    let pdfOk = false;
    try {
      await facturasApi.descargarPdf(fac.id, `${fac.tipoComprobanteCodigoCorto}-${numLabel}.pdf`);
      pdfOk = true;
    } catch {
      // continuar abriendo WhatsApp incluso si falla la descarga
    }
    const url = buildWhatsappShareUrl({
      telefono: fac.clienteTelefono,
      cliente: fac.clienteDenominacion,
      comprobante: `${fac.tipoComprobanteCodigoCorto} ${fac.numeroComprobante || `#${fac.id}`}`,
      total: fac.importeTotal,
      cae: fac.cae,
      saldoPendiente: fac.importeSaldo,
      aliasCbu: configEmisor?.aliasCbu,
      titularCuenta: configEmisor?.titularCuenta,
      enlacePublico,
    });
    window.open(url, '_blank', 'noopener,noreferrer');
    if (pdfOk) {
      toast.info(
        enlacePublico ? 'PDF descargado y WhatsApp abierto con enlace público' : 'PDF descargado y WhatsApp abierto',
        'Adjuntá el PDF recién descargado en el chat.'
      );
    } else {
      toast.warning(
        'WhatsApp abierto, pero no pudimos descargar el PDF',
        'Podés bajarlo manualmente con el botón PDF.'
      );
    }
  };

  const handleRegistrarCobro = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!detail) return;
    const montoNum = Number(cobroMonto);
    if (!montoNum || montoNum <= 0) {
      toast.warning('Ingresá un monto mayor a cero');
      return;
    }
    if (montoNum > detail.importeSaldo + 0.005) {
      toast.warning(
        'El monto supera el saldo pendiente',
        `Máximo permitido: ${formatARS(detail.importeSaldo, detail.tipoMonedaSimbolo)}`
      );
      return;
    }
    setCobroSaving(true);
    try {
      await cobrosApi.registrar({
        facturaVentaId: detail.id,
        monto: montoNum,
        medioPago: cobroMedio,
        referencia: cobroRef.trim() || null,
      });
      toast.success(
        'Cobro registrado',
        `${formatARS(montoNum, detail.tipoMonedaSimbolo)} · ${medioPagoLabel(cobroMedio)}`
      );
      setCobroRef('');
      await loadDetail(detail.id);
      fetchList();
    } catch (err) {
      toast.error('No se pudo registrar el cobro', err instanceof Error ? err.message : undefined);
    } finally {
      setCobroSaving(false);
    }
  };

  const handleEmitirNc = async () => {
    if (!detail) return;
    setNcSubmitting(true);
    try {
      const nc = await facturasApi.emitirNotaCredito(detail.id, {
        motivo: ncMotivo.trim() || undefined,
        autorizarInmediatamente: ncAutoArca,
      });
      toast.success(
        nc.estado === 'AUTORIZADA' ? 'Nota de crédito emitida y autorizada' : 'Nota de crédito creada como borrador',
        `${nc.tipoComprobanteCodigoCorto} ${nc.numeroComprobante || `#${nc.id}`}`
      );
      setNcModalOpen(false);
      setNcMotivo('');
      setDetailId(nc.id);
      fetchList();
    } catch (err) {
      toast.error('No se pudo emitir la nota de crédito', err instanceof Error ? err.message : undefined);
    } finally {
      setNcSubmitting(false);
    }
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5 pb-20"
    >
      {/* Header */}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">Comprobantes</h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Facturas, notas de crédito y débito, autorizaciones en ARCA y cobranzas.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          {/* Export Menu (only for Comprobantes list) */}
          {section === 'COMPROBANTES' && (
            <div ref={exportRef} className="relative">
              <button
                type="button"
                onClick={() => setExportOpen((v) => !v)}
                className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3.5 text-[13px] font-medium text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8]"
              >
                <Download className="h-4 w-4 text-[#65766F]" />
                <span>Exportar</span>
                <ChevronDown className="h-3.5 w-3.5 text-[#65766F]" />
              </button>
              <AnimatePresence>
                {exportOpen && (
                  <motion.div
                    initial={{ opacity: 0, y: -4, scale: 0.97 }}
                    animate={{ opacity: 1, y: 0, scale: 1 }}
                    exit={{ opacity: 0, y: -4, scale: 0.97 }}
                    transition={{ duration: 0.14 }}
                    className="absolute right-0 z-40 mt-1.5 w-52 overflow-hidden rounded-xl border border-[#E2E6DF] bg-white p-1.5 shadow-xl shadow-black/10"
                  >
                    <button
                      type="button"
                      onClick={async () => {
                        setExportOpen(false);
                        try {
                          await reportesApi.descargarPdf(buildQueryObj());
                        } catch (e) {
                          toast.error('Error al exportar PDF', e instanceof Error ? e.message : undefined);
                        }
                      }}
                      className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-[13px] text-[#111A17] hover:bg-[#F5F6F3]"
                    >
                      <FileText className="h-4 w-4 text-[#B91C1C]" />
                      Listado en PDF
                    </button>
                    <button
                      type="button"
                      onClick={async () => {
                        setExportOpen(false);
                        try {
                          await reportesApi.descargarExcel(buildQueryObj());
                        } catch (e) {
                          toast.error('Error al exportar Excel', e instanceof Error ? e.message : undefined);
                        }
                      }}
                      className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-[13px] text-[#111A17] hover:bg-[#F5F6F3]"
                    >
                      <FileSpreadsheet className="h-4 w-4 text-[#047857]" />
                      Planilla Excel (.xlsx)
                    </button>
                    {perms.canViewFinances && (
                      <>
                        <div className="my-1 border-t border-[#E2E6DF]" />
                        <button
                          type="button"
                          onClick={() => {
                            setExportOpen(false);
                            setLibroIvaOpen(true);
                          }}
                          className="flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-left text-[13px] font-medium text-[#0B5542] hover:bg-[#EBF7F3]"
                        >
                          <BookOpen className="h-4 w-4 text-[#0F6B54]" />
                          Libro IVA Ventas (ARCA)
                        </button>
                      </>
                    )}
                  </motion.div>
                )}
              </AnimatePresence>
            </div>
          )}

          {perms.canEmitDocuments && (
            <Link
              to="/comprobantes/nuevo"
              className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542] active:scale-[0.99]"
            >
              <FilePlus2 className="h-4 w-4" />
              Nuevo comprobante
            </Link>
          )}
        </div>
      </div>

      {/* Top Section Switcher: Comprobantes | Abonos mensuales */}
      <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
        <button
          type="button"
          onClick={() => setSection('COMPROBANTES')}
          className={`relative inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-[13px] font-medium transition-colors ${
            section === 'COMPROBANTES' ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
          }`}
        >
          {section === 'COMPROBANTES' && (
            <motion.span
              layoutId="comprobantes-section-pill"
              transition={{ type: 'spring', stiffness: 450, damping: 35 }}
              className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
            />
          )}
          <FileText className="relative z-10 h-3.5 w-3.5" />
          <span className="relative z-10">Comprobantes</span>
        </button>
        <button
          type="button"
          onClick={() => setSection('ABONOS')}
          className={`relative inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-[13px] font-medium transition-colors ${
            section === 'ABONOS' ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
          }`}
        >
          {section === 'ABONOS' && (
            <motion.span
              layoutId="comprobantes-section-pill"
              transition={{ type: 'spring', stiffness: 450, damping: 35 }}
              className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
            />
          )}
          <CalendarClock className="relative z-10 h-3.5 w-3.5" />
          <span className="relative z-10">Abonos mensuales</span>
          {pendingAbonosCount > 0 && (
            <span className="relative z-10 flex h-4.5 min-w-[18px] items-center justify-center rounded-full bg-[#0F6B54] px-1 text-[10.5px] font-bold text-white tabular">
              {pendingAbonosCount}
            </span>
          )}
        </button>
      </div>

      {section === 'ABONOS' ? (
        <AbonosSection
          onPendingCountChange={setPendingAbonosCount}
          onDraftsGenerated={() => {
            setSection('COMPROBANTES');
            setTab('BORRADOR');
            setPage(0);
            fetchList();
          }}
        />
      ) : (
        <>
      {/* Compact Toolbar: 5 Gliding Status Buckets + Search + Filtros Popover */}
      <div className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          {/* 5 Tight Gliding Status Buckets */}
          <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
            {STATUS_TABS.map((t) => {
              const active = tab === t.key;
              return (
                <button
                  key={t.key}
                  type="button"
                  onClick={() => {
                    setTab(t.key);
                    setPage(0);
                  }}
                  className={`relative rounded-lg px-3 py-1.5 text-[13px] font-medium transition-colors ${
                    active ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
                  }`}
                >
                  {active && (
                    <motion.span
                      layoutId="comprobantes-tab-pill"
                      transition={{ type: 'spring', stiffness: 450, damping: 35 }}
                      className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
                    />
                  )}
                  <span className="relative z-10">{t.label}</span>
                </button>
              );
            })}
          </div>

          {/* Search + Filters Popover */}
          <div className="flex flex-1 items-center justify-end gap-2 sm:flex-initial">
            <div className="relative w-full min-w-[220px] sm:w-80 lg:w-[340px]">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
              <input
                type="text"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder="Número, cliente, CUIT o CAE..."
                className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white pl-9 pr-8 text-[13px] text-[#111A17] placeholder:text-[#65766F] transition focus:border-[#0F6B54] focus:outline-none"
              />
              {searchInput && (
                <button
                  type="button"
                  onClick={() => setSearchInput('')}
                  aria-label="Limpiar búsqueda"
                  className="absolute right-2 top-1/2 -translate-y-1/2 rounded p-0.5 text-[#65766F] hover:text-[#111A17]"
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
                    transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
                    className="absolute right-0 z-40 mt-2 w-[360px] max-w-[92vw] rounded-2xl border border-[#E2E6DF] bg-white p-4 shadow-2xl shadow-black/15"
                  >
                    <div className="mb-3.5 flex items-center justify-between">
                      <span className="text-[13.5px] font-semibold text-[#111A17]">Filtrar comprobantes</span>
                      {activeFilterCount > 0 && (
                        <button
                          type="button"
                          onClick={clearAllFilters}
                          className="text-[12px] font-medium text-[#0F6B54] hover:underline"
                        >
                          Limpiar todo
                        </button>
                      )}
                    </div>

                    <div className="space-y-3.5">
                      {/* Fecha presets + Date inputs */}
                      <div>
                        <label className="mb-1.5 flex items-center gap-1.5 text-[12px] font-medium text-[#41514B]">
                          <Calendar className="h-3.5 w-3.5 text-[#65766F]" />
                          Fecha de emisión
                        </label>
                        <div className="mb-2 flex flex-wrap gap-1.5">
                          {[
                            { id: 'hoy', label: 'Hoy' },
                            { id: '7d', label: '7 días' },
                            { id: 'mes', label: 'Este mes' },
                            { id: 'mes_ant', label: 'Mes pasado' },
                          ].map((p) => (
                            <button
                              key={p.id}
                              type="button"
                              onClick={() => applyDatePreset(p.id as 'hoy' | '7d' | 'mes' | 'mes_ant')}
                              className="rounded-md border border-[#E2E6DF] bg-[#F9FAF8] px-2.5 py-1 text-[11.5px] font-medium text-[#41514B] transition hover:border-[#B5DFD2] hover:bg-[#EBF7F3] hover:text-[#0B5542]"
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
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-[12.5px] text-[#111A17] tabular focus:border-[#0F6B54] focus:outline-none"
                          />
                          <input
                            type="date"
                            aria-label="Fecha hasta"
                            value={fechaHasta}
                            onChange={(e) => {
                              setFechaHasta(e.target.value);
                              setPage(0);
                            }}
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-[12.5px] text-[#111A17] tabular focus:border-[#0F6B54] focus:outline-none"
                          />
                        </div>
                      </div>

                      {/* Cliente via Explorer Modal */}
                      <div>
                        <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Cliente</label>
                        <div className="flex items-center gap-1.5">
                          <button
                            type="button"
                            onClick={() => setClienteExplorerOpen(true)}
                            className="flex h-9 flex-1 items-center justify-between rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3 text-left text-[12.5px] transition hover:border-[#C5CCC0] hover:bg-white"
                          >
                            <span className={selectedCliente ? 'truncate font-medium text-[#111A17]' : 'text-[#65766F]'}>
                              {selectedCliente ? selectedCliente.denominacion : 'Elegir cliente...'}
                            </span>
                            <Search className="h-3.5 w-3.5 shrink-0 text-[#65766F]" />
                          </button>
                          {selectedCliente && (
                            <button
                              type="button"
                              onClick={() => {
                                setSelectedCliente(null);
                                setPage(0);
                              }}
                              aria-label="Quitar cliente"
                              className="flex h-9 w-9 items-center justify-center rounded-lg border border-[#E2E6DF] text-[#65766F] hover:bg-[#F5F6F3]"
                            >
                              <X className="h-3.5 w-3.5" />
                            </button>
                          )}
                        </div>
                      </div>

                      {/* Tipo comprobante & Punto de Venta */}
                      <div className="grid grid-cols-2 gap-2.5">
                        <div>
                          <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Tipo</label>
                          <Select
                            size="sm"
                            value={tipoComprobante}
                            onChange={(v) => {
                              setTipoComprobante(v);
                              setPage(0);
                            }}
                            options={TIPO_OPTIONS}
                          />
                        </div>
                        <div>
                          <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Punto de venta</label>
                          <Select
                            size="sm"
                            value={puntoVentaId}
                            onChange={(v) => {
                              setPuntoVentaId(v);
                              setPage(0);
                            }}
                            options={[
                              { value: '', label: 'Todos' },
                              ...puntosVenta.map((p) => ({
                                value: String(p.id),
                                label: `${formatPtoVta(p.numero)} · ${p.descripcion}`,
                              })),
                            ]}
                          />
                        </div>
                      </div>

                      {/* Monto range */}
                      <div>
                        <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Importe ($)</label>
                        <div className="grid grid-cols-2 gap-2">
                          <input
                            type="number"
                            min="0"
                            step="100"
                            placeholder="Mínimo"
                            value={montoMinimo}
                            onChange={(e) => {
                              setMontoMinimo(e.target.value);
                              setPage(0);
                            }}
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] px-2.5 text-[12.5px] tabular focus:border-[#0F6B54] focus:outline-none"
                          />
                          <input
                            type="number"
                            min="0"
                            step="100"
                            placeholder="Máximo"
                            value={montoMaximo}
                            onChange={(e) => {
                              setMontoMaximo(e.target.value);
                              setPage(0);
                            }}
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] px-2.5 text-[12.5px] tabular focus:border-[#0F6B54] focus:outline-none"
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

        {/* Removable Active Filter Chips */}
        {activeFilterCount > 0 && (
          <div className="flex flex-wrap items-center gap-1.5">
            {selectedCliente && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542]">
                Cliente: {selectedCliente.denominacion}
                <button
                  type="button"
                  onClick={() => {
                    setSelectedCliente(null);
                    setPage(0);
                  }}
                  aria-label="Quitar filtro cliente"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
            {tipoComprobante && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542]">
                {tipoComprobanteLabel(tipoComprobante)}
                <button
                  type="button"
                  onClick={() => {
                    setTipoComprobante('');
                    setPage(0);
                  }}
                  aria-label="Quitar filtro tipo"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
            {puntoVentaId && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542] tabular">
                PdV {formatPtoVta(puntosVenta.find((p) => String(p.id) === puntoVentaId)?.numero)}
                <button
                  type="button"
                  onClick={() => {
                    setPuntoVentaId('');
                    setPage(0);
                  }}
                  aria-label="Quitar filtro punto de venta"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
            {(fechaDesde || fechaHasta) && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542] tabular">
                Fecha: {fechaDesde ? formatDateAR(fechaDesde) : '…'} → {fechaHasta ? formatDateAR(fechaHasta) : '…'}
                <button
                  type="button"
                  onClick={() => {
                    setFechaDesde('');
                    setFechaHasta('');
                    setPage(0);
                  }}
                  aria-label="Quitar filtro fechas"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
            {(montoMinimo || montoMaximo) && (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-medium text-[#0B5542] tabular">
                Monto: {montoMinimo ? formatARS(Number(montoMinimo)) : '$ 0'} –{' '}
                {montoMaximo ? formatARS(Number(montoMaximo)) : '∞'}
                <button
                  type="button"
                  onClick={() => {
                    setMontoMinimo('');
                    setMontoMaximo('');
                    setPage(0);
                  }}
                  aria-label="Quitar filtro monto"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            )}
            <button
              type="button"
              onClick={clearAllFilters}
              className="ml-1 text-[12px] font-medium text-[#65766F] hover:text-[#111A17] hover:underline"
            >
              Limpiar
            </button>
          </div>
        )}
      </div>

      {/* Comprobantes Table (6 clean columns, sticky action column on narrow viewports) */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[820px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8]">
                {perms.canEmitDocuments && (
                  <th className="w-10 px-4 py-3">
                    <input
                      type="checkbox"
                      aria-label="Seleccionar borradores para autorizar en ARCA"
                      checked={informableRows.length > 0 && selectedIds.length === informableRows.length}
                      disabled={informableRows.length === 0}
                      onChange={toggleSelectAll}
                      className="h-4 w-4 rounded border-[#C5CCC0] accent-[#0F6B54]"
                    />
                  </th>
                )}
                <th className="px-3 py-3 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  Comprobante
                </th>
                <th className="px-3 py-3 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  Cliente
                </th>
                <th className="px-3 py-3 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  Estado / Cobro
                </th>
                <th className="px-3 py-3 text-right text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  Importe
                </th>
                <th className="table-sticky-right bg-[#F9FAF8] px-4 py-3 text-right text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  Acciones
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 6 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={perms.canEmitDocuments ? 6 : 5} className="px-5 py-4">
                      <div className="h-5 w-full animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={perms.canEmitDocuments ? 6 : 5}>
                    <EmptyState
                      icon={<FileText className="h-6 w-6" />}
                      title="No encontramos comprobantes"
                      description={
                        perms.canEmitDocuments
                          ? 'Probá ajustando los filtros o creá un nuevo comprobante para empezar.'
                          : 'No hay comprobantes que coincidan con los filtros seleccionados.'
                      }
                      action={
                        perms.canEmitDocuments ? (
                          <Link
                            to="/comprobantes/nuevo"
                            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
                          >
                            <FilePlus2 className="h-4 w-4" />
                            Nuevo comprobante
                          </Link>
                        ) : undefined
                      }
                    />
                  </td>
                </tr>
              ) : (
                rows.map((row) => {
                  const canSelect =
                    perms.canEmitDocuments && (row.estado === 'BORRADOR' || row.estado === 'RECHAZADA');
                  const isSelected = selectedIds.includes(row.id);
                  const isStamped = recentlyStampedIds.includes(row.id);

                  return (
                    <tr
                      key={row.id}
                      onClick={() => setDetailId(row.id)}
                      className={`group cursor-pointer transition-colors ${
                        isSelected ? 'bg-[#EBF7F3]/50' : 'bg-white hover:bg-[#F9FAF8]'
                      }`}
                    >
                      {perms.canEmitDocuments && (
                        <td className="px-4 py-3.5" onClick={(e) => e.stopPropagation()}>
                          <input
                            type="checkbox"
                            disabled={!canSelect}
                            checked={isSelected}
                            onChange={() => toggleSelect(row.id)}
                            aria-label={`Seleccionar comprobante ${row.numeroComprobante || `#${row.id}`}`}
                            className="h-4 w-4 rounded border-[#C5CCC0] accent-[#0F6B54] disabled:opacity-25"
                          />
                        </td>
                      )}
                      <td className="whitespace-nowrap px-3 py-3.5">
                        <div className="flex items-center gap-2.5">
                          <FiscalStamp
                            code={row.tipoComprobanteCodigoCorto}
                            tipo={row.tipoComprobante}
                            animate={isStamped}
                          />
                          <div>
                            <div className="text-[13.5px] font-semibold text-[#111A17] tabular">
                              {row.numeroComprobante || `Borrador #${row.id}`}
                            </div>
                            <div className="flex items-center gap-1.5 text-[11.5px] text-[#65766F] tabular">
                              <span>{formatDateAR(row.fechaEmision)}</span>
                              {row.cae && (
                                <>
                                  <span>·</span>
                                  <span className="mono-code text-[11px] text-[#41514B]">
                                    CAE …{row.cae.slice(-6)}
                                  </span>
                                </>
                              )}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="px-3 py-3.5">
                        <div
                          title={row.clienteDenominacion}
                          className="max-w-[240px] truncate text-[13.5px] font-medium text-[#111A17]"
                        >
                          {row.clienteDenominacion}
                        </div>
                        <div className="text-[11.5px] text-[#65766F] tabular">
                          {formatCuit(row.clienteCuitCuil)}
                          {row.condicionIva ? ` · ${row.condicionIva}` : ''}
                        </div>
                      </td>
                      <td className="whitespace-nowrap px-3 py-3.5">
                        <div className="flex flex-wrap items-center gap-1.5">
                          <EstadoFacturaPill estado={row.estado} />
                          {row.estado === 'AUTORIZADA' && (
                            <EstadoCobroPill estado={row.estadoCobro} hideWhenPaid />
                          )}
                        </div>
                      </td>
                      <td className="whitespace-nowrap px-3 py-3.5 text-right">
                        <div className="text-[13.5px] font-semibold text-[#111A17] tabular">
                          {formatARS(row.importeTotal)}
                        </div>
                        {row.estado === 'AUTORIZADA' && row.importeSaldo > 0 && (
                          <div className="text-[11.5px] font-medium text-[#B45309] tabular">
                            Saldo {formatARS(row.importeSaldo)}
                          </div>
                        )}
                      </td>
                      <td
                        className="table-sticky-right bg-inherit px-4 py-3.5 text-right"
                        onClick={(e) => e.stopPropagation()}
                      >
                        <div className="inline-flex items-center justify-end gap-1">
                          {canSelect && (
                            <>
                              <button
                                type="button"
                                title="Editar borrador"
                                onClick={() => navigate(`/comprobantes/${row.id}/editar`)}
                                className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F0F2EE] hover:text-[#111A17]"
                              >
                                <Pencil className="h-4 w-4" />
                              </button>
                              <button
                                type="button"
                                title="Autorizar en ARCA"
                                onClick={() =>
                                  setConfirmAction({
                                    type: 'autorizar',
                                    id: row.id,
                                    label: `${row.tipoComprobanteCodigoCorto} ${row.numeroComprobante || `#${row.id}`} (${row.clienteDenominacion})`,
                                  })
                                }
                                className="rounded-lg p-1.5 text-[#0F6B54] transition hover:bg-[#EBF7F3]"
                              >
                                <Send className="h-4 w-4" />
                              </button>
                            </>
                          )}
                          <button
                            type="button"
                            title="Descargar PDF"
                            onClick={() =>
                              facturasApi
                                .descargarPdf(
                                  row.id,
                                  `${row.tipoComprobanteCodigoCorto}-${row.numeroComprobante || `borrador-${row.id}`}.pdf`
                                )
                                .catch((e) => toast.error('Error al descargar PDF', e instanceof Error ? e.message : undefined))
                            }
                            className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F0F2EE] hover:text-[#111A17]"
                          >
                            <Download className="h-4 w-4" />
                          </button>
                          {perms.canEmitDocuments && (
                            <button
                              type="button"
                              title="Duplicar comprobante"
                              onClick={() => handleDuplicate(row.id)}
                              className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F0F2EE] hover:text-[#111A17]"
                            >
                              <Copy className="h-4 w-4" />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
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
          pageSize={20}
          onPageChange={setPage}
        />
      </div>
        </>
      )}

      {perms.canViewFinances && (
        <LibroIvaModal open={libroIvaOpen} onClose={() => setLibroIvaOpen(false)} />
      )}

      {/* Floating Batch ARCA Dock */}
      <AnimatePresence>
        {section === 'COMPROBANTES' && perms.canEmitDocuments && selectedIds.length > 0 && (
          <motion.div
            initial={{ opacity: 0, y: 24, scale: 0.96 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 20, scale: 0.96 }}
            transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
            className="fixed bottom-6 left-1/2 z-40 flex max-w-[calc(100vw-2rem)] -translate-x-1/2 flex-wrap items-center justify-center gap-3 rounded-2xl border border-[#2B4F43] bg-[#132520] px-5 py-3 text-[#F2F5F3] shadow-2xl shadow-black/30 sm:flex-nowrap sm:gap-4 lg:left-[calc(50%+122px)]"
          >
            <div className="flex items-center gap-3">
              <span className="flex h-6 min-w-[24px] items-center justify-center rounded-full bg-[#5FD1A8] px-1.5 text-[12px] font-bold text-[#132520] tabular">
                {selectedIds.length}
              </span>
              <div className="text-[13px]">
                <span className="font-medium">
                  {selectedIds.length === 1 ? 'seleccionado' : 'seleccionados'}
                </span>
                <span className="mx-2 text-[#93ABA2]">·</span>
                <span className="font-semibold text-[#5FD1A8] tabular">{formatARS(selectedTotal)}</span>
              </div>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setSelectedIds([])}
                className="h-8 rounded-lg px-2.5 text-[12.5px] font-medium text-[#93ABA2] hover:bg-[#1B332C] hover:text-white"
              >
                Cancelar
              </button>
              <button
                type="button"
                onClick={() => setBatchConfirmOpen(true)}
                className="inline-flex h-8 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3.5 text-[12.5px] font-semibold text-white transition hover:bg-[#138266]"
              >
                <Send className="h-3.5 w-3.5" />
                Autorizar lote en ARCA
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Client Explorer Modal for Filters */}
      <EntityExplorerModal<Cliente>
        open={clienteExplorerOpen}
        onClose={() => setClienteExplorerOpen(false)}
        title="Filtrar por cliente"
        subtitle="Buscá por razón social o CUIT/CUIL"
        searchPlaceholder="Escribí razón social o CUIT..."
        fetchPage={fetchClientsExplorerPage}
        getRowKey={(c) => c.id}
        onSelect={(c) => {
          setSelectedCliente(c);
          setPage(0);
        }}
        columns={[
          {
            key: 'den',
            header: 'Cliente',
            render: (c) => <span className="font-medium text-[#111A17]">{c.denominacion}</span>,
          },
          {
            key: 'cuit',
            header: 'CUIT / CUIL',
            render: (c) => <span className="tabular text-[#41514B]">{formatCuit(c.cuitCuil)}</span>,
          },
          {
            key: 'iva',
            header: 'Condición IVA',
            render: (c) => <span className="text-[#65766F]">{c.condicionIvaDenominacion ?? '—'}</span>,
          },
        ]}
      />

      {/* Detail Slide-Over Drawer */}
      <SlideOver
        open={detailId !== null}
        onClose={() => setDetailId(null)}
        widthClass="max-w-2xl"
        title={
          detail ? (
            <div className="flex flex-wrap items-center gap-2.5">
              <FiscalStamp
                code={detail.tipoComprobanteCodigoCorto}
                tipo={detail.tipoComprobante}
                animate={justAuthorizedDetail}
              />
              <span className="tabular">{detail.numeroComprobante || `Borrador #${detail.id}`}</span>
              <EstadoFacturaPill estado={detail.estado} />
              {detail.estado === 'AUTORIZADA' && <EstadoCobroPill estado={detail.estadoCobro} />}
            </div>
          ) : (
            'Detalle del comprobante'
          )
        }
        subtitle={
          detail ? (
            <span className="tabular">
              {tipoComprobanteLabel(detail.tipoComprobante)} · PdV {formatPtoVta(detail.puntoVentaNumero)} (
              {detail.puntoVentaDescripcion}) · {formatDateAR(detail.fechaEmision)}
            </span>
          ) : undefined
        }
        footer={
          detail && (
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex flex-wrap items-center gap-1.5">
                <button
                  type="button"
                  onClick={() =>
                    facturasApi
                      .descargarPdf(
                        detail.id,
                        `${detail.tipoComprobanteCodigoCorto}-${detail.numeroComprobante || `borrador-${detail.id}`}.pdf`
                      )
                      .catch((e) => toast.error('Error al descargar PDF', e instanceof Error ? e.message : undefined))
                  }
                  className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[12.5px] font-medium text-[#111A17] hover:bg-[#F5F6F3]"
                >
                  <Download className="h-3.5 w-3.5" />
                  PDF
                </button>
                {detail.estado === 'AUTORIZADA' && (
                  <>
                    {(perms.canEmitDocuments || Boolean(detail.tokenPublico)) && (
                      <button
                        type="button"
                        onClick={() => setShareLinkOpen(true)}
                        className={`inline-flex h-9 items-center gap-1.5 rounded-lg border px-3 text-[12.5px] font-medium transition ${
                          detail.tokenPublico
                            ? 'border-[#B5DFD2] bg-[#EBF7F3] text-[#0B5542] hover:bg-[#daf0e8]'
                            : 'border-[#E2E6DF] bg-white text-[#111A17] hover:bg-[#F5F6F3]'
                        }`}
                      >
                        <Link2 className="h-3.5 w-3.5" />
                        Enlace
                      </button>
                    )}
                    {perms.canEmitDocuments && (
                      <button
                        type="button"
                        onClick={() => handlePdfAndWhatsapp(detail)}
                        className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3 text-[12.5px] font-medium text-[#0B5542] hover:bg-[#daf0e8]"
                      >
                        <MessageCircle className="h-3.5 w-3.5" />
                        PDF + WhatsApp
                      </button>
                    )}
                  </>
                )}
                {perms.canRecordPayments && detail.estado === 'AUTORIZADA' && detail.importeSaldo > 0 && (
                  <a
                    href={buildWhatsappReminderUrl({
                      telefono: detail.clienteTelefono,
                      cliente: detail.clienteDenominacion,
                      referencia: `${detail.tipoComprobanteCodigoCorto} ${detail.numeroComprobante || `#${detail.id}`}`,
                      saldo: detail.importeSaldo,
                      aliasCbu: configEmisor?.aliasCbu,
                      titularCuenta: configEmisor?.titularCuenta,
                    })}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#FDE68A] bg-[#FFFBEB] px-3 text-[12.5px] font-medium text-[#B45309] hover:bg-[#FEF3C7]"
                  >
                    <BellRing className="h-3.5 w-3.5" />
                    Recordar pago
                  </a>
                )}
                {perms.canEmitDocuments && (
                  <button
                    type="button"
                    onClick={() => handleDuplicate(detail.id)}
                    className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[12.5px] font-medium text-[#41514B] hover:bg-[#F5F6F3]"
                  >
                    <Copy className="h-3.5 w-3.5" />
                    Duplicar
                  </button>
                )}
                {perms.canEmitDocuments && detail.clienteId !== null && detail.tipoComprobante.startsWith('FACTURA') && (
                  <button
                    type="button"
                    disabled={creatingAbono}
                    onClick={() => handleRepeatMonthly(detail)}
                    className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[12.5px] font-medium text-[#41514B] hover:bg-[#F5F6F3] disabled:opacity-50"
                  >
                    <Repeat className="h-3.5 w-3.5" />
                    Repetir cada mes
                  </button>
                )}
              </div>

              <div className="flex flex-wrap items-center gap-2">
                {perms.canEmitDocuments && (detail.estado === 'BORRADOR' || detail.estado === 'RECHAZADA') && (
                  <>
                    {detail.estado === 'BORRADOR' && (
                      <button
                        type="button"
                        onClick={() =>
                          setConfirmAction({
                            type: 'eliminar',
                            id: detail.id,
                            label: detail.numeroComprobante || `Borrador #${detail.id}`,
                          })
                        }
                        className="inline-flex h-9 items-center gap-1 rounded-lg px-2.5 text-[12.5px] font-medium text-[#B91C1C] hover:bg-[#FEF2F2]"
                      >
                        <Trash2 className="h-3.5 w-3.5" />
                        Eliminar
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() => navigate(`/comprobantes/${detail.id}/editar`)}
                      className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[12.5px] font-medium text-[#111A17] hover:bg-[#F5F6F3]"
                    >
                      <Pencil className="h-3.5 w-3.5" />
                      Editar
                    </button>
                    <button
                      type="button"
                      onClick={() =>
                        setConfirmAction({
                          type: 'autorizar',
                          id: detail.id,
                          label: `${detail.tipoComprobanteCodigoCorto} ${detail.numeroComprobante || `#${detail.id}`}`,
                        })
                      }
                      className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3.5 text-[12.5px] font-semibold text-white hover:bg-[#0B5542]"
                    >
                      <Send className="h-3.5 w-3.5" />
                      Autorizar en ARCA
                    </button>
                  </>
                )}

                {perms.canEmitCreditNote && detail.estado === 'AUTORIZADA' && detail.tipoComprobante.startsWith('FACTURA') && (
                  <button
                    type="button"
                    onClick={() => setNcModalOpen(true)}
                    className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#FDE68A] bg-[#FFFBEB] px-3 text-[12.5px] font-semibold text-[#B45309] hover:bg-[#FEF3C7]"
                  >
                    <RotateCcw className="h-3.5 w-3.5" />
                    Emitir nota de crédito
                  </button>
                )}

                {perms.canAnnul && detail.estado === 'RECHAZADA' && (
                  <button
                    type="button"
                    onClick={() =>
                      setConfirmAction({
                        type: 'anular',
                        id: detail.id,
                        label: detail.numeroComprobante || `Borrador #${detail.id}`,
                      })
                    }
                    className="inline-flex h-9 items-center gap-1 rounded-lg px-2.5 text-[12.5px] font-medium text-[#65766F] hover:bg-[#F5F6F3]"
                  >
                    <Ban className="h-3.5 w-3.5" />
                    Anular
                  </button>
                )}
              </div>
            </div>
          )
        }
      >
        {detailLoading || !detail ? (
          <div className="space-y-4">
            <div className="h-20 animate-pulse rounded-xl bg-[#F0F2EE]" />
            <div className="h-44 animate-pulse rounded-xl bg-[#F0F2EE]" />
          </div>
        ) : (
          <div className="space-y-6">
            {/* Rejection alert */}
            {detail.estado === 'RECHAZADA' && detail.motivoRechazo && (
              <div className="flex items-start gap-3 rounded-xl border border-[#FECACA] bg-[#FEF2F2] p-3.5 text-[13px] text-[#B91C1C]">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                <div>
                  <div className="font-semibold">Motivo de rechazo ARCA</div>
                  <div className="mt-0.5">{detail.motivoRechazo}</div>
                </div>
              </div>
            )}

            {/* CAE Card */}
            {detail.cae && (
              <motion.div
                initial={justAuthorizedDetail ? { scale: 1.04, opacity: 0.5 } : false}
                animate={{ scale: 1, opacity: 1 }}
                transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
                className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#B5DFD2] bg-[#EBF7F3]/75 px-4 py-3"
              >
                <div>
                  <div className="text-[11px] font-semibold uppercase tracking-wider text-[#0B5542]">
                    Código de autorización electrónico (CAE)
                  </div>
                  <div className="mt-0.5 flex items-center gap-2">
                    <span className="mono-code text-[15px] font-medium text-[#111A17]">{detail.cae}</span>
                    <CopyButton value={detail.cae} label="Copiar" />
                  </div>
                </div>
                <div className="text-right">
                  <div className="text-[11px] text-[#41514B]">Vencimiento CAE</div>
                  <div className="text-[13px] font-semibold text-[#111A17] tabular">
                    {formatDateAR(detail.caeFechaVencimiento)}
                  </div>
                </div>
              </motion.div>
            )}

            {/* Receptor & Metadata */}
            <div className="grid grid-cols-1 gap-4 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-4 sm:grid-cols-2">
              <div>
                <div className="text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">Cliente</div>
                <div className="mt-1 text-[14px] font-semibold text-[#111A17]">{detail.clienteDenominacion}</div>
                {detail.clienteCuitCuil && (
                  <div className="mt-0.5 flex items-center gap-1.5 text-[12.5px] text-[#41514B] tabular">
                    <span>CUIT {formatCuit(detail.clienteCuitCuil)}</span>
                    <CopyButton value={detail.clienteCuitCuil} />
                  </div>
                )}
                <div className="text-[12px] text-[#65766F]">{detail.condicionIva}</div>
              </div>
              <div className="space-y-1 text-[12.5px]">
                <div className="flex justify-between">
                  <span className="text-[#65766F]">Condición de venta</span>
                  <span className="font-medium text-[#111A17]">
                    {detail.condicionVenta === 'CUENTA_CORRIENTE' ? 'Cuenta corriente' : 'Contado'}
                  </span>
                </div>
                <div className="flex justify-between">
                  <span className="text-[#65766F]">Concepto</span>
                  <span className="font-medium text-[#111A17]">
                    {detail.concepto === 'SERVICIOS'
                      ? 'Servicios'
                      : detail.concepto === 'PRODUCTOS_Y_SERVICIOS'
                        ? 'Productos y servicios'
                        : 'Productos'}
                  </span>
                </div>
                {detail.comprobanteAsociadoNumero && (
                  <div className="flex justify-between">
                    <span className="text-[#65766F]">Comprobante asociado</span>
                    <button
                      type="button"
                      onClick={() => detail.comprobanteAsociadoId && setDetailId(detail.comprobanteAsociadoId)}
                      className="font-semibold text-[#0F6B54] tabular hover:underline"
                    >
                      {detail.comprobanteAsociadoNumero}
                    </button>
                  </div>
                )}
                {detail.fechaServicioDesde && (
                  <div className="flex justify-between">
                    <span className="text-[#65766F]">Período servicio</span>
                    <span className="font-medium text-[#111A17] tabular">
                      {formatDateAR(detail.fechaServicioDesde)} – {formatDateAR(detail.fechaServicioHasta)}
                    </span>
                  </div>
                )}
              </div>
            </div>

            {/* Line Items */}
            <div>
              <h3 className="mb-2 text-[12.5px] font-semibold uppercase tracking-wider text-[#65766F]">
                Detalle ({detail.detalles.length})
              </h3>
              <div className="overflow-hidden rounded-xl border border-[#E2E6DF]">
                <table className="w-full border-collapse text-left">
                  <thead>
                    <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                      <th className="px-3.5 py-2">Concepto</th>
                      <th className="px-2.5 py-2 text-right">Cant.</th>
                      <th className="px-2.5 py-2 text-right">Precio unit.</th>
                      <th className="px-3.5 py-2 text-right">Subtotal</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#E2E6DF]/70 text-[13px]">
                    {detail.detalles.map((d) => (
                      <tr key={d.id}>
                        <td className="px-3.5 py-2.5">
                          <div className="font-medium text-[#111A17]">{d.descripcion}</div>
                          <div className="flex items-center gap-2 text-[11.5px] text-[#65766F]">
                            <span className="mono-code">{d.codigoArticulo}</span>
                            {d.porcentajeBonificacion > 0 && (
                              <span className="text-[#0F6B54] tabular">
                                Dto. {formatNumber(d.porcentajeBonificacion)}%
                              </span>
                            )}
                          </div>
                        </td>
                        <td className="px-2.5 py-2.5 text-right tabular text-[#41514B]">
                          {formatNumber(d.cantidad)}
                        </td>
                        <td className="px-2.5 py-2.5 text-right font-medium tabular text-[#41514B]">
                          {formatARS(d.precioUnitario, detail.tipoMonedaSimbolo)}
                        </td>
                        <td className="px-3.5 py-2.5 text-right font-semibold tabular text-[#111A17]">
                          {formatARS(d.importeSubtotal, detail.tipoMonedaSimbolo)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>

              {/* Totals */}
              <div className="mt-3 flex justify-end">
                <div className="w-64 space-y-1.5 text-[13px]">
                  {detail.tipoComprobanteLetra === 'A' && (
                    <>
                      <div className="flex justify-between text-[#65766F]">
                        <span>Subtotal neto</span>
                        <span className="font-medium text-[#111A17] tabular">
                          {formatARS(detail.importeNeto, detail.tipoMonedaSimbolo)}
                        </span>
                      </div>
                      <div className="flex justify-between text-[#65766F]">
                        <span>IVA</span>
                        <span className="font-medium text-[#111A17] tabular">
                          {formatARS(detail.importeIva, detail.tipoMonedaSimbolo)}
                        </span>
                      </div>
                    </>
                  )}
                  <div className="flex justify-between border-t border-[#E2E6DF] pt-2 text-[15px] font-semibold text-[#111A17]">
                    <span>Total</span>
                    <span className="tabular">{formatARS(detail.importeTotal, detail.tipoMonedaSimbolo)}</span>
                  </div>
                </div>
              </div>
            </div>

            {/* Cobros Section */}
            {detail.estado === 'AUTORIZADA' && detail.tipoComprobante.startsWith('FACTURA') && (
              <div className="rounded-xl border border-[#E2E6DF] bg-white p-4">
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <h3 className="text-[13.5px] font-semibold text-[#111A17]">Cobranza</h3>
                    <p className="text-[12px] text-[#65766F] tabular">
                      Cobrado {formatARS(detail.importeCobrado, detail.tipoMonedaSimbolo)} · Saldo{' '}
                      <strong className={detail.importeSaldo > 0 ? 'text-[#B45309]' : 'text-[#047857]'}>
                        {formatARS(detail.importeSaldo, detail.tipoMonedaSimbolo)}
                      </strong>
                    </p>
                  </div>
                  {perms.canRecordPayments && detail.importeSaldo > 0 && !cobroFormOpen && (
                    <button
                      type="button"
                      onClick={() => setCobroFormOpen(true)}
                      className="inline-flex h-8 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3 text-[12px] font-semibold text-white hover:bg-[#0B5542]"
                    >
                      <Wallet className="h-3.5 w-3.5" />
                      Registrar cobro
                    </button>
                  )}
                </div>

                <AnimatePresence>
                  {cobroFormOpen && (
                    <motion.form
                      initial={{ opacity: 0, height: 0 }}
                      animate={{ opacity: 1, height: 'auto' }}
                      exit={{ opacity: 0, height: 0 }}
                      onSubmit={handleRegistrarCobro}
                      className="mt-3.5 space-y-3 overflow-hidden rounded-xl border border-[#B5DFD2] bg-[#EBF7F3]/50 p-3.5"
                    >
                      <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                        <div>
                          <label className="mb-1 block text-[12px] font-medium text-[#111A17]">Monto ($)</label>
                          <input
                            type="number"
                            step="0.01"
                            min="0.01"
                            max={detail.importeSaldo}
                            value={cobroMonto}
                            onChange={(e) => setCobroMonto(e.target.value)}
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                          />
                        </div>
                        <div>
                          <label className="mb-1 block text-[12px] font-medium text-[#111A17]">Medio de pago</label>
                          <Select
                            size="sm"
                            value={cobroMedio}
                            onChange={(v) => setCobroMedio(v as MedioPago)}
                            options={MEDIO_PAGO_OPTIONS}
                          />
                        </div>
                      </div>
                      <div>
                        <label className="mb-1 block text-[12px] font-medium text-[#111A17]">
                          Referencia / comprobante (opcional)
                        </label>
                        <input
                          type="text"
                          value={cobroRef}
                          onChange={(e) => setCobroRef(e.target.value)}
                          placeholder="Ej: Transferencia Banco Galicia #4421"
                          className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] focus:border-[#0F6B54] focus:outline-none"
                        />
                      </div>
                      <div className="flex justify-end gap-2">
                        <button
                          type="button"
                          onClick={() => setCobroFormOpen(false)}
                          className="h-8 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[12px] font-medium text-[#41514B]"
                        >
                          Cancelar
                        </button>
                        <button
                          type="submit"
                          disabled={cobroSaving}
                          className="inline-flex h-8 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3.5 text-[12px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
                        >
                          <Check className="h-3.5 w-3.5" />
                          Confirmar cobro
                        </button>
                      </div>
                    </motion.form>
                  )}
                </AnimatePresence>

                {detailCobros.length > 0 && (
                  <div className="mt-3 divide-y divide-[#E2E6DF]/70 border-t border-[#E2E6DF] pt-2">
                    {detailCobros.map((c) => (
                      <div key={c.id} className="flex items-center justify-between py-2 text-[12.5px]">
                        <div>
                          <span className="font-medium text-[#111A17]">{medioPagoLabel(c.medioPago)}</span>
                          {c.referencia && <span className="ml-2 text-[#65766F]">· {c.referencia}</span>}
                          <div className="text-[11px] text-[#65766F] tabular">{formatDateTimeAR(c.fecha)}</div>
                        </div>
                        <div className="flex items-center gap-2">
                          <span className="font-semibold text-[#047857] tabular">
                            {formatARS(c.monto, detail.tipoMonedaSimbolo)}
                          </span>
                          <button
                            type="button"
                            title="Descargar Recibo X (PDF)"
                            onClick={() =>
                              cobrosApi
                                .descargarReciboPdf(c.id)
                                .catch((e) => toast.error('Error al descargar recibo', e instanceof Error ? e.message : undefined))
                            }
                            className="rounded p-1 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                          >
                            <Download className="h-3.5 w-3.5" />
                          </button>
                          {perms.canRecordPayments && (
                            <a
                              href={buildWhatsappReceiptUrl({
                                telefono: detail.clienteTelefono,
                                cliente: detail.clienteDenominacion,
                                reciboId: c.id,
                                facturaNumero: `${detail.tipoComprobanteCodigoCorto} ${detail.numeroComprobante || `#${detail.id}`}`,
                                monto: c.monto,
                                medioPago: c.medioPago,
                                saldoRestante: detail.importeSaldo,
                              })}
                              target="_blank"
                              rel="noreferrer"
                              title="Enviar recibo por WhatsApp"
                              className="rounded p-1 text-[#0F6B54] hover:bg-[#EBF7F3]"
                            >
                              <MessageCircle className="h-3.5 w-3.5" />
                            </a>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}

            {detail.observaciones && (
              <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3.5 text-[12.5px] text-[#41514B]">
                <span className="font-semibold text-[#111A17]">Observaciones: </span>
                {detail.observaciones}
              </div>
            )}

            {/* Traceability & Audit History */}
            <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8]/60 p-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
                  <History className="h-3.5 w-3.5" />
                  Trazabilidad
                </div>
                {detail.usuarioCargaNombre && (
                  <span className="text-[11.5px] text-[#65766F] tabular">
                    Creado por <strong className="font-semibold text-[#111A17]">@{detail.usuarioCargaNombre}</strong> ·{' '}
                    {formatDateTimeAR(detail.fechaAlta)}
                  </span>
                )}
              </div>

              {detailAudit.length > 0 ? (
                <ol className="mt-3 space-y-2.5 border-l-2 border-[#DCE5DF] pl-3.5">
                  {detailAudit.map((ev) => (
                    <li key={ev.id} className="relative text-[12.5px]">
                      <span
                        className={`absolute -left-[19px] top-1.5 h-2 w-2 rounded-full ring-2 ring-white ${
                          ev.severidad === 'CRITICO'
                            ? 'bg-[#B91C1C]'
                            : ev.severidad === 'IMPORTANTE'
                              ? 'bg-[#0F6B54]'
                              : 'bg-[#93ABA2]'
                        }`}
                      />
                      <div className="text-[#111A17]">{cleanAuditResumen(ev.resumen)}</div>
                      <div className="mt-0.5 text-[11px] text-[#65766F] tabular">
                        @{ev.usuarioNombre} · {formatDateTimeAR(ev.fecha)}
                      </div>
                    </li>
                  ))}
                </ol>
              ) : (
                <p className="mt-2 text-[12px] text-[#65766F] tabular">
                  Última actualización: {formatDateTimeAR(detail.fechaModificacion ?? detail.fechaAlta)}
                  {detail.usuarioModificacionNombre ? ` por @${detail.usuarioModificacionNombre}` : ''}.
                </p>
              )}
            </div>
          </div>
        )}
      </SlideOver>

      {/* Nota de Crédito Modal */}
      <Modal
        open={ncModalOpen}
        onClose={() => !ncSubmitting && setNcModalOpen(false)}
        title="Emitir nota de crédito"
        subtitle={
          detail
            ? `Anula fiscalmente ${detail.tipoComprobanteCodigoCorto} ${detail.numeroComprobante || `#${detail.id}`} (${formatARS(detail.importeTotal, detail.tipoMonedaSimbolo)}) y restituye stock.`
            : undefined
        }
        size="sm"
        footer={
          <>
            <button
              type="button"
              disabled={ncSubmitting}
              onClick={() => setNcModalOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cancelar
            </button>
            <button
              type="button"
              disabled={ncSubmitting}
              onClick={handleEmitirNc}
              className="inline-flex h-9 items-center gap-2 rounded-lg bg-[#B45309] px-4 text-[13px] font-semibold text-white hover:bg-[#92400E] disabled:opacity-60"
            >
              {ncSubmitting && (
                <span className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-white/40 border-t-white" />
              )}
              Emitir nota de crédito
            </button>
          </>
        }
      >
        <div className="space-y-4">
          <div>
            <label className="mb-1.5 block text-[13px] font-medium text-[#111A17]">
              Motivo (opcional)
            </label>
            <textarea
              rows={3}
              value={ncMotivo}
              onChange={(e) => setNcMotivo(e.target.value)}
              placeholder="Ej: Devolución de mercadería o error de facturación"
              className="w-full rounded-lg border border-[#E2E6DF] p-3 text-[13px] text-[#111A17] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <label className="flex cursor-pointer items-start gap-2.5 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3 text-[13px]">
            <input
              type="checkbox"
              checked={ncAutoArca}
              onChange={(e) => setNcAutoArca(e.target.checked)}
              className="mt-0.5 h-4 w-4 rounded accent-[#0F6B54]"
            />
            <span>
              <strong className="font-semibold text-[#111A17]">Autorizar inmediatamente en ARCA</strong>
              <span className="block text-[12px] text-[#65766F]">
                Si lo desmarcás, quedará guardada como borrador para revisar antes de emitir.
              </span>
            </span>
          </label>
        </div>
      </Modal>

      {/* Single Confirm Modal */}
      <ConfirmModal
        open={confirmAction !== null}
        onClose={() => setConfirmAction(null)}
        onConfirm={executeSingleAction}
        loading={actionBusy}
        tone={confirmAction?.type === 'autorizar' ? 'brand' : 'danger'}
        title={
          confirmAction?.type === 'autorizar'
            ? 'Autorizar comprobante ante ARCA'
            : confirmAction?.type === 'anular'
              ? 'Anular comprobante'
              : 'Eliminar borrador'
        }
        confirmLabel={
          confirmAction?.type === 'autorizar'
            ? 'Autorizar comprobante'
            : confirmAction?.type === 'anular'
              ? 'Anular comprobante'
              : 'Eliminar borrador'
        }
        description={
          confirmAction?.type === 'autorizar' ? (
            <>
              Vas a solicitar CAE para <strong>{confirmAction.label}</strong>. Esta operación es fiscalmente
              irreversible y descontará stock de los artículos que lleven inventario.
            </>
          ) : (
            <>
              ¿Confirmás esta acción sobre <strong>{confirmAction?.label}</strong>?
            </>
          )
        }
      />

      {/* Share Public Link Modal (Authorized Invoice) */}
      <SharePublicLinkModal
        open={shareLinkOpen && detail !== null && detail.estado === 'AUTORIZADA'}
        onClose={() => setShareLinkOpen(false)}
        title={detail ? `Enlace público · ${detail.tipoComprobanteCodigoCorto} ${detail.numeroComprobante}` : 'Enlace público'}
        subtitle={
          detail
            ? `${detail.clienteDenominacion} · El cliente podrá consultar el comprobante, copiar el CAE o Alias/CBU y descargar el PDF.`
            : ''
        }
        canManage={perms.canEmitDocuments}
        existingToken={detail?.tokenPublico}
        routePrefix="/c/"
        onEnsureLink={async (regenerar) => {
          const res = await facturasApi.generarEnlacePublico(detail!.id, regenerar);
          setDetail((prev) => (prev ? { ...prev, tokenPublico: res.tokenPublico } : null));
          if (regenerar) toast.success('Enlace público regenerado');
          return res;
        }}
        onRevokeLink={async () => {
          await facturasApi.revocarEnlacePublico(detail!.id);
          setDetail((prev) => (prev ? { ...prev, tokenPublico: null } : null));
          toast.info('Enlace público revocado');
        }}
        onShareWhatsapp={(fullUrl) => {
          if (!detail) return;
          const url = buildWhatsappShareUrl({
            telefono: detail.clienteTelefono,
            cliente: detail.clienteDenominacion,
            comprobante: `${detail.tipoComprobanteCodigoCorto} ${detail.numeroComprobante}`,
            total: detail.importeTotal,
            cae: detail.cae,
            saldoPendiente: detail.importeSaldo,
            aliasCbu: configEmisor?.aliasCbu,
            titularCuenta: configEmisor?.titularCuenta,
            enlacePublico: fullUrl,
          });
          window.open(url, '_blank', 'noopener,noreferrer');
        }}
      />

      {/* Batch ARCA Confirm Modal */}
      <ConfirmModal
        open={batchConfirmOpen}
        onClose={() => setBatchConfirmOpen(false)}
        onConfirm={handleBatchAuthorize}
        loading={batchSubmitting}
        tone="brand"
        title={`Autorizar ${pluralize(selectedIds.length, 'comprobante', 'comprobantes')} en lote`}
        confirmLabel="Autorizar lote"
        description={
          <>
            Se {selectedIds.length === 1 ? 'enviará' : 'enviarán'}{' '}
            <strong>{pluralize(selectedIds.length, 'comprobante', 'comprobantes')}</strong> por un total de{' '}
            <strong className="tabular">{formatARS(selectedTotal)}</strong> a ARCA. Cada comprobante autorizado
            recibirá numeración fiscal definitiva y CAE.
          </>
        }
      />
    </motion.div>
  );
}
