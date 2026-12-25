import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import {
  ArrowRightLeft,
  CheckCircle2,
  ClipboardList,
  Download,
  Link2,
  MessageCircle,
  Package,
  Pencil,
  Plus,
  Search,
  Send,
  Trash2,
  X,
} from 'lucide-react';
import {
  articulosApi,
  catalogosApi,
  fetchClientsExplorerPage,
  presupuestosApi,
  puntosVentaApi,
} from '../api/client';
import type {
  ArticuloPrecio,
  Cliente,
  CondicionIva,
  CondicionVenta,
  EstadoPresupuesto,
  ListaPrecio,
  Presupuesto,
  PuntoVenta,
  TipoMoneda,
} from '../types';
import { buildWhatsappQuoteUrl, formatARS, formatCuit, formatDateAR, formatPtoVta, toIsoDate } from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { ConfirmModal, Modal } from '../components/ui/Modal';
import { EntityExplorerModal } from '../components/ui/EntityExplorerModal';
import { EmptyState, Pagination } from '../components/ui/Pagination';
import { EstadoPresupuestoPill, FiscalStamp } from '../components/ui/StatusPill';
import { SharePublicLinkModal } from '../components/ui/SharePublicLinkModal';

type PreTab = 'TODOS' | 'BORRADOR' | 'ENVIADO' | 'ACEPTADO' | 'FACTURADO' | 'RECHAZADO' | 'VENCIDO';

const PRE_TABS: { key: PreTab; label: string }[] = [
  { key: 'TODOS', label: 'Todos' },
  { key: 'BORRADOR', label: 'Borradores' },
  { key: 'ENVIADO', label: 'Enviados' },
  { key: 'ACEPTADO', label: 'Aceptados' },
  { key: 'FACTURADO', label: 'Facturados' },
  { key: 'RECHAZADO', label: 'Rechazados' },
  { key: 'VENCIDO', label: 'Vencidos' },
];

interface DraftLine {
  key: string;
  articuloId: number;
  codigo: string;
  listaPrecioArticuloId: number;
  descripcion: string;
  cantidad: number;
  precioUnitario: number;
  porcentajeBonificacion: number;
}

