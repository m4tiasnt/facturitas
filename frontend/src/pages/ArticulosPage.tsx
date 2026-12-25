import React, { useCallback, useEffect, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { useSearchParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'motion/react';
import {
  AlertTriangle,
  ArrowUpDown,
  History,
  MoreHorizontal,
  Package,
  Pencil,
  Percent,
  Plus,
  RotateCcw,
  Search,
  Trash2,
  X,
} from 'lucide-react';
import { articulosApi, catalogosApi, stockApi } from '../api/client';
import type {
  ActualizacionMasivaPreciosResponse,
  ArticuloDetalle,
  ListaPrecio,
  Marca,
  MovimientoStock,
  Rubro,
  TipoArticulo,
} from '../types';
import { formatARS, formatDateTimeAR, formatNumber, pluralize } from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { ConfirmModal, Modal } from '../components/ui/Modal';
import { SlideOver } from '../components/ui/SlideOver';
import { EmptyState, Pagination } from '../components/ui/Pagination';
import { TipoMovimientoStockPill } from '../components/ui/StatusPill';

export function ArticulosPage() {
  const [searchParams] = useSearchParams();
  const { perms } = useAuth();
  const toast = useToast();

  const [search, setSearch] = useState('');
  const [debounced, setDebounced] = useState('');
  const [rubroId, setRubroId] = useState('');
  const [marcaId, setMarcaId] = useState('');
  const [soloStockBajo, setSoloStockBajo] = useState(searchParams.get('stockBajo') === '1');
  const [incluirInactivos, setIncluirInactivos] = useState(false);
  const [page, setPage] = useState(0);

  const [rows, setRows] = useState<ArticuloDetalle[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  const [rubros, setRubros] = useState<Rubro[]>([]);
  const [marcas, setMarcas] = useState<Marca[]>([]);
  const [listas, setListas] = useState<ListaPrecio[]>([]);

  // Row overflow action menu (portalized so it never clips at the bottom of the table)
  const [openMenu, setOpenMenu] = useState<{
    art: ArticuloDetalle;
    top: number;
    right: number;
    flipUp: boolean;
  } | null>(null);
  const menuPopoverRef = useRef<HTMLDivElement>(null);

  // Create/Edit Article Modal
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ArticuloDetalle | null>(null);
  const [codigo, setCodigo] = useState('');
  const [denominacion, setDenominacion] = useState('');
  const [formRubroId, setFormRubroId] = useState('');
  const [formMarcaId, setFormMarcaId] = useState('');
  const [tipo, setTipo] = useState<TipoArticulo>('PRODUCTO');
  const [controlaStock, setControlaStock] = useState(true);
  const [stockActual, setStockActual] = useState('0');
  const [stockMinimo, setStockMinimo] = useState('5');
  const [unidadMedida, setUnidadMedida] = useState('u.');
  const [costo, setCosto] = useState('0');
  const [alicuotaIva, setAlicuotaIva] = useState('21');
  const [preciosMap, setPreciosMap] = useState<Record<number, string>>({});
  const [saving, setSaving] = useState(false);

  // Stock Movement Modal
  const [stockModalArt, setStockModalArt] = useState<ArticuloDetalle | null>(null);
  const [movTipo, setMovTipo] = useState<'INGRESO' | 'EGRESO' | 'AJUSTE'>('INGRESO');
  const [movCantidad, setMovCantidad] = useState('');
  const [movMotivo, setMovMotivo] = useState('');
  const [movSaving, setMovSaving] = useState(false);

  // Stock History Drawer
  const [historyArt, setHistoryArt] = useState<ArticuloDetalle | null>(null);
  const [movimientos, setMovimientos] = useState<MovimientoStock[]>([]);
  const [loadingHistory, setLoadingHistory] = useState(false);

  // Bulk Price Update Modal
  const [bulkOpen, setBulkOpen] = useState(false);
  const [bulkListaId, setBulkListaId] = useState('');
  const [bulkRubroId, setBulkRubroId] = useState('');
  const [bulkMarcaId, setBulkMarcaId] = useState('');
  const [bulkPorcentaje, setBulkPorcentaje] = useState('10');
  const [bulkRedondeo, setBulkRedondeo] = useState('10');
  const [bulkPreview, setBulkPreview] = useState<ActualizacionMasivaPreciosResponse | null>(null);
  const [bulkBusy, setBulkBusy] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<ArticuloDetalle | null>(null);
  const [deleting, setDeleting] = useState(false);

  useEffect(() => {
    if (!openMenu) return;
    const onDown = (e: MouseEvent) => {
      if (menuPopoverRef.current && !menuPopoverRef.current.contains(e.target as Node)) {
        setOpenMenu(null);
      }
    };
    const onClose = () => setOpenMenu(null);
    document.addEventListener('mousedown', onDown);
    window.addEventListener('scroll', onClose, true);
    window.addEventListener('resize', onClose);
    return () => {
      document.removeEventListener('mousedown', onDown);
      window.removeEventListener('scroll', onClose, true);
      window.removeEventListener('resize', onClose);
    };
  }, [openMenu]);

  const toggleRowMenu = (art: ArticuloDetalle, btn: HTMLButtonElement) => {
    if (openMenu?.art.id === art.id) {
      setOpenMenu(null);
      return;
    }
    const rect = btn.getBoundingClientRect();
    const spaceBelow = window.innerHeight - rect.bottom;
    const flipUp = spaceBelow < 150 && rect.top > spaceBelow;
    setOpenMenu({
      art,
      top: flipUp ? rect.top - 6 : rect.bottom + 6,
      right: Math.max(12, window.innerWidth - rect.right),
      flipUp,
    });
  };

  useEffect(() => {
    Promise.all([catalogosApi.rubros(), catalogosApi.marcas(), catalogosApi.listasPrecio()])
      .then(([r, m, l]) => {
        setRubros(r);
        setMarcas(m);
        setListas(l);
        if (l[0]) setBulkListaId(String(l[0].id));
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    setSoloStockBajo(searchParams.get('stockBajo') === '1');
    setPage(0);
  }, [searchParams]);

  useEffect(() => {
    setBulkPreview(null);
  }, [bulkListaId, bulkRubroId, bulkMarcaId, bulkPorcentaje, bulkRedondeo]);

  useEffect(() => {
    const t = setTimeout(() => {
      setDebounced(search.trim());
      setPage(0);
    }, 220);
    return () => clearTimeout(t);
  }, [search]);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await articulosApi.listarGestion({
        busqueda: debounced || undefined,
        rubroId: rubroId ? Number(rubroId) : undefined,
        marcaId: marcaId ? Number(marcaId) : undefined,
        soloStockBajo,
        incluirInactivos,
        pagina: page,
        tamanio: 20,
      });
      setRows(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
    } catch (err) {
      toast.error('Error al cargar artículos', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [debounced, rubroId, marcaId, soloStockBajo, incluirInactivos, page, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const openNew = () => {
    setEditing(null);
    setCodigo('');
    setDenominacion('');
    setFormRubroId('');
    setFormMarcaId('');
    setTipo('PRODUCTO');
    setControlaStock(true);
    setStockActual('0');
    setStockMinimo('5');
    setUnidadMedida('u.');
    setCosto('0');
    setAlicuotaIva('21');
    const map: Record<number, string> = {};
    listas.forEach((l) => (map[l.id] = ''));
    setPreciosMap(map);
    setModalOpen(true);
  };

  const openEdit = (a: ArticuloDetalle) => {
    setOpenMenu(null);
    setEditing(a);
    setCodigo(a.codigo);
    setDenominacion(a.denominacion);
    setFormRubroId(a.rubroId ? String(a.rubroId) : '');
    setFormMarcaId(a.marcaId ? String(a.marcaId) : '');
    setTipo(a.tipo);
    setControlaStock(a.controlaStock);
    setStockActual(String(a.stockActual ?? 0));
    setStockMinimo(String(a.stockMinimo ?? 0));
    setUnidadMedida(a.unidadMedida || 'u.');
    setCosto(String(a.costo ?? 0));
    setAlicuotaIva(String(a.alicuotaIva ?? 21));
    const map: Record<number, string> = {};
    listas.forEach((l) => {
      const existing = a.precios.find((p) => p.listaPrecioId === l.id);
      map[l.id] = existing ? String(existing.precioVenta) : '';
    });
    setPreciosMap(map);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!codigo.trim() || !denominacion.trim()) {
      toast.warning('Completá código y descripción');
      return;
    }
    const precios = Object.entries(preciosMap)
      .filter(([, val]) => val.trim() !== '' && !Number.isNaN(Number(val)))
      .map(([lid, val]) => ({ listaPrecioId: Number(lid), precioVenta: Number(val) }));

    if (precios.length === 0) {
      toast.warning('Cargá al menos un precio de venta en una lista');
      return;
    }
    if (precios.some((p) => p.precioVenta < 0)) {
      toast.warning('Los precios de venta no pueden ser negativos');
      return;
    }

    setSaving(true);
    try {
      const payload = {
        codigo: codigo.trim(),
        denominacion: denominacion.trim(),
        rubroId: formRubroId ? Number(formRubroId) : null,
        marcaId: formMarcaId ? Number(formMarcaId) : null,
        tipo,
        controlaStock: tipo === 'SERVICIO' ? false : controlaStock,
        stockActual: editing ? undefined : Number(stockActual || 0),
        stockMinimo: Number(stockMinimo || 0),
        unidadMedida: unidadMedida.trim() || 'u.',
        costo: Number(costo || 0),
        alicuotaIva: Number(alicuotaIva || 21),
        precios,
      };
      if (editing) {
        await articulosApi.actualizar(editing.id, payload);
        toast.success('Artículo actualizado');
      } else {
        await articulosApi.crear(payload);
        toast.success('Artículo creado');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error('No se pudo guardar el artículo', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const handleStockMove = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!stockModalArt) return;
    const qty = Number(movCantidad);
    if (Number.isNaN(qty) || (movTipo !== 'AJUSTE' && qty <= 0) || (movTipo === 'AJUSTE' && qty < 0)) {
      toast.warning('Ingresá una cantidad válida');
      return;
    }
    setMovSaving(true);
    try {
      await stockApi.registrarMovimiento({
        articuloId: stockModalArt.id,
        tipo: movTipo,
        cantidad: qty,
        motivo: movMotivo.trim() || undefined,
      });
      toast.success('Movimiento de stock registrado');
      setStockModalArt(null);
      setMovCantidad('');
      setMovMotivo('');
      load();
    } catch (err) {
      toast.error('Error al registrar stock', err instanceof Error ? err.message : undefined);
    } finally {
      setMovSaving(false);
    }
  };

  const openHistory = async (art: ArticuloDetalle) => {
    setOpenMenu(null);
    setHistoryArt(art);
    setLoadingHistory(true);
    try {
      const res = await stockApi.listarMovimientos({ articuloId: art.id, pagina: 0, tamanio: 40 });
      setMovimientos(res.contenido);
    } catch {
      setMovimientos([]);
    } finally {
      setLoadingHistory(false);
    }
  };

  const runBulkPrice = async (aplicar: boolean) => {
    if (!bulkListaId || !bulkPorcentaje) {
      toast.warning('Elegí una lista de precios y un porcentaje');
      return;
    }
    setBulkBusy(true);
    try {
      const res = await catalogosApi.actualizacionMasivaPrecios({
        listaPrecioId: Number(bulkListaId),
        rubroId: bulkRubroId ? Number(bulkRubroId) : null,
        marcaId: bulkMarcaId ? Number(bulkMarcaId) : null,
        porcentaje: Number(bulkPorcentaje),
        redondeoMultiplo: Number(bulkRedondeo || 1),
        aplicar,
      });
      setBulkPreview(res);
      if (aplicar) {
        toast.success(
          `Precios actualizados en ${pluralize(res.cantidadArticulosAfectados, 'artículo', 'artículos')}`,
          `${res.listaPrecioDenominacion} (${res.porcentajeAplicado > 0 ? '+' : ''}${res.porcentajeAplicado}%)`
        );
        setBulkOpen(false);
        setBulkPreview(null);
        load();
      }
    } catch (err) {
      toast.error('Error en actualización masiva', err instanceof Error ? err.message : undefined);
    } finally {
      setBulkBusy(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await articulosApi.eliminar(deleteTarget.id);
      toast.success('Artículo dado de baja');
      setDeleteTarget(null);
      load();
    } catch (err) {
      toast.error('No se pudo dar de baja', err instanceof Error ? err.message : undefined);
    } finally {
      setDeleting(false);
    }
  };

  const colCount = perms.canViewCosts ? 6 : 5;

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
            Artículos y stock
          </h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Catálogo de productos y servicios, existencias y listas de precios.
          </p>
        </div>
        {(perms.canBulkUpdatePrices || perms.canManageCatalog) && (
          <div className="flex flex-wrap items-center gap-2.5">
            {perms.canBulkUpdatePrices && (
              <button
                type="button"
                onClick={() => {
                  setBulkPreview(null);
                  setBulkOpen(true);
                }}
                className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3.5 text-[13px] font-medium text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8]"
              >
                <Percent className="h-3.5 w-3.5 text-[#65766F]" />
                Ajustar precios en lote
              </button>
            )}
            {perms.canManageCatalog && (
              <button
                type="button"
                onClick={openNew}
                className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542]"
              >
                <Plus className="h-4 w-4" />
                Nuevo artículo
              </button>
            )}
          </div>
        )}
      </div>

      {/* Filters Row */}
      <div className="flex flex-wrap items-center gap-2.5">
        <div className="relative min-w-[240px] flex-1 sm:max-w-[320px]">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Código o descripción..."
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

        <div className="w-44">
          <Select
            size="sm"
            value={rubroId}
            onChange={(v) => {
              setRubroId(v);
              setPage(0);
            }}
            options={[
              { value: '', label: 'Todos los rubros' },
              ...rubros.map((r) => ({ value: String(r.id), label: r.denominacion })),
            ]}
          />
        </div>

        <div className="w-44">
          <Select
            size="sm"
            value={marcaId}
            onChange={(v) => {
              setMarcaId(v);
              setPage(0);
            }}
            options={[
              { value: '', label: 'Todas las marcas' },
              ...marcas.map((m) => ({ value: String(m.id), label: m.denominacion })),
            ]}
          />
        </div>

        <button
          type="button"
          onClick={() => {
            setSoloStockBajo((v) => !v);
            setPage(0);
          }}
          className={`inline-flex h-9 items-center gap-1.5 rounded-lg border px-3 text-[12.5px] font-medium transition ${
            soloStockBajo
              ? 'border-[#FECACA] bg-[#FEF2F2] text-[#B91C1C]'
              : 'border-[#E2E6DF] bg-white text-[#41514B] hover:border-[#C5CCC0]'
          }`}
        >
          <AlertTriangle className="h-3.5 w-3.5" />
          Solo stock bajo
        </button>

        {perms.canManageCatalog && (
          <label className="ml-auto inline-flex cursor-pointer items-center gap-2 text-[12.5px] text-[#41514B]">
            <input
              type="checkbox"
              checked={incluirInactivos}
              onChange={(e) => {
                setIncluirInactivos(e.target.checked);
                setPage(0);
              }}
              className="h-4 w-4 rounded accent-[#0F6B54]"
            />
            Dados de baja
          </label>
        )}
      </div>

      {/* Calmer Table — minimal visual noise, color reserved for low stock */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[780px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="px-4 py-3">Artículo</th>
                <th className="px-3 py-3">Categoría</th>
                <th className="px-3 py-3 text-right">Stock</th>
                {perms.canViewCosts && <th className="px-3 py-3 text-right">Costo</th>}
                <th className="px-3 py-3 text-right">Precio venta</th>
                <th className="table-sticky-right bg-[#F9FAF8] px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 6 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={colCount} className="px-4 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={colCount}>
                    <EmptyState
                      icon={<Package className="h-6 w-6" />}
                      title="No encontramos artículos"
                      description={
                        perms.canManageCatalog
                          ? 'Ajustá los filtros o creá un nuevo artículo para empezar.'
                          : 'No hay artículos que coincidan con los filtros seleccionados.'
                      }
                    />
                  </td>
                </tr>
              ) : (
                rows.map((a) => {
                  const mainPrice = a.precios[0]?.precioVenta ?? 0;
                  const costoVal = a.costo ?? 0;
                  const marginPct =
                    costoVal > 0 && mainPrice > 0 ? ((mainPrice - costoVal) / costoVal) * 100 : null;
                  return (
                    <tr
                      key={a.id}
                      className={a.activo ? 'bg-white hover:bg-[#F9FAF8]' : 'bg-[#F9FAF8]/60 opacity-65'}
                    >
                      <td className="px-4 py-3.5">
                        <div className="flex items-center gap-2">
                          <span className="text-[13.5px] font-semibold text-[#111A17]">{a.denominacion}</span>
                          {!a.activo && (
                            <span className="rounded-full border border-[#FECACA] bg-[#FEF2F2] px-2 py-0.5 text-[10.5px] font-semibold text-[#B91C1C]">
                              Inactivo
                            </span>
                          )}
                        </div>
                        <div className="mt-0.5 flex items-center gap-2 text-[11.5px] text-[#65766F]">
                          <span className="mono-code">{a.codigo}</span>
                          <span>·</span>
                          <span>{a.tipo === 'SERVICIO' ? 'Servicio' : 'Producto'}</span>
                        </div>
                      </td>
                      <td className="px-3 py-3.5 text-[13px] text-[#41514B]">
                        <div>{a.rubroDenominacion ?? '—'}</div>
                        {a.marcaDenominacion && (
                          <div className="text-[11.5px] text-[#65766F]">{a.marcaDenominacion}</div>
                        )}
                      </td>
                      <td className="whitespace-nowrap px-3 py-3.5 text-right">
                        {a.tipo === 'SERVICIO' || !a.controlaStock ? (
                          <span className="text-[12px] text-[#65766F]">—</span>
                        ) : a.stockBajo ? (
                          <div className="inline-flex flex-col items-end">
                            <span className="inline-flex items-center gap-1 rounded-full border border-[#FECACA] bg-[#FEF2F2] px-2 py-0.5 text-[12px] font-semibold text-[#B91C1C] tabular">
                              {formatNumber(a.stockActual)} {a.unidadMedida}
                            </span>
                            <span className="mt-0.5 text-[11px] text-[#65766F] tabular">
                              Mín. {formatNumber(a.stockMinimo)}
                            </span>
                          </div>
                        ) : (
                          <span className="text-[13px] font-medium text-[#111A17] tabular">
                            {formatNumber(a.stockActual)} {a.unidadMedida}
                          </span>
                        )}
                      </td>
                      {perms.canViewCosts && (
                        <td className="whitespace-nowrap px-3 py-3.5 text-right tabular">
                          <div className="text-[13px] text-[#65766F]">
                            {costoVal > 0 ? formatARS(costoVal) : '—'}
                          </div>
                          {marginPct !== null && (
                            <div className="text-[11px] text-[#65766F]">
                              {marginPct >= 0 ? '+' : ''}
                              {marginPct.toFixed(0)}%
                            </div>
                          )}
                        </td>
                      )}
                      <td className="whitespace-nowrap px-3 py-3.5 text-right tabular">
                        <div className="text-[13.5px] font-semibold text-[#111A17]">
                          {formatARS(mainPrice)}
                        </div>
                        {a.precios.length > 1 && (
                          <div className="text-[11px] text-[#65766F]">
                            +{pluralize(a.precios.length - 1, 'lista', 'listas')}
                          </div>
                        )}
                      </td>
                      <td className="table-sticky-right bg-inherit px-4 py-3.5 text-right">
                        <div className="relative inline-flex items-center gap-1">
                          {a.activo && perms.canManageStock && a.tipo === 'PRODUCTO' && a.controlaStock && (
                            <button
                              type="button"
                              onClick={() => {
                                setStockModalArt(a);
                                setMovTipo('INGRESO');
                                setMovCantidad('');
                                setMovMotivo('');
                              }}
                              className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-[12px] font-medium text-[#41514B] transition hover:border-[#B5DFD2] hover:bg-[#EBF7F3] hover:text-[#0B5542]"
                            >
                              <ArrowUpDown className="h-3.5 w-3.5" />
                              Stock
                            </button>
                          )}

                          {a.activo ? (
                            (perms.canManageCatalog || (a.tipo === 'PRODUCTO' && a.controlaStock)) && (
                              <button
                                type="button"
                                aria-label="Más acciones"
                                onClick={(e) => toggleRowMenu(a, e.currentTarget)}
                                className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F0F2EE] hover:text-[#111A17]"
                              >
                                <MoreHorizontal className="h-4 w-4" />
                              </button>
                            )
                          ) : (
                            perms.canManageCatalog && (
                              <button
                                type="button"
                                onClick={() =>
                                  articulosApi
                                    .restaurar(a.id)
                                    .then(() => {
                                      toast.success('Artículo restaurado');
                                      load();
                                    })
                                    .catch((err) =>
                                      toast.error(
                                        'No se pudo restaurar',
                                        err instanceof Error ? err.message : undefined
                                      )
                                    )
                                }
                                className="inline-flex items-center gap-1 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-semibold text-[#0B5542]"
                              >
                                <RotateCcw className="h-3.5 w-3.5" />
                                Restaurar
                              </button>
                            )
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

      {/* Portalized Row Overflow Action Menu (auto-flips on bottom rows) */}
      {createPortal(
        <AnimatePresence>
          {openMenu && (
            <motion.div
              ref={menuPopoverRef}
              initial={{ opacity: 0, y: openMenu.flipUp ? 4 : -4, scale: 0.97 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: openMenu.flipUp ? 4 : -4, scale: 0.97 }}
              transition={{ duration: 0.12 }}
              style={{
                position: 'fixed',
                right: openMenu.right,
                ...(openMenu.flipUp
                  ? { bottom: window.innerHeight - openMenu.top }
                  : { top: openMenu.top }),
              }}
              className="z-[90] w-48 overflow-hidden rounded-xl border border-[#E2E6DF] bg-white p-1 text-left shadow-xl shadow-black/12"
            >
              {openMenu.art.tipo === 'PRODUCTO' && openMenu.art.controlaStock && (
                <button
                  type="button"
                  onClick={() => openHistory(openMenu.art)}
                  className="flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-[12.5px] text-[#111A17] hover:bg-[#F5F6F3]"
                >
                  <History className="h-3.5 w-3.5 text-[#65766F]" />
                  Historial de stock
                </button>
              )}
              {perms.canManageCatalog && (
                <>
                  <button
                    type="button"
                    onClick={() => openEdit(openMenu.art)}
                    className="flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-[12.5px] text-[#111A17] hover:bg-[#F5F6F3]"
                  >
                    <Pencil className="h-3.5 w-3.5 text-[#65766F]" />
                    Editar artículo
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      const target = openMenu.art;
                      setOpenMenu(null);
                      setDeleteTarget(target);
                    }}
                    className="flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-[12.5px] text-[#B91C1C] hover:bg-[#FEF2F2]"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                    Dar de baja
                  </button>
                </>
              )}
            </motion.div>
          )}
        </AnimatePresence>,
        document.body
      )}

      {/* Create / Edit Article Modal */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? 'Editar artículo' : 'Nuevo artículo'}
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
              form="articulo-form"
              disabled={saving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
            >
              {saving ? 'Guardando...' : 'Guardar artículo'}
            </button>
          </>
        }
      >
        <form id="articulo-form" onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Código / SKU *</label>
              <input
                type="text"
                required
                value={codigo}
                onChange={(e) => setCodigo(e.target.value)}
                placeholder="ART-001"
                className="mono-code h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Descripción *</label>
              <input
                type="text"
                required
                value={denominacion}
                onChange={(e) => setDenominacion(e.target.value)}
                placeholder="Ej: Resma A4 75g Autor x 500 hojas"
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Tipo</label>
              <Select
                value={tipo}
                onChange={(v) => {
                  const t = v as TipoArticulo;
                  setTipo(t);
                  if (t === 'SERVICIO') setControlaStock(false);
                }}
                options={[
                  { value: 'PRODUCTO', label: 'Producto físico' },
                  { value: 'SERVICIO', label: 'Servicio' },
                ]}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Rubro</label>
              <Select
                value={formRubroId}
                onChange={setFormRubroId}
                options={[
                  { value: '', label: 'Sin rubro' },
                  ...rubros.map((r) => ({ value: String(r.id), label: r.denominacion })),
                ]}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Marca</label>
              <Select
                value={formMarcaId}
                onChange={setFormMarcaId}
                options={[
                  { value: '', label: 'Sin marca' },
                  ...marcas.map((m) => ({ value: String(m.id), label: m.denominacion })),
                ]}
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3.5 sm:grid-cols-4">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Costo ($)</label>
              <input
                type="number"
                step="0.01"
                min="0"
                value={costo}
                onChange={(e) => setCosto(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3 text-right text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">IVA (%)</label>
              <Select
                value={alicuotaIva}
                onChange={setAlicuotaIva}
                options={[
                  { value: '21', label: '21%' },
                  { value: '10.5', label: '10,5%' },
                  { value: '27', label: '27%' },
                  { value: '0', label: '0% (exento)' },
                ]}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Unidad</label>
              <input
                type="text"
                value={unidadMedida}
                onChange={(e) => setUnidadMedida(e.target.value)}
                placeholder="u., kg, hs..."
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div className="flex items-end pb-2">
              <label className="inline-flex cursor-pointer items-center gap-2 text-[13px] font-medium text-[#111A17]">
                <input
                  type="checkbox"
                  disabled={tipo === 'SERVICIO'}
                  checked={controlaStock}
                  onChange={(e) => setControlaStock(e.target.checked)}
                  className="h-4 w-4 rounded accent-[#0F6B54]"
                />
                Controlar stock
              </label>
            </div>
          </div>

          {tipo === 'PRODUCTO' && controlaStock && (
            <div className="grid grid-cols-2 gap-3.5 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3.5">
              {!editing && (
                <div>
                  <label className="mb-1 block text-[12px] font-semibold text-[#41514B]">Stock inicial</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={stockActual}
                    onChange={(e) => setStockActual(e.target.value)}
                    className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-right text-[13px] tabular"
                  />
                </div>
              )}
              <div>
                <label className="mb-1 block text-[12px] font-semibold text-[#41514B]">
                  Stock mínimo (alerta)
                </label>
                <input
                  type="number"
                  step="0.01"
                  min="0"
                  value={stockMinimo}
                  onChange={(e) => setStockMinimo(e.target.value)}
                  className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-right text-[13px] tabular"
                />
              </div>
            </div>
          )}

          <div className="border-t border-[#E2E6DF] pt-4">
            <div className="mb-2.5 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
              Precios por lista *
            </div>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
              {listas.map((l) => (
                <div
                  key={l.id}
                  className="flex items-center justify-between gap-3 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] px-3.5 py-2.5"
                >
                  <span className="truncate text-[13px] font-medium text-[#111A17]">{l.denominacion}</span>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    placeholder="0,00"
                    value={preciosMap[l.id] ?? ''}
                    onChange={(e) => setPreciosMap((prev) => ({ ...prev, [l.id]: e.target.value }))}
                    className="h-9 w-32 rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-right text-[13.5px] font-semibold tabular focus:border-[#0F6B54] focus:outline-none"
                  />
                </div>
              ))}
            </div>
          </div>
        </form>
      </Modal>

      {/* Stock Movement Modal */}
      <Modal
        open={stockModalArt !== null}
        onClose={() => !movSaving && setStockModalArt(null)}
        title="Registrar movimiento de stock"
        subtitle={
          stockModalArt
            ? `${stockModalArt.codigo} · ${stockModalArt.denominacion} (Actual: ${formatNumber(stockModalArt.stockActual)} ${stockModalArt.unidadMedida})`
            : undefined
        }
        size="sm"
        footer={
          <>
            <button
              type="button"
              onClick={() => setStockModalArt(null)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="stock-move-form"
              disabled={movSaving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
            >
              {movSaving ? 'Aplicando...' : 'Registrar'}
            </button>
          </>
        }
      >
        <form id="stock-move-form" onSubmit={handleStockMove} className="space-y-4">
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Tipo de movimiento</label>
            <Select
              value={movTipo}
              onChange={(v) => setMovTipo(v as 'INGRESO' | 'EGRESO' | 'AJUSTE')}
              options={[
                { value: 'INGRESO', label: 'Ingreso (suma al stock)' },
                { value: 'EGRESO', label: 'Egreso (resta del stock)' },
                { value: 'AJUSTE', label: 'Ajuste de inventario (fija stock exacto)' },
              ]}
            />
          </div>
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
              {movTipo === 'AJUSTE' ? 'Nuevo stock total' : 'Cantidad'}
            </label>
            <input
              type="number"
              step="0.01"
              min={movTipo === 'AJUSTE' ? '0' : '0.01'}
              required
              value={movCantidad}
              onChange={(e) => setMovCantidad(e.target.value)}
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-right text-[14px] font-semibold tabular focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Motivo (opcional)</label>
            <input
              type="text"
              value={movMotivo}
              onChange={(e) => setMovMotivo(e.target.value)}
              placeholder="Ej: Compra a proveedor, conteo físico..."
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
        </form>
      </Modal>

      {/* Stock History Drawer */}
      <SlideOver
        open={historyArt !== null}
        onClose={() => setHistoryArt(null)}
        title="Historial de stock"
        subtitle={
          historyArt
            ? `${historyArt.codigo} · ${historyArt.denominacion} · Actual: ${formatNumber(historyArt.stockActual)} ${historyArt.unidadMedida}`
            : undefined
        }
      >
        {loadingHistory ? (
          <div className="space-y-3">
            {[0, 1, 2, 3].map((i) => (
              <div key={i} className="h-14 animate-pulse rounded-xl bg-[#F0F2EE]" />
            ))}
          </div>
        ) : movimientos.length === 0 ? (
          <EmptyState
            icon={<History className="h-6 w-6" />}
            title="Sin movimientos aún"
            description="Los ingresos, ajustes y ventas autorizadas de este artículo aparecerán aquí."
          />
        ) : (
          <div className="divide-y divide-[#E2E6DF]/70">
            {movimientos.map((m) => (
              <div key={m.id} className="flex items-start justify-between gap-3 py-3 text-[13px]">
                <div>
                  <div className="flex items-center gap-2">
                    <TipoMovimientoStockPill tipo={m.tipo} />
                    <span className="text-[11.5px] text-[#65766F] tabular">{formatDateTimeAR(m.fecha)}</span>
                  </div>
                  {m.motivo && <div className="mt-1 text-[#111A17]">{m.motivo}</div>}
                  {m.facturaNumero && (
                    <div className="mt-0.5 text-[11.5px] font-medium text-[#0F6B54] tabular">
                      Comprobante {m.facturaNumero}
                    </div>
                  )}
                </div>
                <div className="text-right tabular">
                  <div className="font-semibold text-[#111A17]">
                    {formatNumber(m.stockAnterior)} → {formatNumber(m.stockPosterior)} {m.unidadMedida}
                  </div>
                  <div className="text-[11.5px] text-[#65766F]">Cant: {formatNumber(m.cantidad)}</div>
                </div>
              </div>
            ))}
          </div>
        )}
      </SlideOver>

      {/* Bulk Price Update Modal */}
      <Modal
        open={bulkOpen}
        onClose={() => !bulkBusy && setBulkOpen(false)}
        title="Ajuste masivo de precios"
        subtitle="Ajustá porcentualmente una lista de precios con vista previa antes de aplicar."
        size="lg"
        footer={
          <>
            <button
              type="button"
              onClick={() => setBulkOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cerrar
            </button>
            <button
              type="button"
              disabled={bulkBusy}
              onClick={() => runBulkPrice(false)}
              className="h-9 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-4 text-[13px] font-semibold text-[#0B5542] hover:bg-[#daf0e8]"
            >
              {bulkBusy ? 'Calculando...' : 'Previsualizar cambios'}
            </button>
            {bulkPreview && bulkPreview.cantidadArticulosAfectados > 0 && (
              <button
                type="button"
                disabled={bulkBusy}
                onClick={() => runBulkPrice(true)}
                className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
              >
                Aplicar a {pluralize(bulkPreview.cantidadArticulosAfectados, 'artículo', 'artículos')}
              </button>
            )}
          </>
        }
      >
        <div className="space-y-4">
          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Lista de precios *</label>
              <Select
                value={bulkListaId}
                onChange={setBulkListaId}
                options={listas.map((l) => ({ value: String(l.id), label: l.denominacion }))}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Porcentaje (%)</label>
              <input
                type="number"
                step="0.5"
                value={bulkPorcentaje}
                onChange={(e) => setBulkPorcentaje(e.target.value)}
                placeholder="Ej: 15 o -5"
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-right text-[14px] font-semibold tabular focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Redondear a</label>
              <Select
                value={bulkRedondeo}
                onChange={setBulkRedondeo}
                options={[
                  { value: '1', label: 'Sin redondeo ($1)' },
                  { value: '10', label: 'Múltiplo de $10' },
                  { value: '50', label: 'Múltiplo de $50' },
                  { value: '100', label: 'Múltiplo de $100' },
                  { value: '500', label: 'Múltiplo de $500' },
                ]}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Filtrar por rubro</label>
              <Select
                value={bulkRubroId}
                onChange={setBulkRubroId}
                options={[
                  { value: '', label: 'Todos los rubros' },
                  ...rubros.map((r) => ({ value: String(r.id), label: r.denominacion })),
                ]}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Filtrar por marca</label>
              <Select
                value={bulkMarcaId}
                onChange={setBulkMarcaId}
                options={[
                  { value: '', label: 'Todas las marcas' },
                  ...marcas.map((m) => ({ value: String(m.id), label: m.denominacion })),
                ]}
              />
            </div>
          </div>

          {bulkPreview && (
            <div className="overflow-hidden rounded-xl border border-[#E2E6DF]">
              <div className="border-b border-[#E2E6DF] bg-[#EBF7F3] px-4 py-2.5 text-[12.5px] font-semibold text-[#0B5542]">
                Vista previa: {pluralize(bulkPreview.cantidadArticulosAfectados, 'artículo afectado', 'artículos afectados')} en{' '}
                {bulkPreview.listaPrecioDenominacion}
              </div>
              <div className="max-h-60 overflow-y-auto">
                <table className="w-full border-collapse text-left text-[12.5px]">
                  <thead>
                    <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] uppercase text-[#65766F]">
                      <th className="px-3.5 py-2">Artículo</th>
                      <th className="px-3 py-2 text-right">Anterior</th>
                      <th className="px-3 py-2 text-right">Nuevo</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#E2E6DF]/70">
                    {bulkPreview.items.slice(0, 50).map((it) => (
                      <tr key={it.listaPrecioArticuloId}>
                        <td className="px-3.5 py-2">
                          <span className="mono-code mr-2 text-[11px] text-[#65766F]">{it.codigo}</span>
                          <span className="font-medium text-[#111A17]">{it.denominacion}</span>
                        </td>
                        <td className="px-3 py-2 text-right text-[#65766F] tabular">
                          {formatARS(it.precioAnterior)}
                        </td>
                        <td className="px-3 py-2 text-right font-semibold text-[#0F6B54] tabular">
                          {formatARS(it.precioNuevo)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {bulkPreview.items.length > 50 && (
                <div className="border-t border-[#E2E6DF] bg-[#F9FAF8] px-4 py-2 text-[11.5px] text-[#65766F] tabular">
                  Mostrando los primeros 50 de {bulkPreview.items.length} artículos afectados.
                </div>
              )}
            </div>
          )}
        </div>
      </Modal>

      <ConfirmModal
        open={deleteTarget !== null}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        loading={deleting}
        tone="danger"
        title="Dar de baja artículo"
        confirmLabel="Dar de baja"
        description={
          <>
            ¿Confirmás la baja de <strong>{deleteTarget?.denominacion}</strong>? Podés restaurarlo más adelante.
          </>
        }
      />
    </motion.div>
  );
}
