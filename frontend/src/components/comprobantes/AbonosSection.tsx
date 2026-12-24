import React, { useCallback, useEffect, useState } from 'react';
import {
  CalendarClock,
  Package,
  Pause,
  Pencil,
  Play,
  Plus,
  Search,
  Sparkles,
  Trash2,
} from 'lucide-react';
import {
  abonosApi,
  articulosApi,
  catalogosApi,
  clientesApi,
  puntosVentaApi,
} from '../../api/client';
import type {
  AbonoMensual,
  ArticuloPrecio,
  Cliente,
  CondicionIva,
  CondicionVenta,
  FrecuenciaAbono,
  ListaPrecio,
  PuntoVenta,
  TipoMoneda,
} from '../../types';
import { formatARS, formatCuit, formatDateAR, formatPtoVta } from '../../utils/format';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { Select } from '../ui/Select';
import { ConfirmModal, Modal } from '../ui/Modal';
import { EntityExplorerModal } from '../ui/EntityExplorerModal';
import { EmptyState } from '../ui/Pagination';

interface AbonoLine {
  key: string;
  articuloId: number;
  codigo: string;
  listaPrecioArticuloId: number;
  descripcion: string;
  cantidad: number;
  precioUnitario: number;
  porcentajeBonificacion: number;
  alicuotaIva: number;
}

const FREQ_OPTIONS = [
  { value: 'MENSUAL', label: 'Mensual' },
  { value: 'BIMESTRAL', label: 'Bimestral' },
  { value: 'TRIMESTRAL', label: 'Trimestral' },
];