export function PresupuestosPage() {
  const navigate = useNavigate();
  const { user, perms, configEmisor } = useAuth();
  const toast = useToast();

  const [tab, setTab] = useState<PreTab>('TODOS');
  const [search, setSearch] = useState('');
  const [debounced, setDebounced] = useState('');
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<Presupuesto[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  // Catalogs for form
  const [puntosVenta, setPuntosVenta] = useState<PuntoVenta[]>([]);
  const [condicionesIva, setCondicionesIva] = useState<CondicionIva[]>([]);
  const [listasPrecio, setListasPrecio] = useState<ListaPrecio[]>([]);
  const [monedas, setMonedas] = useState<TipoMoneda[]>([]);

  // Modal create/edit
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [cliente, setCliente] = useState<Cliente | null>(null);
  const [condicionIvaId, setCondicionIvaId] = useState('');
  const [puntoVentaId, setPuntoVentaId] = useState('');
  const [listaPrecioId, setListaPrecioId] = useState('');
  const [tipoMonedaId, setTipoMonedaId] = useState('');
  const [condicionVenta, setCondicionVenta] = useState<CondicionVenta>('CONTADO');
  const [fechaValidez, setFechaValidez] = useState('');
  const [observaciones, setObservaciones] = useState('');
  const [lines, setLines] = useState<DraftLine[]>([]);
  const [saving, setSaving] = useState(false);

  const [clienteExplorerOpen, setClienteExplorerOpen] = useState(false);
  const [artExplorerOpen, setArtExplorerOpen] = useState(false);

  const [convertTarget, setConvertTarget] = useState<Presupuesto | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<Presupuesto | null>(null);
  const [shareTarget, setShareTarget] = useState<Presupuesto | null>(null);
  const [busyAction, setBusyAction] = useState(false);

  useEffect(() => {
    Promise.all([
      puntosVentaApi.listar(false),
      catalogosApi.condicionesIva(),
      catalogosApi.listasPrecio(),
      catalogosApi.tiposMoneda(),
    ])
      .then(([p, i, l, m]) => {
        setPuntosVenta(p);
        setCondicionesIva(i);
        setListasPrecio(l);
        setMonedas(m);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    const t = setTimeout(() => {
      setDebounced(search.trim());
      setPage(0);
    }, 240);
    return () => clearTimeout(t);
  }, [search]);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await presupuestosApi.listar({
        estado: tab === 'TODOS' ? undefined : (tab as EstadoPresupuesto),
        busqueda: debounced || undefined,
        pagina: page,
        tamanio: 20,
      });
      setRows(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
    } catch (err) {
      toast.error('Error al cargar presupuestos', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [tab, debounced, page, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const openNew = () => {
    const defPdv = user?.puntoVentaDefaultId ?? configEmisor?.puntoVentaDefaultId ?? puntosVenta[0]?.id;
    const defLista = user?.listaPrecioDefaultId ?? configEmisor?.listaPrecioDefaultId ?? listasPrecio[0]?.id;
    const defMon = monedas.find((m) => m.codigoAfip === 1)?.id ?? monedas[0]?.id;
    const in15 = new Date();
    in15.setDate(in15.getDate() + 15);

    setEditingId(null);
    setCliente(null);
    setCondicionIvaId(condicionesIva[0] ? String(condicionesIva[0].id) : '');
    setPuntoVentaId(defPdv ? String(defPdv) : '');
    setListaPrecioId(defLista ? String(defLista) : '');
    setTipoMonedaId(defMon ? String(defMon) : '');
    setCondicionVenta('CONTADO');
    setFechaValidez(toIsoDate(in15));
    setObservaciones('');
    setLines([]);
    setModalOpen(true);
  };

  const openEdit = async (id: number) => {
    try {
      const pre = await presupuestosApi.obtener(id);
      setEditingId(pre.id);
      setCliente(
        pre.clienteId !== null
          ? {
              id: pre.clienteId,
              denominacion: pre.clienteDenominacion,
              cuitCuil: pre.clienteCuitCuil ?? '',
              condicionIvaId: pre.condicionIvaId,
              condicionIvaDenominacion: pre.condicionIva,
              listaPrecioDefaultId: pre.listaPrecioId,
              listaPrecioDefaultDenominacion: pre.listaPrecioDenominacion,
            }
          : null
      );
      setCondicionIvaId(String(pre.condicionIvaId));
      setPuntoVentaId(String(pre.puntoVentaId));
      setListaPrecioId(
        pre.listaPrecioId
          ? String(pre.listaPrecioId)
          : listasPrecio[0]
            ? String(listasPrecio[0].id)
            : ''
      );
      setTipoMonedaId(String(pre.tipoMonedaId));
      setCondicionVenta(pre.condicionVenta);
      setFechaValidez(pre.fechaValidez ?? '');
      setObservaciones(pre.observaciones ?? '');
      setLines(
        (pre.detalles ?? []).map((d, idx) => ({
          key: `${d.id}-${idx}`,
          articuloId: d.articuloId,
          codigo: d.codigoArticulo,
          listaPrecioArticuloId: d.listaPrecioArticuloId,
          descripcion: d.descripcion,
          cantidad: d.cantidad,
          precioUnitario: Number(d.precioUnitario),
          porcentajeBonificacion: d.porcentajeBonificacion,
        }))
      );
      setModalOpen(true);
    } catch (err) {
      toast.error('No pudimos cargar el presupuesto', err instanceof Error ? err.message : undefined);
    }
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!cliente) {
      toast.warning('Elegí un cliente');
      return;
    }
    if (!condicionIvaId || !puntoVentaId || !tipoMonedaId) {
      toast.warning('Completá condición frente al IVA y punto de venta');
      return;
    }
    if (lines.length === 0) {
      toast.warning('Agregá al menos un ítem al presupuesto');
      return;
    }
    if (lines.some((l) => !l.cantidad || l.cantidad <= 0)) {
      toast.warning('Todas las líneas deben tener una cantidad mayor a cero');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        clienteId: cliente.id,
        condicionIvaId: Number(condicionIvaId),
        puntoVentaId: Number(puntoVentaId),
        tipoMonedaId: Number(tipoMonedaId),
        listaPrecioId: listaPrecioId ? Number(listaPrecioId) : null,
        condicionVenta,
        fechaValidez: fechaValidez || null,
        observaciones: observaciones.trim() || null,
        detalles: lines.map((l) => ({
          articuloId: l.articuloId,
          listaPrecioArticuloId: l.listaPrecioArticuloId,
          descripcion: l.descripcion,
          cantidad: l.cantidad,
          porcentajeBonificacion: l.porcentajeBonificacion,
        })),
      };
      if (editingId) {
        await presupuestosApi.actualizar(editingId, payload);
        toast.success('Presupuesto actualizado');
      } else {
        await presupuestosApi.crear(payload);
        toast.success('Presupuesto creado');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error('Error al guardar presupuesto', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const handleChangeEstado = async (id: number, estado: EstadoPresupuesto) => {
    try {
      await presupuestosApi.cambiarEstado(id, estado);
      toast.success(`Presupuesto marcado como ${estado.toLowerCase()}`);
      load();
    } catch (err) {
      toast.error('No se pudo actualizar el estado', err instanceof Error ? err.message : undefined);
    }
  };

  const handleConvert = async () => {
    if (!convertTarget) return;
    setBusyAction(true);
    try {
      const fac = await presupuestosApi.convertirAFactura(convertTarget.id);
      toast.success(
        'Presupuesto convertido en borrador de factura',
        'Revisalo y autorizalo ante ARCA cuando estés listo.'
      );
      setConvertTarget(null);
      navigate(`/comprobantes/${fac.id}/editar`);
    } catch (err) {
      toast.error('No se pudo convertir el presupuesto', err instanceof Error ? err.message : undefined);
    } finally {
      setBusyAction(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setBusyAction(true);
    try {
      await presupuestosApi.eliminar(deleteTarget.id);
      toast.success('Presupuesto eliminado');
      setDeleteTarget(null);
      load();
    } catch (err) {
      toast.error('No se pudo eliminar', err instanceof Error ? err.message : undefined);
    } finally {
      setBusyAction(false);
    }
  };

  const fetchArticles = useCallback(
    async ({ query, page: p, size }: { query: string; page: number; size: number }) => {
      if (!listaPrecioId) return { items: [], totalPages: 0, totalElements: 0 };
      const res = await articulosApi.buscar({
        listaPrecioId: Number(listaPrecioId),
        termino: query,
        page: p,
        size,
      });
      return { items: res.contenido, totalPages: res.totalPaginas, totalElements: res.totalElementos };
    },
    [listaPrecioId]
  );

  const activeMonedaSymbol = monedas.find((m) => String(m.id) === tipoMonedaId)?.simbolo ?? '$';

  const modalTotal = lines.reduce(
    (acc, l) => acc + l.cantidad * l.precioUnitario * (1 - (l.porcentajeBonificacion || 0) / 100),
    0
  );

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5"
    >
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">Presupuestos</h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Cotizaciones comerciales no fiscales con conversión en un clic a comprobante ARCA.
          </p>
        </div>
        {perms.canEmitDocuments && (
          <button
            type="button"
            onClick={openNew}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542]"
          >
            <Plus className="h-4 w-4" />
            Nuevo presupuesto
          </button>
        )}
      </div>

      {/* Toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
          {PRE_TABS.map((t) => {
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
                    layoutId="presupuestos-tab-pill"
                    transition={{ type: 'spring', stiffness: 450, damping: 35 }}
                    className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
                  />
                )}
                <span className="relative z-10">{t.label}</span>
              </button>
            );
          })}
        </div>

        <div className="relative w-full sm:w-80">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Número o cliente..."
            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white pl-9 pr-8 text-[13px] focus:border-[#0F6B54] focus:outline-none"
          />
          {search && (
            <button
              type="button"
              onClick={() => setSearch('')}
              aria-label="Limpiar búsqueda"
              className="absolute right-2 top-1/2 -translate-y-1/2 text-[#65766F] hover:text-[#111A17]"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
        </div>
      </div>

      {/* Table */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[760px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="px-4 py-3">Presupuesto</th>
                <th className="px-3 py-3">Cliente</th>
                <th className="px-3 py-3">Validez</th>
                <th className="px-3 py-3">Estado</th>
                <th className="px-3 py-3 text-right">Total</th>
                <th className="table-sticky-right bg-[#F9FAF8] px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 5 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={6} className="px-4 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={6}>
                    <EmptyState
                      icon={<ClipboardList className="h-6 w-6" />}
                      title={
                        debounced || tab !== 'TODOS'
                          ? 'No encontramos presupuestos'
                          : 'Sin presupuestos aún'
                      }
                      description={
                        debounced || tab !== 'TODOS'
                          ? 'Probá ajustando el estado o el término de búsqueda.'
                          : perms.canEmitDocuments
                            ? 'Armá cotizaciones en segundos, descargalas en PDF y convertilas en factura con un clic.'
                            : 'Todavía no hay presupuestos cargados.'
                      }
                      action={
                        perms.canEmitDocuments && !debounced && tab === 'TODOS' ? (
                          <button
                            type="button"
                            onClick={openNew}
                            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
                          >
                            <Plus className="h-4 w-4" />
                            Crear presupuesto
                          </button>
                        ) : undefined
                      }
                    />
                  </td>
                </tr>
              ) : (
                rows.map((row) => (
                  <tr key={row.id} className="bg-white hover:bg-[#F9FAF8]">
                    <td className="whitespace-nowrap px-4 py-3.5">
                      <div className="flex items-center gap-2.5">
                        <FiscalStamp code="PRE" />
                        <div>
                          <div className="text-[13.5px] font-semibold text-[#111A17] tabular">
                            {row.numeroFormateado}
                          </div>
                          <div className="text-[11.5px] text-[#65766F] tabular">
                            {formatDateAR(row.fechaEmision)}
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
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5 text-[13px] text-[#41514B] tabular">
                      {formatDateAR(row.fechaValidez)}
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5">
                      <EstadoPresupuestoPill estado={row.estado} />
                      {row.comentarioCliente && (
                        <div
                          title={row.comentarioCliente}
                          className="mt-1 max-w-[180px] truncate text-[11px] text-[#65766F]"
                        >
                          “{row.comentarioCliente}”
                        </div>
                      )}
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5 text-right text-[13.5px] font-semibold text-[#111A17] tabular">
                      {formatARS(row.importeTotal, row.tipoMonedaSimbolo)}
                    </td>
                    <td className="table-sticky-right bg-inherit px-4 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1">
                        {perms.canEmitDocuments &&
                          (row.estado === 'BORRADOR' || row.estado === 'ENVIADO' || row.estado === 'ACEPTADO') && (
                            <button
                              type="button"
                              onClick={() => setConvertTarget(row)}
                              title="Convertir a factura"
                              className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 text-[12px] font-semibold text-[#0B5542] transition hover:bg-[#daf0e8]"
                            >
                              <ArrowRightLeft className="h-3.5 w-3.5" />
                              Facturar
                            </button>
                          )}
                        {perms.canEmitDocuments && row.estado === 'BORRADOR' && (
                          <button
                            type="button"
                            title="Marcar como enviado"
                            onClick={() => handleChangeEstado(row.id, 'ENVIADO')}
                            className="rounded-lg p-1.5 text-[#1D4ED8] hover:bg-[#EFF6FF]"
                          >
                            <Send className="h-4 w-4" />
                          </button>
                        )}
                        {perms.canEmitDocuments && row.estado === 'ENVIADO' && (
                          <button
                            type="button"
                            title="Marcar como aceptado"
                            onClick={() => handleChangeEstado(row.id, 'ACEPTADO')}
                            className="rounded-lg p-1.5 text-[#047857] hover:bg-[#ECFDF5]"
                          >
                            <CheckCircle2 className="h-4 w-4" />
                          </button>
                        )}
                        <button
                          type="button"
                          title="Descargar PDF"
                          onClick={() =>
                            presupuestosApi
                              .descargarPdf(row.id, `presupuesto-${row.numeroFormateado}.pdf`)
                              .catch((e) => toast.error('Error al descargar PDF', e instanceof Error ? e.message : undefined))
                          }
                          className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                        >
                          <Download className="h-4 w-4" />
                        </button>
                        {(perms.canEmitDocuments || Boolean(row.tokenPublico)) && (
                          <button
                            type="button"
                            title={row.tokenPublico ? 'Enlace público activo' : 'Compartir enlace público'}
                            onClick={() => setShareTarget(row)}
                            className={`rounded-lg p-1.5 transition ${
                              row.tokenPublico
                                ? 'text-[#0F6B54] hover:bg-[#EBF7F3]'
                                : 'text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]'
                            }`}
                          >
                            <Link2 className="h-4 w-4" />
                          </button>
                        )}
                        {perms.canEmitDocuments && (
                          <button
                            type="button"
                            title="Descargar PDF y enviar por WhatsApp"
                            onClick={async () => {
                              let enlacePublico = row.tokenPublico
                                ? `${window.location.origin}/p/${row.tokenPublico}`
                                : null;
                              if (!enlacePublico) {
                                try {
                                  const link = await presupuestosApi.generarEnlacePublico(row.id);
                                  enlacePublico = `${window.location.origin}${link.rutaPublica}`;
                                  setRows((prev) =>
                                    prev.map((r) => (r.id === row.id ? { ...r, tokenPublico: link.tokenPublico } : r))
                                  );
                                } catch {
                                  // continuar sin enlace público si falla
                                }
                              }
                              let pdfOk = false;
                              try {
                                await presupuestosApi.descargarPdf(row.id, `presupuesto-${row.numeroFormateado}.pdf`);
                                pdfOk = true;
                              } catch {
                                // continuar abriendo WhatsApp
                              }
                              const url = buildWhatsappQuoteUrl({
                                cliente: row.clienteDenominacion,
                                numero: row.numeroFormateado,
                                total: row.importeTotal,
                                validez: row.fechaValidez,
                                enlacePublico,
                              });
                              window.open(url, '_blank', 'noopener,noreferrer');
                              if (pdfOk) {
                                toast.info(
                                  enlacePublico
                                    ? 'PDF descargado y WhatsApp abierto con enlace público'
                                    : 'PDF descargado y WhatsApp abierto'
                                );
                              } else {
                                toast.warning(
                                  'WhatsApp abierto, pero no pudimos descargar el PDF',
                                  'Podés descargarlo manualmente desde el listado.'
                                );
                              }
                            }}
                            className="rounded-lg p-1.5 text-[#0F6B54] hover:bg-[#EBF7F3]"
                          >
                            <MessageCircle className="h-4 w-4" />
                          </button>
                        )}
                        {perms.canEmitDocuments && row.estado !== 'FACTURADO' && (
                          <>
                            {row.estado !== 'RECHAZADO' && row.estado !== 'VENCIDO' && (
                              <button
                                type="button"
                                title="Editar"
                                onClick={() => openEdit(row.id)}
                                className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                              >
                                <Pencil className="h-4 w-4" />
                              </button>
                            )}
                            <button
                              type="button"
                              title="Eliminar"
                              onClick={() => setDeleteTarget(row)}
                              className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#FEF2F2] hover:text-[#B91C1C]"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </>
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

      {/* Create / Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editingId ? 'Editar presupuesto' : 'Nuevo presupuesto'}
        subtitle="Documento no fiscal · Podés convertirlo a factura en un clic."
        size="lg"
        footer={
          <>
            <button
              type="button"
              onClick={() => setModalOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="presupuesto-form"
              disabled={saving}
              className="inline-flex h-9 items-center gap-2 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
            >
              {saving ? 'Guardando...' : 'Guardar presupuesto'}
            </button>
          </>
        }
      >
        <form id="presupuesto-form" onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Cliente *</label>
              <button
                type="button"
                onClick={() => setClienteExplorerOpen(true)}
                className="flex h-[42px] w-full items-center justify-between rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3.5 text-left text-[13.5px] hover:border-[#C5CCC0] hover:bg-white"
              >
                <span className={cliente ? 'truncate font-medium text-[#111A17]' : 'text-[#65766F]'}>
                  {cliente ? `${cliente.denominacion} (${formatCuit(cliente.cuitCuil)})` : 'Elegir cliente...'}
                </span>
                <Search className="h-4 w-4 shrink-0 text-[#65766F]" />
              </button>
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Condición IVA *</label>
              <Select
                value={condicionIvaId}
                onChange={setCondicionIvaId}
                options={condicionesIva.map((c) => ({ value: String(c.id), label: c.denominacion }))}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Punto de venta</label>
              <Select
                value={puntoVentaId}
                onChange={setPuntoVentaId}
                options={puntosVenta.map((p) => ({
                  value: String(p.id),
                  label: `${formatPtoVta(p.numero)} · ${p.descripcion}`,
                }))}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Lista de precios</label>
              <Select
                value={listaPrecioId}
                onChange={setListaPrecioId}
                options={listasPrecio.map((l) => ({ value: String(l.id), label: l.denominacion }))}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Condición de venta</label>
              <Select
                value={condicionVenta}
                onChange={(v) => setCondicionVenta(v as CondicionVenta)}
                options={[
                  { value: 'CONTADO', label: 'Contado' },
                  { value: 'CUENTA_CORRIENTE', label: 'Cuenta corriente' },
                ]}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Válido hasta</label>
              <input
                type="date"
                value={fechaValidez}
                onChange={(e) => setFechaValidez(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
          </div>

          {/* Lines */}
          <div className="rounded-xl border border-[#E2E6DF] p-3.5">
            <div className="mb-2.5 flex items-center justify-between">
              <span className="text-[12.5px] font-semibold text-[#111A17]">Ítems ({lines.length})</span>
              <button
                type="button"
                onClick={() => setArtExplorerOpen(true)}
                className="inline-flex h-8 items-center gap-1.5 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3 text-[12px] font-semibold text-[#0B5542] hover:bg-[#daf0e8]"
              >
                <Package className="h-3.5 w-3.5" />
                Agregar artículo
              </button>
            </div>
            {lines.length === 0 ? (
              <p className="py-5 text-center text-[13px] text-[#65766F]">
                Sin artículos cargados todavía.
              </p>
            ) : (
              <div className="divide-y divide-[#E2E6DF]/70">
                {lines.map((l) => (
                  <div key={l.key} className="flex flex-wrap items-center gap-2 py-2 text-[13px]">
                    <div className="min-w-[180px] flex-1 font-medium text-[#111A17]">
                      {l.descripcion}
                      <span className="ml-2 mono-code text-[11px] text-[#65766F]">{l.codigo}</span>
                    </div>
                    <input
                      type="number"
                      min="0.01"
                      step="any"
                      value={l.cantidad === 0 ? '' : l.cantidad}
                      onChange={(e) =>
                        setLines((prev) =>
                          prev.map((x) =>
                            x.key === l.key
                              ? {
                                  ...x,
                                  cantidad: e.target.value === '' ? 0 : Math.max(0, Number(e.target.value)),
                                }
                              : x
                          )
                        )
                      }
                      className="h-8 w-20 rounded-md border border-[#E2E6DF] px-2 text-right tabular"
                    />
                    <span className="w-28 text-right font-semibold tabular">
                      {formatARS(
                        l.cantidad * l.precioUnitario * (1 - (l.porcentajeBonificacion || 0) / 100),
                        activeMonedaSymbol
                      )}
                    </span>
                    <button
                      type="button"
                      onClick={() => setLines((prev) => prev.filter((x) => x.key !== l.key))}
                      className="rounded p-1 text-[#65766F] hover:text-[#B91C1C]"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                ))}
              </div>
            )}
            <div className="mt-3 flex justify-end border-t border-[#E2E6DF] pt-2.5 text-[14.5px] font-semibold text-[#111A17] tabular">
              Total: {formatARS(modalTotal, activeMonedaSymbol)}
            </div>
          </div>

          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Observaciones</label>
            <textarea
              rows={2}
              value={observaciones}
              onChange={(e) => setObservaciones(e.target.value)}
              placeholder="Condiciones de entrega, validez o notas..."
              className="w-full rounded-lg border border-[#E2E6DF] p-2.5 text-[13px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
        </form>
      </Modal>

      <EntityExplorerModal<Cliente>
        open={clienteExplorerOpen}
        onClose={() => setClienteExplorerOpen(false)}
        title="Elegir cliente"
        searchPlaceholder="Razón social o CUIT..."
        fetchPage={fetchClientsExplorerPage}
        getRowKey={(c) => c.id}
        onSelect={(c) => {
          setCliente(c);
          if (c.condicionIvaId) setCondicionIvaId(String(c.condicionIvaId));
          if (c.listaPrecioDefaultId) setListaPrecioId(String(c.listaPrecioDefaultId));
        }}
        columns={[
          { key: 'd', header: 'Cliente', render: (c) => <span className="font-medium">{c.denominacion}</span> },
          { key: 'c', header: 'CUIT', render: (c) => <span className="tabular">{formatCuit(c.cuitCuil)}</span> },
        ]}
      />

      <EntityExplorerModal<ArticuloPrecio>
        open={artExplorerOpen}
        onClose={() => setArtExplorerOpen(false)}
        title="Agregar artículo al presupuesto"
        searchPlaceholder="Código o descripción..."
        fetchPage={fetchArticles}
        getRowKey={(a) => a.id}
        onSelect={(a) =>
          setLines((prev) => [
            ...prev,
            {
              key: `${a.id}-${Date.now()}-${Math.random()}`,
              articuloId: a.id,
              codigo: a.codigo,
              listaPrecioArticuloId: a.listaPrecioArticuloId,
              descripcion: a.denominacion,
              cantidad: 1,
              precioUnitario: Number(a.precioVenta),
              porcentajeBonificacion: 0,
            },
          ])
        }
        columns={[
          { key: 'cod', header: 'Código', render: (a) => <span className="mono-code text-[12px]">{a.codigo}</span> },
          { key: 'den', header: 'Descripción', render: (a) => <span className="font-medium">{a.denominacion}</span> },
          { key: 'p', header: 'Precio', align: 'right', render: (a) => <span className="font-semibold tabular">{formatARS(a.precioVenta, activeMonedaSymbol)}</span> },
        ]}
      />

      <ConfirmModal
        open={convertTarget !== null}
        onClose={() => setConvertTarget(null)}
        onConfirm={handleConvert}
        loading={busyAction}
        tone="brand"
        title="Convertir presupuesto en factura"
        confirmLabel="Convertir a borrador"
        description={
          <>
            Se generará un borrador de factura a partir de <strong>{convertTarget?.numeroFormateado}</strong>{' '}
            ({convertTarget?.clienteDenominacion},{' '}
            <strong className="tabular">
              {formatARS(convertTarget?.importeTotal, convertTarget?.tipoMonedaSimbolo)}
            </strong>
            ). Luego podrás revisarlo y autorizarlo ante ARCA.
          </>
        }
      />

      <SharePublicLinkModal
        open={shareTarget !== null}
        onClose={() => setShareTarget(null)}
        title={shareTarget ? `Compartir ${shareTarget.numeroFormateado}` : 'Compartir presupuesto'}
        subtitle={
          shareTarget
            ? `${shareTarget.clienteDenominacion} · El cliente podrá revisar el presupuesto, bajar el PDF y aprobarlo online.`
            : ''
        }
        canManage={perms.canEmitDocuments}
        existingToken={shareTarget?.tokenPublico}
        routePrefix="/p/"
        onEnsureLink={async (regenerar) => {
          const res = await presupuestosApi.generarEnlacePublico(shareTarget!.id, regenerar);
          setRows((prev) =>
            prev.map((r) => (r.id === shareTarget!.id ? { ...r, tokenPublico: res.tokenPublico } : r))
          );
          setShareTarget((prev) => (prev ? { ...prev, tokenPublico: res.tokenPublico } : null));
          if (regenerar) toast.success('Enlace público regenerado');
          return res;
        }}
        onRevokeLink={async () => {
          await presupuestosApi.revocarEnlacePublico(shareTarget!.id);
          setRows((prev) =>
            prev.map((r) => (r.id === shareTarget!.id ? { ...r, tokenPublico: null } : r))
          );
          toast.info('Enlace público revocado');
        }}
        onShareWhatsapp={(fullUrl) => {
          if (!shareTarget) return;
          const url = buildWhatsappQuoteUrl({
            cliente: shareTarget.clienteDenominacion,
            numero: shareTarget.numeroFormateado,
            total: shareTarget.importeTotal,
            validez: shareTarget.fechaValidez,
            enlacePublico: fullUrl,
          });
          window.open(url, '_blank', 'noopener,noreferrer');
        }}
      />

      <ConfirmModal
        open={deleteTarget !== null}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        loading={busyAction}
        tone="danger"
        title="Eliminar presupuesto"
        confirmLabel="Eliminar"
        description={
          <>
            ¿Confirmás la eliminación de <strong>{deleteTarget?.numeroFormateado}</strong>?
          </>
        }
      />
    </motion.div>
  );
}