export function AbonosSection({
  onDraftsGenerated,
  onPendingCountChange,
}: {
  onDraftsGenerated: () => void;
  onPendingCountChange?: (count: number) => void;
}) {
  const { user, perms, configEmisor } = useAuth();
  const toast = useToast();

  const [abonos, setAbonos] = useState<AbonoMensual[]>([]);
  const [loading, setLoading] = useState(true);
  const [generating, setGenerating] = useState(false);

  // Catalogs
  const [pdvs, setPdvs] = useState<PuntoVenta[]>([]);
  const [ivas, setIvas] = useState<CondicionIva[]>([]);
  const [listas, setListas] = useState<ListaPrecio[]>([]);
  const [monedas, setMonedas] = useState<TipoMoneda[]>([]);

  // Create / Edit Modal
  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [nombre, setNombre] = useState('');
  const [cliente, setCliente] = useState<Cliente | null>(null);
  const [condicionIvaId, setCondicionIvaId] = useState('');
  const [puntoVentaId, setPuntoVentaId] = useState('');
  const [listaPrecioId, setListaPrecioId] = useState('');
  const [tipoMonedaId, setTipoMonedaId] = useState('');
  const [condicionVenta, setCondicionVenta] = useState<CondicionVenta>('CUENTA_CORRIENTE');
  const [frecuencia, setFrecuencia] = useState<FrecuenciaAbono>('MENSUAL');
  const [diaEmision, setDiaEmision] = useState('5');
  const [observaciones, setObservaciones] = useState('');
  const [lines, setLines] = useState<AbonoLine[]>([]);
  const [saving, setSaving] = useState(false);

  const [cliExplorerOpen, setCliExplorerOpen] = useState(false);
  const [artExplorerOpen, setArtExplorerOpen] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<AbonoMensual | null>(null);
  const [deleting, setDeleting] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const list = await abonosApi.listar();
      setAbonos(list);
      onPendingCountChange?.(list.filter((a) => a.pendientePeriodoActual).length);
    } catch (err) {
      toast.error('Error al cargar abonos', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [toast, onPendingCountChange]);

  useEffect(() => {
    load();
    Promise.all([
      puntosVentaApi.listar(false),
      catalogosApi.condicionesIva(),
      catalogosApi.listasPrecio(),
      catalogosApi.tiposMoneda(),
    ])
      .then(([p, i, l, m]) => {
        setPdvs(p);
        setIvas(i);
        setListas(l);
        setMonedas(m);
      })
      .catch(() => {});
  }, [load]);

  const openNew = () => {
    const defPdv = user?.puntoVentaDefaultId ?? configEmisor?.puntoVentaDefaultId ?? pdvs[0]?.id;
    const defLista = user?.listaPrecioDefaultId ?? configEmisor?.listaPrecioDefaultId ?? listas[0]?.id;
    const defMon = monedas.find((m) => m.codigoAfip === 1)?.id ?? monedas[0]?.id;
    setEditingId(null);
    setNombre('');
    setCliente(null);
    setCondicionIvaId(ivas[0] ? String(ivas[0].id) : '');
    setPuntoVentaId(defPdv ? String(defPdv) : '');
    setListaPrecioId(defLista ? String(defLista) : '');
    setTipoMonedaId(defMon ? String(defMon) : '');
    setCondicionVenta('CUENTA_CORRIENTE');
    setFrecuencia('MENSUAL');
    setDiaEmision('5');
    setObservaciones('');
    setLines([]);
    setModalOpen(true);
  };

  const openEdit = (a: AbonoMensual) => {
    setEditingId(a.id);
    setNombre(a.nombre);
    setCliente({
      id: a.clienteId,
      denominacion: a.clienteDenominacion,
      cuitCuil: a.clienteCuitCuil,
      condicionIvaId: a.condicionIvaId,
      condicionIvaDenominacion: a.condicionIva,
      listaPrecioDefaultId: a.listaPrecioId,
      listaPrecioDefaultDenominacion: a.listaPrecioDenominacion,
    });
    setCondicionIvaId(String(a.condicionIvaId));
    setPuntoVentaId(String(a.puntoVentaId));
    setListaPrecioId(a.listaPrecioId ? String(a.listaPrecioId) : listas[0] ? String(listas[0].id) : '');
    setTipoMonedaId(String(a.tipoMonedaId));
    setCondicionVenta(a.condicionVenta);
    setFrecuencia(a.frecuencia);
    setDiaEmision(String(a.diaEmision));
    setObservaciones(a.observaciones ?? '');
    setLines(
      a.detalles.map((d, idx) => ({
        key: `${d.id}-${idx}`,
        articuloId: d.articuloId,
        codigo: d.codigoArticulo,
        listaPrecioArticuloId: d.listaPrecioArticuloId,
        descripcion: d.descripcion,
        cantidad: d.cantidad,
        precioUnitario: Number(d.precioUnitario),
        porcentajeBonificacion: d.porcentajeBonificacion,
        alicuotaIva: Number(d.alicuotaIva ?? 21),
      }))
    );
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!nombre.trim() || !cliente || lines.length === 0) {
      toast.warning('Completá nombre, cliente y al menos un artículo o servicio');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        nombre: nombre.trim(),
        clienteId: cliente.id,
        condicionIvaId: Number(condicionIvaId),
        puntoVentaId: Number(puntoVentaId),
        tipoMonedaId: Number(tipoMonedaId),
        listaPrecioId: listaPrecioId ? Number(listaPrecioId) : null,
        condicionVenta,
        frecuencia,
        diaEmision: Math.min(28, Math.max(1, Number(diaEmision) || 1)),
        observaciones: observaciones.trim() || null,
        detalles: lines.map((l) => ({
          articuloId: l.articuloId,
          listaPrecioArticuloId: l.listaPrecioArticuloId,
          descripcion: l.descripcion,
          cantidad: l.cantidad,
          porcentajeBonificacion: l.porcentajeBonificacion,
          alicuotaIva: l.alicuotaIva,
        })),
      };
      if (editingId) {
        await abonosApi.actualizar(editingId, payload);
        toast.success('Abono actualizado');
      } else {
        await abonosApi.crear(payload);
        toast.success('Abono creado');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error('No se pudo guardar el abono', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const handleGenerate = async (abonoIds?: number[]) => {
    setGenerating(true);
    try {
      const res = await abonosApi.generarPendientes(abonoIds);
      if (res.cantidad === 0) {
        toast.info('Todos los abonos activos ya fueron generados este mes');
      } else {
        toast.success(
          `${res.cantidad} ${res.cantidad === 1 ? 'borrador generado' : 'borradores generados'}`,
          'Ya podés seleccionarlos y autorizarlos en lote ante ARCA.'
        );
        await load();
        onDraftsGenerated();
      }
    } catch (err) {
      toast.error('No se pudieron generar los borradores', err instanceof Error ? err.message : undefined);
    } finally {
      setGenerating(false);
    }
  };

  const handleToggleActivo = async (a: AbonoMensual) => {
    try {
      await abonosApi.cambiarActivo(a.id, !a.activo);
      toast.success(a.activo ? 'Abono pausado' : 'Abono reactivado');
      load();
    } catch (err) {
      toast.error('No se pudo actualizar el abono', err instanceof Error ? err.message : undefined);
    }
  };

  const fetchClients = useCallback(async ({ query, page, size }: { query: string; page: number; size: number }) => {
    const isDigits = /^\d+$/.test(query.replace(/-/g, ''));
    const res = await clientesApi.buscar({
      cuit: isDigits ? query : '',
      razonSocial: isDigits ? '' : query,
      page,
      size,
    });
    return { items: res.contenido, totalPages: res.totalPaginas, totalElements: res.totalElementos };
  }, []);

  const fetchArticles = useCallback(
    async ({ query, page, size }: { query: string; page: number; size: number }) => {
      if (!listaPrecioId) return { items: [], totalPages: 0, totalElements: 0 };
      const res = await articulosApi.buscar({ listaPrecioId: Number(listaPrecioId), termino: query, page, size });
      return { items: res.contenido, totalPages: res.totalPaginas, totalElements: res.totalElementos };
    },
    [listaPrecioId]
  );

  const pendingList = abonos.filter((a) => a.pendientePeriodoActual);
  const modalTotal = lines.reduce(
    (acc, l) => acc + l.cantidad * l.precioUnitario * (1 - (l.porcentajeBonificacion || 0) / 100),
    0
  );

  return (
    <div className="space-y-4">
      {/* Banner for pending monthly drafts */}
      {perms.canEmitDocuments && pendingList.length > 0 && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-[#B5DFD2] bg-[#EBF7F3] px-5 py-3.5">
          <div className="flex items-center gap-3 text-[13.5px] text-[#0B5542]">
            <Sparkles className="h-4.5 w-4.5 shrink-0 text-[#0F6B54]" />
            <span>
              Tenés <strong className="font-semibold">{pendingList.length}</strong>{' '}
              {pendingList.length === 1 ? 'abono pendiente' : 'abonos pendientes'} de facturar este mes.
            </span>
          </div>
          <button
            type="button"
            disabled={generating}
            onClick={() => handleGenerate()}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm hover:bg-[#0B5542] disabled:opacity-60"
          >
            <Sparkles className="h-3.5 w-3.5" />
            {generating ? 'Generando...' : `Generar ${pendingList.length} ${pendingList.length === 1 ? 'borrador' : 'borradores'}`}
          </button>
        </div>
      )}

      {/* Action bar */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p className="text-[13px] text-[#65766F]">
          Plantillas recurrentes para honorarios, mantenimientos o cuotas. Generan borradores listos para autorizar en lote.
        </p>
        {perms.canEmitDocuments && (
          <button
            type="button"
            onClick={openNew}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3.5 text-[13px] font-semibold text-[#0B5542] hover:bg-[#daf0e8]"
          >
            <Plus className="h-4 w-4" />
            Nuevo abono
          </button>
        )}
      </div>

      {/* Table */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[780px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="px-4 py-3">Abono / Cliente</th>
                <th className="px-3 py-3">Frecuencia</th>
                <th className="px-3 py-3">Próxima emisión</th>
                <th className="px-3 py-3">Estado</th>
                <th className="px-3 py-3 text-right">Importe est.</th>
                <th className="table-sticky-right bg-[#F9FAF8] px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 3 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={6} className="px-4 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : abonos.length === 0 ? (
                <tr>
                  <td colSpan={6}>
                    <EmptyState
                      icon={<CalendarClock className="h-6 w-6" />}
                      title="Sin abonos recurrentes todavía"
                      description="Creá un abono mensual o usá «Repetir cada mes» desde cualquier factura emitida."
                      action={
                        perms.canEmitDocuments ? (
                          <button
                            type="button"
                            onClick={openNew}
                            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white"
                          >
                            <Plus className="h-4 w-4" />
                            Crear primer abono
                          </button>
                        ) : undefined
                      }
                    />
                  </td>
                </tr>
              ) : (
                abonos.map((a) => (
                  <tr key={a.id} className={a.activo ? 'bg-white hover:bg-[#F9FAF8]' : 'bg-[#F9FAF8] opacity-65'}>
                    <td className="px-4 py-3.5">
                      <div className="text-[13.5px] font-semibold text-[#111A17]">{a.nombre}</div>
                      <div className="text-[12px] text-[#65766F]">
                        {a.clienteDenominacion} · {a.detalles.length} {a.detalles.length === 1 ? 'ítem' : 'ítems'}
                      </div>
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5 text-[13px] text-[#41514B]">
                      <div>{a.frecuencia === 'BIMESTRAL' ? 'Bimestral' : a.frecuencia === 'TRIMESTRAL' ? 'Trimestral' : 'Mensual'}</div>
                      <div className="text-[11.5px] text-[#65766F] tabular">Día {a.diaEmision}</div>
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5 text-[13px] text-[#41514B] tabular">
                      <div>{formatDateAR(a.proximaFecha)}</div>
                      {a.ultimoPeriodoGenerado && (
                        <div className="text-[11.5px] text-[#65766F]">Último: {a.ultimoPeriodoGenerado}</div>
                      )}
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5">
                      {!a.activo ? (
                        <span className="inline-flex items-center rounded-full border border-[#E2E6DF] bg-[#F5F6F3] px-2.5 py-0.5 text-[11.5px] font-medium text-[#65766F]">
                          Pausado
                        </span>
                      ) : a.pendientePeriodoActual ? (
                        <span className="inline-flex items-center rounded-full border border-[#FDE68A] bg-[#FFFBEB] px-2.5 py-0.5 text-[11.5px] font-semibold text-[#B45309]">
                          Pendiente este mes
                        </span>
                      ) : (
                        <span className="text-[12.5px] font-medium text-[#65766F]">Al día</span>
                      )}
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5 text-right text-[13.5px] font-semibold text-[#111A17] tabular">
                      {formatARS(a.importeEstimado, a.tipoMonedaSimbolo)}
                    </td>
                    <td className="table-sticky-right bg-inherit px-4 py-3.5 text-right">
                      {perms.canEmitDocuments && (
                        <div className="inline-flex items-center gap-1">
                          {a.pendientePeriodoActual && (
                            <button
                              type="button"
                              disabled={generating}
                              onClick={() => handleGenerate([a.id])}
                              className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 text-[12px] font-semibold text-[#0B5542] hover:bg-[#daf0e8]"
                            >
                              Generar
                            </button>
                          )}
                          <button
                            type="button"
                            aria-label={a.activo ? 'Pausar abono' : 'Reactivar abono'}
                            title={a.activo ? 'Pausar abono' : 'Reactivar abono'}
                            onClick={() => handleToggleActivo(a)}
                            className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                          >
                            {a.activo ? <Pause className="h-4 w-4" /> : <Play className="h-4 w-4 text-[#0F6B54]" />}
                          </button>
                          <button
                            type="button"
                            aria-label="Editar abono"
                            title="Editar abono"
                            onClick={() => openEdit(a)}
                            className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                          >
                            <Pencil className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label="Eliminar abono"
                            title="Eliminar abono"
                            onClick={() => setDeleteTarget(a)}
                            className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#FEF2F2] hover:text-[#B91C1C]"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      )}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Create / Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        dismissible={!saving}
        title={editingId ? 'Editar abono recurrente' : 'Nuevo abono recurrente'}
        size="lg"
        footer={
          <>
            <button
              type="button"
              disabled={saving}
              onClick={() => setModalOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B] disabled:opacity-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="abono-form"
              disabled={saving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
            >
              {saving ? 'Guardando...' : 'Guardar abono'}
            </button>
          </>
        }
      >
        <form id="abono-form" onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Nombre del abono *</label>
              <input
                type="text"
                required
                value={nombre}
                onChange={(e) => setNombre(e.target.value)}
                placeholder="Ej: Mantenimiento mensual servidor"
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Cliente *</label>
              <button
                type="button"
                onClick={() => setCliExplorerOpen(true)}
                className="flex h-[42px] w-full items-center justify-between rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3.5 text-left text-[13.5px] hover:border-[#C5CCC0] hover:bg-white"
              >
                <span className={cliente ? 'truncate font-medium text-[#111A17]' : 'text-[#65766F]'}>
                  {cliente ? `${cliente.denominacion} (${formatCuit(cliente.cuitCuil)})` : 'Elegir cliente...'}
                </span>
                <Search className="h-4 w-4 shrink-0 text-[#65766F]" />
              </button>
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Frecuencia</label>
              <Select
                value={frecuencia}
                onChange={(v) => setFrecuencia(v as FrecuenciaAbono)}
                options={FREQ_OPTIONS}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Día de emisión (1–28)</label>
              <input
                type="number"
                min="1"
                max="28"
                value={diaEmision}
                onChange={(e) => setDiaEmision(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Condición de venta</label>
              <Select
                value={condicionVenta}
                onChange={(v) => setCondicionVenta(v as CondicionVenta)}
                options={[
                  { value: 'CUENTA_CORRIENTE', label: 'Cuenta corriente' },
                  { value: 'CONTADO', label: 'Contado' },
                ]}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Condición IVA</label>
              <Select
                value={condicionIvaId}
                onChange={setCondicionIvaId}
                options={ivas.map((c) => ({ value: String(c.id), label: c.denominacion }))}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Punto de venta</label>
              <Select
                value={puntoVentaId}
                onChange={setPuntoVentaId}
                options={pdvs.map((p) => ({ value: String(p.id), label: `${formatPtoVta(p.numero)} · ${p.descripcion}` }))}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Lista de precios</label>
              <Select
                value={listaPrecioId}
                onChange={setListaPrecioId}
                options={listas.map((l) => ({ value: String(l.id), label: l.denominacion }))}
              />
            </div>
          </div>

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
              <p className="py-5 text-center text-[13px] text-[#65766F]">Sin ítems cargados todavía.</p>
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
                      value={l.cantidad}
                      onChange={(e) => {
                        const val = Number(e.target.value);
                        setLines((prev) =>
                          prev.map((x) => (x.key === l.key ? { ...x, cantidad: Number.isFinite(val) && val > 0 ? val : 0.01 } : x))
                        );
                      }}
                      className="h-8 w-20 rounded-md border border-[#E2E6DF] px-2 text-right tabular"
                    />
                    <span className="w-28 text-right font-semibold tabular">
                      {formatARS(l.cantidad * l.precioUnitario * (1 - (l.porcentajeBonificacion || 0) / 100))}
                    </span>
                    <button
                      type="button"
                      aria-label={`Quitar ${l.descripcion}`}
                      title="Quitar ítem"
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
              Estimado: {formatARS(modalTotal)}
            </div>
          </div>

          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Observaciones (opcional)</label>
            <textarea
              rows={2}
              value={observaciones}
              onChange={(e) => setObservaciones(e.target.value)}
              placeholder="Ej: Incluye soporte y mantenimiento mensual..."
              className="w-full rounded-lg border border-[#E2E6DF] p-2.5 text-[13px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
        </form>
      </Modal>

      <EntityExplorerModal<Cliente>
        open={cliExplorerOpen}
        onClose={() => setCliExplorerOpen(false)}
        title="Elegir cliente"
        searchPlaceholder="Razón social o CUIT..."
        fetchPage={fetchClients}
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
        title="Agregar artículo al abono"
        searchPlaceholder="Código o descripción..."
        fetchPage={fetchArticles}
        getRowKey={(a) => a.id}
        onSelect={(a) =>
          setLines((prev) => [
            ...prev,
            {
              key: `${a.id}-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
              articuloId: a.id,
              codigo: a.codigo,
              listaPrecioArticuloId: a.listaPrecioArticuloId,
              descripcion: a.denominacion,
              cantidad: 1,
              precioUnitario: Number(a.precioVenta),
              porcentajeBonificacion: 0,
              alicuotaIva: Number(a.alicuotaIva ?? 21),
            },
          ])
        }
        columns={[
          { key: 'cod', header: 'Código', render: (a) => <span className="mono-code text-[12px]">{a.codigo}</span> },
          { key: 'den', header: 'Descripción', render: (a) => <span className="font-medium">{a.denominacion}</span> },
          { key: 'p', header: 'Precio', align: 'right', render: (a) => <span className="font-semibold tabular">{formatARS(a.precioVenta)}</span> },
        ]}
      />

      <ConfirmModal
        open={deleteTarget !== null}
        onClose={() => setDeleteTarget(null)}
        onConfirm={async () => {
          if (!deleteTarget) return;
          setDeleting(true);
          try {
            await abonosApi.eliminar(deleteTarget.id);
            toast.success('Abono eliminado');
            setDeleteTarget(null);
            load();
          } catch (err) {
            toast.error('No se pudo eliminar', err instanceof Error ? err.message : undefined);
          } finally {
            setDeleting(false);
          }
        }}
        loading={deleting}
        tone="danger"
        title="Eliminar abono recurrente"
        confirmLabel="Eliminar"
        description={
          <>
            ¿Confirmás la baja de <strong>{deleteTarget?.nombre}</strong>? Los comprobantes ya generados se conservan.
          </>
        }
      />
    </div>
  );
}
