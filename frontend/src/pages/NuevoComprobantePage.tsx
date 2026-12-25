import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { AnimatePresence, motion } from 'motion/react';
import {
  AlertTriangle,
  ArrowLeft,
  Calendar,
  History,
  Lock,
  Package,
  RefreshCw,
  Save,
  Search,
  Send,
  Trash2,
  UserCheck,
  X,
} from 'lucide-react';
import {
  articulosApi,
  catalogosApi,
  clientesApi,
  facturasApi,
  fetchClientsExplorerPage,
  puntosVentaApi,
} from '../api/client';
import type {
  ArticuloPrecio,
  Cliente,
  ConceptoFactura,
  CondicionIva,
  CondicionVenta,
  ListaPrecio,
  PuntoVenta,
  Rubro,
  TipoArticulo,
  TipoMoneda,
} from '../types';
import {
  formatARS,
  formatCuit,
  formatNumber,
  formatPtoVta,
  pluralize,
  resolverTipoComprobanteFactura,
  tipoComprobanteLabel,
  toIsoDate,
  validateCuitCuil,
} from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { useUnsavedChanges } from '../context/UnsavedChangesContext';
import { Select } from '../components/ui/Select';
import { CuitValidationHint } from '../components/ui/CuitValidationHint';
import { EntityExplorerModal } from '../components/ui/EntityExplorerModal';
import { ConfirmModal } from '../components/ui/Modal';
import { FiscalStamp } from '../components/ui/StatusPill';

interface LineItem {
  key: string;
  articuloId: number;
  codigo: string;
  listaPrecioArticuloId: number;
  descripcion: string;
  cantidad: number;
  precioUnitario: number;
  porcentajeBonificacion: number;
  alicuotaIva: number;
  tipo: TipoArticulo;
  controlaStock: boolean;
  stockActual: number;
  unidadMedida: string;
}

interface LocalDraftSnapshot {
  savedAt: number;
  consumidorFinal: boolean;
  cliente: Cliente | null;
  condicionIvaId: string;
  puntoVentaId: string;
  listaPrecioId: string;
  tipoMonedaId?: string;
  condicionVenta: CondicionVenta;
  forceServiceDates: boolean;
  fechaServicioDesde: string;
  fechaServicioHasta: string;
  fechaVencimientoPago: string;
  observaciones: string;
  items: LineItem[];
}

function formatRelativeDraftAge(savedAt: number): string {
  const diffMin = Math.max(0, Math.round((Date.now() - savedAt) / 60000));
  if (diffMin < 1) return 'hace instantes';
  if (diffMin === 1) return 'hace 1 min';
  if (diffMin < 60) return `hace ${diffMin} min`;
  const diffHs = Math.round(diffMin / 60);
  if (diffHs === 1) return 'hace 1 hora';
  if (diffHs < 24) return `hace ${diffHs} hs`;
  return `hace ${Math.round(diffHs / 24)} días`;
}

const IVA_RATE_OPTIONS = [
  { value: '21', label: '21%' },
  { value: '10.5', label: '10,5%' },
  { value: '27', label: '27%' },
  { value: '0', label: '0%' },
];

export function NuevoComprobantePage() {
  const { id } = useParams<{ id: string }>();
  const editId = id ? Number(id) : null;
  const navigate = useNavigate();
  const { user, perms, configEmisor } = useAuth();
  const toast = useToast();
  const { setUnsaved } = useUnsavedChanges();

  // Reference catalogs
  const [puntosVenta, setPuntosVenta] = useState<PuntoVenta[]>([]);
  const [condicionesIva, setCondicionesIva] = useState<CondicionIva[]>([]);
  const [listasPrecio, setListasPrecio] = useState<ListaPrecio[]>([]);
  const [monedas, setMonedas] = useState<TipoMoneda[]>([]);
  const [rubros, setRubros] = useState<Rubro[]>([]);
  const [loadingInit, setLoadingInit] = useState(true);

  // Receptor state (explicit Consumidor Final mode -> clienteId: null)
  const [consumidorFinal, setConsumidorFinal] = useState(false);
  const [cliente, setCliente] = useState<Cliente | null>(null);
  const [clienteSearch, setClienteSearch] = useState('');
  const [clienteResults, setClienteResults] = useState<Cliente[]>([]);
  const [clienteDropdownOpen, setClienteDropdownOpen] = useState(false);
  const clienteBoxRef = useRef<HTMLDivElement>(null);

  const [condicionIvaId, setCondicionIvaId] = useState('');
  const [ivaOverrideOpen, setIvaOverrideOpen] = useState(false);

  const [puntoVentaId, setPuntoVentaId] = useState('');
  const [listaPrecioId, setListaPrecioId] = useState('');
  const [tipoMonedaId, setTipoMonedaId] = useState('');
  const [condicionVenta, setCondicionVenta] = useState<CondicionVenta>('CONTADO');

  // Service dates (auto-derived from items, or toggled manually via quiet link)
  const [forceServiceDates, setForceServiceDates] = useState(false);
  const [fechaServicioDesde, setFechaServicioDesde] = useState(() => toIsoDate(new Date()));
  const [fechaServicioHasta, setFechaServicioHasta] = useState(() => toIsoDate(new Date()));
  const [fechaVencimientoPago, setFechaVencimientoPago] = useState(() => toIsoDate(new Date()));
  const [observaciones, setObservaciones] = useState('');

  // Line items
  const [items, setItems] = useState<LineItem[]>([]);
  const [dirty, setDirty] = useState(false);

  // Price list change reprice prompt
  const [pendingRepriceListId, setPendingRepriceListId] = useState<string | null>(null);
  const [repricing, setRepricing] = useState(false);

  // Quick-add article autocomplete
  const [artQuery, setArtQuery] = useState('');
  const [artSuggestions, setArtSuggestions] = useState<ArticuloPrecio[]>([]);
  const [artDropOpen, setArtDropOpen] = useState(false);
  const [artHighlight, setArtHighlight] = useState(0);
  const artBoxRef = useRef<HTMLDivElement>(null);

  // Explorer Modals + extra filters
  const [clienteExplorerOpen, setClienteExplorerOpen] = useState(false);
  const [articuloExplorerOpen, setArticuloExplorerOpen] = useState(false);
  const [artExplorerRubro, setArtExplorerRubro] = useState('');
  const [artExplorerSoloStock, setArtExplorerSoloStock] = useState(false);
  const [artExplorerRefresh, setArtExplorerRefresh] = useState(0);

  // Inline quick-create states inside Explorer modals
  const [qcDenom, setQcDenom] = useState('');
  const [qcCuit, setQcCuit] = useState('');
  const [qcIvaId, setQcIvaId] = useState('');
  const [qcSaving, setQcSaving] = useState(false);

  const [qaCodigo, setQaCodigo] = useState('');
  const [qaDenom, setQaDenom] = useState('');
  const [qaTipo, setQaTipo] = useState<TipoArticulo>('PRODUCTO');
  const [qaPrecio, setQaPrecio] = useState('');
  const [qaSaving, setQaSaving] = useState(false);

  // Submission & Guards
  const [saving, setSaving] = useState(false);
  const [arcaConfirmOpen, setArcaConfirmOpen] = useState(false);
  const [leaveConfirmOpen, setLeaveConfirmOpen] = useState(false);
  const [recoverableDraft, setRecoverableDraft] = useState<LocalDraftSnapshot | null>(null);

  const localDraftKey = !editId && user?.id ? `facturitas_draft_nuevo_${user.id}` : null;

  const consumidorFinalIva = useMemo(
    () =>
      condicionesIva.find(
        (c) => c.codigoAfip === 5 || c.denominacion.toLowerCase().includes('consumidor final')
      ) ?? null,
    [condicionesIva]
  );

  // Load catalogs & existing invoice if editing
  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const [pdvs, ivas, listas, mons, rubs] = await Promise.all([
          puntosVentaApi.listar(false),
          catalogosApi.condicionesIva(),
          catalogosApi.listasPrecio(),
          catalogosApi.tiposMoneda(),
          catalogosApi.rubros().catch(() => []),
        ]);
        if (!active) return;
        setPuntosVenta(pdvs);
        setCondicionesIva(ivas);
        setListasPrecio(listas);
        setMonedas(mons);
        setRubros(rubs);

        const defaultPdv =
          user?.puntoVentaDefaultId ?? configEmisor?.puntoVentaDefaultId ?? pdvs[0]?.id ?? null;
        const defaultLista =
          user?.listaPrecioDefaultId ?? configEmisor?.listaPrecioDefaultId ?? listas[0]?.id ?? null;
        const defaultMoneda = mons.find((m) => m.codigoAfip === 1)?.id ?? mons[0]?.id ?? null;

        if (defaultPdv) setPuntoVentaId(String(defaultPdv));
        if (defaultLista) setListaPrecioId(String(defaultLista));
        if (defaultMoneda) setTipoMonedaId(String(defaultMoneda));

        if (editId) {
          const fac = await facturasApi.obtener(editId);
          if (!active) return;
          if (fac.estado !== 'BORRADOR' && fac.estado !== 'RECHAZADA') {
            toast.warning(
              'Este comprobante no se puede editar',
              'Solo los borradores o rechazados admiten modificaciones.'
            );
            navigate(`/comprobantes?ver=${fac.id}`, { replace: true });
            return;
          }
          if (fac.clienteId === null) {
            setConsumidorFinal(true);
            setCliente(null);
            setClienteSearch('');
          } else {
            setConsumidorFinal(false);
            setCliente({
              id: fac.clienteId,
              denominacion: fac.clienteDenominacion,
              cuitCuil: fac.clienteCuitCuil ?? '',
              condicionIvaId: fac.condicionIvaId,
              condicionIvaDenominacion: fac.condicionIva,
              listaPrecioDefaultId: null,
              listaPrecioDefaultDenominacion: null,
            });
            setClienteSearch(fac.clienteDenominacion);
          }
          setCondicionIvaId(String(fac.condicionIvaId));
          setPuntoVentaId(String(fac.puntoVentaId));
          setTipoMonedaId(String(fac.tipoMonedaId));
          setCondicionVenta(fac.condicionVenta);
          if (fac.concepto === 'SERVICIOS' || fac.concepto === 'PRODUCTOS_Y_SERVICIOS') {
            setForceServiceDates(true);
          }
          if (fac.fechaServicioDesde) setFechaServicioDesde(fac.fechaServicioDesde);
          if (fac.fechaServicioHasta) setFechaServicioHasta(fac.fechaServicioHasta);
          if (fac.fechaVencimientoPago) setFechaVencimientoPago(fac.fechaVencimientoPago);
          setObservaciones(fac.observaciones ?? '');
          setItems(
            fac.detalles.map((d, idx) => ({
              key: `${d.id}-${idx}`,
              articuloId: d.articuloId,
              codigo: d.codigoArticulo,
              listaPrecioArticuloId: d.listaPrecioArticuloId,
              descripcion: d.descripcion,
              cantidad: d.cantidad,
              precioUnitario: Number(d.precioUnitario),
              porcentajeBonificacion: d.porcentajeBonificacion,
              alicuotaIva: Number(d.alicuotaIva ?? 21),
              tipo: d.articuloTipo ?? (d.controlaStock ? 'PRODUCTO' : 'SERVICIO'),
              controlaStock: d.controlaStock,
              stockActual: Number(d.stockActual ?? 0),
              unidadMedida: d.unidadMedida || 'u.',
            }))
          );
        }
      } catch (err) {
        toast.error('Error al inicializar el formulario', err instanceof Error ? err.message : undefined);
      } finally {
        if (active) setLoadingInit(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [editId, user, configEmisor, toast, navigate]);

  useEffect(() => {
    setUnsaved(dirty, editId ? `Borrador #${editId}` : 'Nuevo comprobante');
    return () => setUnsaved(false);
  }, [dirty, editId, setUnsaved]);

  // Check for recoverable local draft on mount (new invoice only)
  useEffect(() => {
    if (loadingInit || !localDraftKey) return;
    try {
      const raw = localStorage.getItem(localDraftKey);
      if (!raw) return;
      const parsed = JSON.parse(raw) as LocalDraftSnapshot;
      const maxAgeMs = 7 * 24 * 60 * 60 * 1000;
      const hasContent =
        parsed.consumidorFinal ||
        Boolean(parsed.cliente) ||
        (parsed.items && parsed.items.length > 0) ||
        Boolean(parsed.observaciones?.trim());
      if (hasContent && Date.now() - parsed.savedAt < maxAgeMs) {
        setRecoverableDraft(parsed);
      } else {
        localStorage.removeItem(localDraftKey);
      }
    } catch {
      // ignore corrupted storage
    }
  }, [loadingInit, localDraftKey]);

  // Persist local draft quietly on changes (never touches DB)
  useEffect(() => {
    if (!localDraftKey || loadingInit || !dirty) return;
    const hasContent =
      consumidorFinal || Boolean(cliente) || items.length > 0 || Boolean(observaciones.trim());
    if (!hasContent) {
      try {
        localStorage.removeItem(localDraftKey);
      } catch {
        // ignore
      }
      return;
    }
    const timer = setTimeout(() => {
      try {
        const snapshot: LocalDraftSnapshot = {
          savedAt: Date.now(),
          consumidorFinal,
          cliente,
          condicionIvaId,
          puntoVentaId,
          listaPrecioId,
          tipoMonedaId,
          condicionVenta,
          forceServiceDates,
          fechaServicioDesde,
          fechaServicioHasta,
          fechaVencimientoPago,
          observaciones,
          items,
        };
        localStorage.setItem(localDraftKey, JSON.stringify(snapshot));
      } catch {
        // ignore storage quota errors
      }
    }, 350);
    return () => clearTimeout(timer);
  }, [
    localDraftKey,
    loadingInit,
    dirty,
    consumidorFinal,
    cliente,
    condicionIvaId,
    puntoVentaId,
    listaPrecioId,
    tipoMonedaId,
    condicionVenta,
    forceServiceDates,
    fechaServicioDesde,
    fechaServicioHasta,
    fechaVencimientoPago,
    observaciones,
    items,
  ]);

  const restoreLocalDraft = () => {
    if (!recoverableDraft) return;
    setConsumidorFinal(recoverableDraft.consumidorFinal);
    setCliente(recoverableDraft.cliente);
    setClienteSearch(recoverableDraft.cliente?.denominacion ?? '');
    setCondicionIvaId(recoverableDraft.condicionIvaId);
    if (recoverableDraft.puntoVentaId) setPuntoVentaId(recoverableDraft.puntoVentaId);
    if (recoverableDraft.listaPrecioId) setListaPrecioId(recoverableDraft.listaPrecioId);
    if (recoverableDraft.tipoMonedaId) setTipoMonedaId(recoverableDraft.tipoMonedaId);
    setCondicionVenta(recoverableDraft.condicionVenta);
    setForceServiceDates(recoverableDraft.forceServiceDates);
    setFechaServicioDesde(recoverableDraft.fechaServicioDesde);
    setFechaServicioHasta(recoverableDraft.fechaServicioHasta);
    setFechaVencimientoPago(recoverableDraft.fechaVencimientoPago);
    setObservaciones(recoverableDraft.observaciones);
    setItems(recoverableDraft.items);
    setRecoverableDraft(null);
    setDirty(true);
    toast.info('Borrador recuperado');
  };

  const discardLocalDraft = () => {
    if (localDraftKey) {
      try {
        localStorage.removeItem(localDraftKey);
      } catch {
        // ignore
      }
    }
    setRecoverableDraft(null);
  };

  useEffect(() => {
    if (!dirty) return;
    const handler = (e: BeforeUnloadEvent) => {
      e.preventDefault();
      e.returnValue = '';
    };
    window.addEventListener('beforeunload', handler);
    return () => window.removeEventListener('beforeunload', handler);
  }, [dirty]);

  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      if (clienteBoxRef.current && !clienteBoxRef.current.contains(e.target as Node)) {
        setClienteDropdownOpen(false);
      }
      if (artBoxRef.current && !artBoxRef.current.contains(e.target as Node)) {
        setArtDropOpen(false);
      }
    };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, []);

  // Client async combobox search
  useEffect(() => {
    if (!clienteDropdownOpen || consumidorFinal) return;
    const q = clienteSearch.trim();
    if (cliente && q === cliente.denominacion) return;
    const timer = setTimeout(() => {
      const isDigits = /^\d+$/.test(q.replace(/-/g, ''));
      clientesApi
        .buscar({
          cuit: isDigits ? q : '',
          razonSocial: isDigits ? '' : q,
          page: 0,
          size: 5,
        })
        .then((res) => setClienteResults(res.contenido))
        .catch(() => setClienteResults([]));
    }, 180);
    return () => clearTimeout(timer);
  }, [clienteSearch, clienteDropdownOpen, cliente, consumidorFinal]);

  // Article quick-add autocomplete
  useEffect(() => {
    const q = artQuery.trim();
    if (!listaPrecioId || q.length < 2) {
      setArtSuggestions([]);
      setArtDropOpen(false);
      return;
    }
    const timer = setTimeout(() => {
      articulosApi
        .buscar({
          listaPrecioId: Number(listaPrecioId),
          termino: q,
          page: 0,
          size: 6,
        })
        .then((res) => {
          setArtSuggestions(res.contenido);
          setArtHighlight(0);
          setArtDropOpen(true);
        })
        .catch(() => setArtSuggestions([]));
    }, 180);
    return () => clearTimeout(timer);
  }, [artQuery, listaPrecioId]);

  const activateConsumidorFinal = () => {
    setConsumidorFinal(true);
    setCliente(null);
    setClienteSearch('');
    setClienteDropdownOpen(false);
    setIvaOverrideOpen(false);
    setDirty(true);
    if (consumidorFinalIva) {
      setCondicionIvaId(String(consumidorFinalIva.id));
    }
  };

  const clearConsumidorFinal = () => {
    setConsumidorFinal(false);
    setCondicionIvaId('');
    setIvaOverrideOpen(false);
    setDirty(true);
  };

  const selectCliente = (c: Cliente) => {
    setConsumidorFinal(false);
    setCliente(c);
    setClienteSearch(c.denominacion);
    setClienteDropdownOpen(false);
    setIvaOverrideOpen(false);
    setDirty(true);
    if (c.condicionIvaId) {
      setCondicionIvaId(String(c.condicionIvaId));
    } else {
      setIvaOverrideOpen(true);
    }
    if (c.listaPrecioDefaultId && String(c.listaPrecioDefaultId) !== listaPrecioId) {
      if (items.length === 0) {
        setListaPrecioId(String(c.listaPrecioDefaultId));
      } else {
        setListaPrecioId(String(c.listaPrecioDefaultId));
        setPendingRepriceListId(String(c.listaPrecioDefaultId));
      }
    }
  };

  const handleListaChange = (newId: string) => {
    setListaPrecioId(newId);
    setDirty(true);
    if (items.length > 0) {
      setPendingRepriceListId(newId);
    }
  };

  const applyRepriceItems = async () => {
    if (!pendingRepriceListId) return;
    const targetList = Number(pendingRepriceListId);
    setRepricing(true);
    try {
      let skipped = 0;
      const updated = await Promise.all(
        items.map(async (item) => {
          const listas = await articulosApi.listasPrecio(item.articuloId);
          const match = listas.find((l) => l.listaPrecioId === targetList);
          if (!match) {
            skipped += 1;
            return item;
          }
          return {
            ...item,
            listaPrecioArticuloId: match.id,
            precioUnitario: Number(match.precioVenta),
          };
        })
      );
      setItems(updated);
      if (skipped === 0) {
        toast.success('Precios actualizados según la nueva lista');
      } else if (skipped < items.length) {
        toast.warning(
          'Precios actualizados parcialmente',
          `${pluralize(skipped, 'artículo no tiene', 'artículos no tienen')} precio en la lista elegida y conservó su precio anterior.`
        );
      } else {
        toast.warning('Ningún artículo tiene precio en la lista elegida');
      }
    } catch {
      toast.error('No pudimos consultar los precios de la lista elegida');
    } finally {
      setRepricing(false);
      setPendingRepriceListId(null);
    }
  };

  const addArticle = (art: ArticuloPrecio) => {
    setDirty(true);
    setItems((prev) => {
      const existingIdx = prev.findIndex(
        (i) => i.articuloId === art.id && i.listaPrecioArticuloId === art.listaPrecioArticuloId
      );
      if (existingIdx >= 0) {
        const next = [...prev];
        next[existingIdx] = { ...next[existingIdx], cantidad: next[existingIdx].cantidad + 1 };
        return next;
      }
      return [
        ...prev,
        {
          key: `${art.id}-${Date.now()}-${Math.random()}`,
          articuloId: art.id,
          codigo: art.codigo,
          listaPrecioArticuloId: art.listaPrecioArticuloId,
          descripcion: art.denominacion,
          cantidad: 1,
          precioUnitario: Number(art.precioVenta),
          porcentajeBonificacion: 0,
          alicuotaIva: Number(art.alicuotaIva ?? 21),
          tipo: art.tipo ?? 'PRODUCTO',
          controlaStock: Boolean(art.controlaStock),
          stockActual: Number(art.stockActual ?? 0),
          unidadMedida: art.unidadMedida || 'u.',
        },
      ];
    });
    setArtQuery('');
    setArtSuggestions([]);
    setArtDropOpen(false);
  };

  const updateLine = (key: string, patch: Partial<LineItem>) => {
    setDirty(true);
    setItems((prev) => prev.map((it) => (it.key === key ? { ...it, ...patch } : it)));
  };

  const removeLine = (key: string) => {
    setDirty(true);
    setItems((prev) => prev.filter((it) => it.key !== key));
  };

  // Concepto automatically derived from items + optional manual toggle
  const derivedConcepto: ConceptoFactura = useMemo(() => {
    const hasProd = items.some((i) => i.tipo === 'PRODUCTO');
    const hasServ = items.some((i) => i.tipo === 'SERVICIO');
    if (hasProd && hasServ) return 'PRODUCTOS_Y_SERVICIOS';
    if (hasServ) return 'SERVICIOS';
    if (forceServiceDates) return hasProd ? 'PRODUCTOS_Y_SERVICIOS' : 'SERVICIOS';
    return 'PRODUCTOS';
  }, [items, forceServiceDates]);

  const showServiceDates =
    derivedConcepto === 'SERVICIOS' || derivedConcepto === 'PRODUCTOS_Y_SERVICIOS';

  // Resolved Fiscal Letter (FC A / FC B / FC C)
  const selectedIvaObj = useMemo(
    () => condicionesIva.find((c) => String(c.id) === condicionIvaId) ?? null,
    [condicionesIva, condicionIvaId]
  );

  const tipoComprobante = useMemo(
    () => resolverTipoComprobanteFactura(configEmisor?.condicionIva, selectedIvaObj?.codigoAfip),
    [configEmisor?.condicionIva, selectedIvaObj?.codigoAfip]
  );

  const discriminaIva = tipoComprobante === 'FACTURA_A';

  // Totals
  const totals = useMemo(() => {
    let brutoSinDto = 0;
    let descuento = 0;
    let neto = 0;
    let iva = 0;
    let total = 0;
    items.forEach((it) => {
      const sinDto = it.cantidad * it.precioUnitario;
      const dto = sinDto * ((it.porcentajeBonificacion || 0) / 100);
      const base = sinDto - dto;
      brutoSinDto += sinDto;
      descuento += dto;
      if (discriminaIva) {
        const itemIva = base * ((it.alicuotaIva || 0) / 100);
        neto += base;
        iva += itemIva;
        total += base + itemIva;
      } else {
        neto += base;
        total += base;
      }
    });
    return { brutoSinDto, descuento, neto, iva, total };
  }, [items, discriminaIva]);

  const activeMoneda = useMemo(
    () => monedas.find((m) => String(m.id) === tipoMonedaId),
    [monedas, tipoMonedaId]
  );

  const validateBeforeSave = (): boolean => {
    if (!consumidorFinal && !cliente) {
      toast.warning('Elegí un cliente o seleccioná Consumidor Final');
      return false;
    }
    if (!condicionIvaId) {
      toast.warning('Indicá la condición frente al IVA del receptor');
      return false;
    }
    if (!puntoVentaId) {
      toast.warning('Seleccioná un punto de venta');
      return false;
    }
    if (items.length === 0) {
      toast.warning('Agregá al menos un artículo o servicio al comprobante');
      return false;
    }
    if (items.some((i) => !i.cantidad || i.cantidad <= 0)) {
      toast.warning('Todas las líneas deben tener una cantidad mayor a cero');
      return false;
    }
    return true;
  };

  const buildPayload = () => ({
    clienteId: consumidorFinal ? null : cliente!.id,
    condicionIvaId: Number(condicionIvaId),
    puntoVentaId: Number(puntoVentaId),
    tipoMonedaId: Number(tipoMonedaId),
    tipoComprobante,
    concepto: derivedConcepto,
    fechaServicioDesde: showServiceDates ? fechaServicioDesde : null,
    fechaServicioHasta: showServiceDates ? fechaServicioHasta : null,
    fechaVencimientoPago: showServiceDates ? fechaVencimientoPago : null,
    condicionVenta,
    observaciones: observaciones.trim() || null,
    detalles: items.map((i) => ({
      articuloId: i.articuloId,
      listaPrecioArticuloId: i.listaPrecioArticuloId,
      descripcion: i.descripcion.trim(),
      cantidad: i.cantidad,
      porcentajeBonificacion: i.porcentajeBonificacion || 0,
      alicuotaIva: discriminaIva ? i.alicuotaIva : 0,
    })),
  });

  const handleSave = async (authorizeAfter: boolean) => {
    if (!validateBeforeSave()) return;
    setSaving(true);
    try {
      const saved = editId
        ? await facturasApi.actualizar(editId, buildPayload())
        : await facturasApi.crear(buildPayload());

      setDirty(false);
      if (localDraftKey) {
        try {
          localStorage.removeItem(localDraftKey);
        } catch {
          // ignore
        }
      }

      if (!authorizeAfter) {
        toast.success(
          editId ? 'Borrador actualizado' : 'Borrador guardado',
          `${saved.tipoComprobanteCodigoCorto} ${saved.numeroComprobante || `#${saved.id}`}`
        );
        navigate(`/comprobantes?ver=${saved.id}`);
        return;
      }

      try {
        const arcaRes = await facturasApi.informarArca(saved.id);
        if (arcaRes.estado === 'AUTORIZADA') {
          toast.success(
            '¡Comprobante autorizado por ARCA!',
            arcaRes.cae ? `CAE ${arcaRes.cae}` : undefined
          );
        } else {
          toast.error(
            'Guardado, pero rechazado por ARCA',
            arcaRes.motivoRechazo || arcaRes.mensaje
          );
        }
      } catch (arcaErr) {
        toast.warning(
          'El borrador se guardó, pero falló la comunicación con ARCA',
          arcaErr instanceof Error ? arcaErr.message : 'Podés reintentar desde Comprobantes.'
        );
      }
      navigate(`/comprobantes?ver=${saved.id}`);
    } catch (err) {
      toast.error('No se pudo guardar el comprobante', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
      setArcaConfirmOpen(false);
    }
  };

  const fetchArticlesExplorer = useCallback(
    async ({ query, page, size }: { query: string; page: number; size: number }) => {
      if (!listaPrecioId) return { items: [], totalPages: 0, totalElements: 0 };
      const hasClientFilters = Boolean(artExplorerRubro || artExplorerSoloStock);
      const res = await articulosApi.buscar({
        listaPrecioId: Number(listaPrecioId),
        termino: query,
        page: hasClientFilters ? 0 : page,
        size: hasClientFilters ? 200 : size,
      });
      if (!hasClientFilters) {
        return {
          items: res.contenido,
          totalPages: res.totalPaginas,
          totalElements: res.totalElementos,
        };
      }
      let list = res.contenido;
      if (artExplorerSoloStock) {
        list = list.filter((a) => a.tipo === 'SERVICIO' || !a.controlaStock || a.stockActual > 0);
      }
      if (artExplorerRubro) {
        const gestion = await articulosApi
          .listarGestion({ busqueda: query, rubroId: Number(artExplorerRubro), pagina: 0, tamanio: 200 })
          .catch(() => null);
        if (gestion) {
          const ids = new Set(gestion.contenido.map((g) => g.id));
          list = list.filter((a) => ids.has(a.id));
        }
      }
      const start = page * size;
      return {
        items: list.slice(start, start + size),
        totalPages: Math.max(1, Math.ceil(list.length / size)),
        totalElements: list.length,
      };
    },
    [listaPrecioId, artExplorerRubro, artExplorerSoloStock]
  );

  const resetQuickCreateClient = () => {
    setQcDenom('');
    setQcCuit('');
    setQcIvaId('');
  };

  const resetQuickCreateArticle = () => {
    setQaCodigo('');
    setQaDenom('');
    setQaTipo('PRODUCTO');
    setQaPrecio('');
  };

  if (loadingInit) {
    return (
      <div className="space-y-4">
        <div className="h-10 w-64 animate-pulse rounded-lg bg-[#E7EBE4]" />
        <div className="h-96 animate-pulse rounded-2xl border border-[#E2E6DF] bg-white" />
      </div>
    );
  }

  const receptorDisplayName = consumidorFinal ? 'Consumidor Final' : cliente?.denominacion;
  const ivaLocked = (consumidorFinal || Boolean(cliente && condicionIvaId)) && !ivaOverrideOpen;

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5 pb-12"
    >
      {/* Clean Header — No crowded pills next to h1 */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => (dirty ? setLeaveConfirmOpen(true) : navigate('/comprobantes'))}
            className="flex h-9 w-9 items-center justify-center rounded-lg border border-[#E2E6DF] bg-white text-[#41514B] transition hover:bg-[#F9FAF8]"
            aria-label="Volver a comprobantes"
          >
            <ArrowLeft className="h-4 w-4" />
          </button>
          <div>
            <h1 className="text-[22px] font-semibold tracking-[-0.02em] text-[#111A17]">
              {editId ? `Editar borrador #${editId}` : 'Nuevo comprobante'}
            </h1>
            <p className="mt-0.5 text-[13px] text-[#65766F]">
              {tipoComprobanteLabel(tipoComprobante)} · {activeMoneda?.denominacion ?? 'Peso argentino'} ({activeMoneda?.simbolo ?? '$'})
              {discriminaIva ? ' · Discrimina IVA' : ''}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            disabled={saving}
            onClick={() => handleSave(false)}
            className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#E2E6DF] bg-white px-4 text-[13px] font-semibold text-[#111A17] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8] disabled:opacity-50"
          >
            <Save className="h-4 w-4 text-[#65766F]" />
            Guardar borrador
          </button>
          <button
            type="button"
            disabled={saving}
            onClick={() => validateBeforeSave() && setArcaConfirmOpen(true)}
            className="inline-flex h-10 items-center gap-1.5 rounded-xl bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542] active:scale-[0.99] disabled:opacity-50"
          >
            <Send className="h-4 w-4" />
            Emitir en ARCA
          </button>
        </div>
      </div>

      {/* Recoverable Local Draft Banner */}
      <AnimatePresence>
        {recoverableDraft && !dirty && (
          <motion.div
            initial={{ opacity: 0, y: -6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -6 }}
            transition={{ duration: 0.18 }}
            className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#B5DFD2] bg-[#EBF7F3] px-4 py-3 text-[13px] text-[#0B5542]"
          >
            <div className="flex items-center gap-2.5">
              <History className="h-4 w-4 shrink-0 text-[#0F6B54]" />
              <span>
                Tenés un comprobante sin terminar ({formatRelativeDraftAge(recoverableDraft.savedAt)}
                {recoverableDraft.items.length > 0
                  ? ` · ${recoverableDraft.items.length} ${recoverableDraft.items.length === 1 ? 'ítem' : 'ítems'}`
                  : ''}
                {recoverableDraft.cliente
                  ? ` · ${recoverableDraft.cliente.denominacion}`
                  : recoverableDraft.consumidorFinal
                    ? ' · Consumidor Final'
                    : ''}
                ).
              </span>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={discardLocalDraft}
                className="h-8 rounded-lg px-3 text-[12.5px] font-medium text-[#41514B] hover:bg-white/60"
              >
                Descartar
              </button>
              <button
                type="button"
                onClick={restoreLocalDraft}
                className="h-8 rounded-lg bg-[#0F6B54] px-3.5 text-[12.5px] font-semibold text-white hover:bg-[#0B5542]"
              >
                Recuperar
              </button>
            </div>
          </motion.div>
        )}
      </AnimatePresence>

      {/* Main Unboxed Document Surface */}
      <div className="rounded-2xl border border-[#E2E6DF] bg-white">
        {/* Subtle document top strip */}
        <div className="flex items-center justify-between rounded-t-2xl border-b border-[#E2E6DF] bg-[#F9FAF8]/70 px-6 py-2.5">
          <div className="flex items-center gap-2.5">
            <FiscalStamp key={tipoComprobante} tipo={tipoComprobante} animate />
            <span className="text-[12.5px] font-medium text-[#41514B]">
              {tipoComprobanteLabel(tipoComprobante)}
            </span>
          </div>
          <button
            type="button"
            onClick={() => setForceServiceDates((v) => !v)}
            className={`inline-flex items-center gap-1.5 rounded-md px-2 py-1 text-[12px] font-medium transition ${
              showServiceDates
                ? 'bg-[#EBF7F3] text-[#0B5542]'
                : 'text-[#65766F] hover:bg-[#EDF0EA] hover:text-[#111A17]'
            }`}
          >
            <Calendar className="h-3.5 w-3.5" />
            {showServiceDates ? 'Fechas de servicio activas' : 'Incluir fechas de servicio'}
          </button>
        </div>

        {/* Section 1: Receptor & Parameters */}
        <div className="border-b border-[#E2E6DF] p-6">
          <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
            {/* Cliente + Explorar + Consumidor Final toggle */}
            <div ref={clienteBoxRef} className="relative lg:col-span-8">
              <label htmlFor="cliente-input" className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Cliente <span className="text-[#B91C1C]">*</span>
              </label>

              {consumidorFinal ? (
                <div className="flex h-[42px] items-center justify-between rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3.5 text-[13.5px]">
                  <div className="flex items-center gap-2">
                    <UserCheck className="h-4 w-4 text-[#0F6B54]" />
                    <span className="font-semibold text-[#0B5542]">Consumidor Final</span>
                    <span className="text-[12px] text-[#41514B]">· Sin identificar</span>
                  </div>
                  <button
                    type="button"
                    onClick={clearConsumidorFinal}
                    className="inline-flex items-center gap-1 rounded-md px-2 py-1 text-[12px] font-medium text-[#41514B] hover:bg-white/70 hover:text-[#111A17]"
                  >
                    <X className="h-3.5 w-3.5" />
                    Cambiar
                  </button>
                </div>
              ) : (
                <div className="flex flex-wrap items-center gap-2 sm:flex-nowrap">
                  <div className="relative min-w-[190px] flex-1">
                    <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
                    <input
                      id="cliente-input"
                      type="text"
                      value={clienteSearch}
                      onFocus={() => setClienteDropdownOpen(true)}
                      onChange={(e) => {
                        setClienteSearch(e.target.value);
                        if (cliente && e.target.value !== cliente.denominacion) {
                          setCliente(null);
                          setIvaOverrideOpen(false);
                        }
                        setClienteDropdownOpen(true);
                      }}
                      placeholder="Razón social o CUIT..."
                      className="h-[42px] w-full rounded-lg border border-[#E2E6DF] bg-white pl-9 pr-3 text-[13.5px] text-[#111A17] placeholder:text-[#65766F] transition focus:border-[#0F6B54] focus:outline-none focus:ring-2 focus:ring-[#0F6B54]/15"
                    />
                  </div>
                  <button
                    type="button"
                    onClick={() => setClienteExplorerOpen(true)}
                    className="inline-flex h-[42px] shrink-0 items-center rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3.5 text-[13px] font-medium text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-white hover:text-[#111A17]"
                  >
                    Explorar
                  </button>
                  <button
                    type="button"
                    onClick={activateConsumidorFinal}
                    className="inline-flex h-[42px] shrink-0 items-center gap-1.5 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3 text-[12.5px] font-semibold text-[#0B5542] transition hover:bg-[#daf0e8]"
                  >
                    <UserCheck className="h-3.5 w-3.5" />
                    <span className="hidden sm:inline">Consumidor Final</span>
                    <span className="sm:hidden">C. Final</span>
                  </button>
                </div>
              )}

              {cliente && !consumidorFinal && (
                <div className="mt-1.5 flex flex-wrap items-center gap-2 text-[12px] text-[#65766F] tabular">
                  <span className="font-medium text-[#0F6B54]">CUIT {formatCuit(cliente.cuitCuil)}</span>
                  {cliente.listaPrecioDefaultDenominacion && (
                    <span>· Lista habitual: {cliente.listaPrecioDefaultDenominacion}</span>
                  )}
                </div>
              )}

              <AnimatePresence>
                {clienteDropdownOpen && !consumidorFinal && (
                  <motion.div
                    initial={{ opacity: 0, y: -4 }}
                    animate={{ opacity: 1, y: 0 }}
                    exit={{ opacity: 0, y: -4 }}
                    transition={{ duration: 0.14 }}
                    className="absolute left-0 right-0 z-40 mt-1.5 overflow-hidden rounded-xl border border-[#E2E6DF] bg-white p-1.5 shadow-xl shadow-black/10"
                  >
                    {/* Pinned Consumidor Final option */}
                    <button
                      type="button"
                      onClick={activateConsumidorFinal}
                      className="flex w-full items-center justify-between gap-2 rounded-lg px-3 py-2 text-left transition hover:bg-[#EBF7F3]"
                    >
                      <div className="flex items-center gap-2">
                        <UserCheck className="h-4 w-4 text-[#0F6B54]" />
                        <div>
                          <div className="text-[13px] font-semibold text-[#0B5542]">Consumidor Final</div>
                          <div className="text-[11.5px] text-[#65766F]">Venta rápida sin cliente registrado</div>
                        </div>
                      </div>
                    </button>
                    {clienteResults.length > 0 && <div className="my-1 border-t border-[#E2E6DF]" />}
                    {clienteResults.map((c) => (
                      <button
                        key={c.id}
                        type="button"
                        onClick={() => selectCliente(c)}
                        className="flex w-full items-center justify-between gap-2 rounded-lg px-3 py-2 text-left transition hover:bg-[#F5F6F3]"
                      >
                        <div className="min-w-0">
                          <div className="truncate text-[13px] font-semibold text-[#111A17]">
                            {c.denominacion}
                          </div>
                          <div className="text-[11.5px] text-[#65766F] tabular">
                            {formatCuit(c.cuitCuil)}
                            {c.condicionIvaDenominacion ? ` · ${c.condicionIvaDenominacion}` : ''}
                          </div>
                        </div>
                      </button>
                    ))}
                  </motion.div>
                )}
              </AnimatePresence>
            </div>

            {/* Condición frente al IVA — Auto-filled & locked by default with 1-click override */}
            <div className="lg:col-span-4">
              <div className="mb-1.5 flex items-center justify-between">
                <label htmlFor="cond-iva-select" className="text-[12.5px] font-semibold text-[#111A17]">
                  Condición frente al IVA <span className="text-[#B91C1C]">*</span>
                </label>
                {ivaLocked && !consumidorFinal && (
                  <button
                    type="button"
                    onClick={() => setIvaOverrideOpen(true)}
                    className="text-[12px] font-medium text-[#0F6B54] hover:underline"
                  >
                    Cambiar
                  </button>
                )}
              </div>

              {ivaLocked ? (
                <div className="flex h-[42px] items-center justify-between rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3.5 text-[13.5px] text-[#41514B]">
                  <span className="truncate font-medium text-[#111A17]">
                    {selectedIvaObj?.denominacion ?? 'Consumidor Final'}
                  </span>
                  <Lock className="h-3.5 w-3.5 shrink-0 text-[#93ABA2]" />
                </div>
              ) : (
                <Select
                  id="cond-iva-select"
                  value={condicionIvaId}
                  onChange={(v) => {
                    setCondicionIvaId(v);
                    setDirty(true);
                  }}
                  placeholder="Seleccionar condición..."
                  options={condicionesIva.map((c) => ({
                    value: String(c.id),
                    label: c.denominacion,
                  }))}
                />
              )}
            </div>
          </div>

          {/* Section 2: Clean 3-column commercial parameters (Concepto hidden — auto-derived) */}
          <div className="mt-5 grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Punto de venta
              </label>
              <Select
                value={puntoVentaId}
                onChange={(v) => {
                  setPuntoVentaId(v);
                  setDirty(true);
                }}
                options={puntosVenta.map((p) => ({
                  value: String(p.id),
                  label: `${formatPtoVta(p.numero)} · ${p.descripcion}`,
                }))}
              />
            </div>

            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Condición de venta
              </label>
              <Select
                value={condicionVenta}
                onChange={(v) => {
                  setCondicionVenta(v as CondicionVenta);
                  setDirty(true);
                }}
                options={[
                  { value: 'CONTADO', label: 'Contado', sublabel: 'Se marca cobrada al autorizar' },
                  { value: 'CUENTA_CORRIENTE', label: 'Cuenta corriente', sublabel: 'Queda pendiente de cobro' },
                ]}
              />
            </div>

            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Lista de precios
              </label>
              <Select
                value={listaPrecioId}
                onChange={handleListaChange}
                options={listasPrecio.map((l) => ({
                  value: String(l.id),
                  label: l.denominacion,
                }))}
              />
            </div>
          </div>

          {/* Inline Reprice Prompt */}
          <AnimatePresence>
            {pendingRepriceListId && (
              <motion.div
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: 'auto' }}
                exit={{ opacity: 0, height: 0 }}
                className="mt-4 overflow-hidden"
              >
                <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#B5DFD2] bg-[#EBF7F3] px-4 py-3 text-[13px] text-[#0B5542]">
                  <span>
                    Cambiaste la lista de precios. ¿Querés actualizar los precios de{' '}
                    <strong>{items.length === 1 ? 'el artículo cargado' : `los ${items.length} artículos ya cargados`}</strong>?
                  </span>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setPendingRepriceListId(null)}
                      className="h-8 rounded-lg px-3 text-[12.5px] font-medium text-[#41514B] hover:bg-white/60"
                    >
                      Mantener actuales
                    </button>
                    <button
                      type="button"
                      disabled={repricing}
                      onClick={applyRepriceItems}
                      className="inline-flex h-8 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3 text-[12.5px] font-semibold text-white hover:bg-[#0B5542]"
                    >
                      <RefreshCw className={`h-3.5 w-3.5 ${repricing ? 'animate-spin' : ''}`} />
                      Actualizar precios
                    </button>
                  </div>
                </div>
              </motion.div>
            )}
          </AnimatePresence>

          {/* Service Dates (Revealed smoothly ONLY when services are present or toggled) */}
          <AnimatePresence>
            {showServiceDates && (
              <motion.div
                initial={{ opacity: 0, height: 0 }}
                animate={{ opacity: 1, height: 'auto' }}
                exit={{ opacity: 0, height: 0 }}
                transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
                className="overflow-hidden"
              >
                <div className="mt-4 grid grid-cols-1 gap-4 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-4 sm:grid-cols-3">
                  <div>
                    <label className="mb-1 block text-[12px] font-semibold text-[#41514B]">
                      Servicio desde
                    </label>
                    <input
                      type="date"
                      value={fechaServicioDesde}
                      onChange={(e) => {
                        setFechaServicioDesde(e.target.value);
                        setDirty(true);
                      }}
                      className="h-10 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-[12px] font-semibold text-[#41514B]">
                      Servicio hasta
                    </label>
                    <input
                      type="date"
                      value={fechaServicioHasta}
                      onChange={(e) => {
                        setFechaServicioHasta(e.target.value);
                        setDirty(true);
                      }}
                      className="h-10 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                    />
                  </div>
                  <div>
                    <label className="mb-1 block text-[12px] font-semibold text-[#41514B]">
                      Vencimiento de pago
                    </label>
                    <input
                      type="date"
                      value={fechaVencimientoPago}
                      onChange={(e) => {
                        setFechaVencimientoPago(e.target.value);
                        setDirty(true);
                      }}
                      className="h-10 w-full rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                    />
                  </div>
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </div>

        {/* Section 3: Line Items Table */}
        <div className="p-6">
          <div className="overflow-x-auto">
            <table className="w-full min-w-[740px] border-collapse text-left">
              <thead>
                <tr className="border-b border-[#E2E6DF] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                  <th className="pb-2.5 pr-4">Artículo / Descripción</th>
                  <th className="w-24 px-2.5 pb-2.5 text-right">Cantidad</th>
                  <th className="w-36 px-4 pb-2.5 text-right">Precio unit.</th>
                  <th className="w-28 px-2.5 pb-2.5 text-right">Bonif. %</th>
                  {discriminaIva && <th className="w-28 px-2.5 pb-2.5">IVA</th>}
                  <th className="w-36 pl-4 pr-3 pb-2.5 text-right">Subtotal</th>
                  <th className="w-10 pb-2.5" />
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E2E6DF]/70">
                {items.length === 0 ? (
                  <tr>
                    <td
                      colSpan={discriminaIva ? 7 : 6}
                      className="py-10 text-center text-[13.5px] text-[#65766F]"
                    >
                      Agregá artículos o servicios usando el buscador de abajo.
                    </td>
                  </tr>
                ) : (
                  items.map((it) => {
                    const lineNet =
                      it.cantidad * it.precioUnitario * (1 - (it.porcentajeBonificacion || 0) / 100);
                    const lineSub = discriminaIva
                      ? lineNet * (1 + (it.alicuotaIva || 0) / 100)
                      : lineNet;
                    const overStock = it.controlaStock && it.cantidad > it.stockActual;

                    return (
                      <tr key={it.key} className="align-top">
                        <td className="py-3 pr-4">
                          <input
                            type="text"
                            value={it.descripcion}
                            onChange={(e) => updateLine(it.key, { descripcion: e.target.value })}
                            className="h-9 w-full rounded-lg border border-transparent bg-transparent px-2 text-[13.5px] font-medium text-[#111A17] transition hover:border-[#E2E6DF] focus:border-[#0F6B54] focus:bg-white focus:outline-none"
                          />
                          <div className="mt-1 flex flex-wrap items-center gap-2 px-2 text-[11.5px] text-[#65766F]">
                            <span className="mono-code">{it.codigo}</span>
                            {overStock && (
                              <span className="inline-flex items-center gap-1 font-medium text-[#B45309]">
                                <AlertTriangle className="h-3 w-3" />
                                Stock disponible: {formatNumber(it.stockActual)} {it.unidadMedida}
                              </span>
                            )}
                          </div>
                        </td>
                        <td className="px-2.5 py-3">
                          <input
                            type="number"
                            min="0.01"
                            step="any"
                            value={it.cantidad === 0 ? '' : it.cantidad}
                            onChange={(e) =>
                              updateLine(it.key, {
                                cantidad: e.target.value === '' ? 0 : Math.max(0, Number(e.target.value)),
                              })
                            }
                            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-2.5 text-right text-[13.5px] font-medium text-[#111A17] tabular focus:border-[#0F6B54] focus:bg-white focus:outline-none"
                          />
                        </td>
                        <td className="px-4 py-3">
                          <div className="flex h-9 items-center justify-end text-[13.5px] font-medium text-[#41514B] tabular">
                            {formatARS(it.precioUnitario, activeMoneda?.simbolo)}
                          </div>
                        </td>
                        <td className="px-2.5 py-3">
                          <div className="relative">
                            <input
                              type="number"
                              min="0"
                              max="100"
                              step="1"
                              value={it.porcentajeBonificacion}
                              onChange={(e) =>
                                updateLine(it.key, {
                                  porcentajeBonificacion: Math.min(100, Math.max(0, Number(e.target.value))),
                                })
                              }
                              className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] pl-2.5 pr-6 text-right text-[13px] text-[#41514B] tabular focus:border-[#0F6B54] focus:bg-white focus:outline-none"
                            />
                            <span className="pointer-events-none absolute right-2.5 top-1/2 -translate-y-1/2 text-[12px] text-[#65766F]">
                              %
                            </span>
                          </div>
                        </td>
                        {discriminaIva && (
                          <td className="px-2.5 py-3">
                            <Select
                              size="sm"
                              value={String(it.alicuotaIva)}
                              onChange={(v) => updateLine(it.key, { alicuotaIva: Number(v) })}
                              options={IVA_RATE_OPTIONS}
                            />
                          </td>
                        )}
                        <td className="pl-4 pr-3 py-3">
                          <div className="flex h-9 items-center justify-end text-[13.5px] font-semibold text-[#111A17] tabular">
                            {formatARS(lineSub, activeMoneda?.simbolo)}
                          </div>
                        </td>
                        <td className="py-3 text-right">
                          <div className="flex h-9 items-center justify-end">
                            <button
                              type="button"
                              onClick={() => removeLine(it.key)}
                              aria-label={`Quitar ${it.descripcion}`}
                              className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#FEF2F2] hover:text-[#B91C1C]"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>

          {/* Quick-Add Bar */}
          <div ref={artBoxRef} className="relative mt-4 flex flex-wrap items-center gap-2.5">
            <div className="relative min-w-[260px] flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
              <input
                type="text"
                value={artQuery}
                onChange={(e) => setArtQuery(e.target.value)}
                onKeyDown={(e) => {
                  if (!artDropOpen || artSuggestions.length === 0) return;
                  if (e.key === 'ArrowDown') {
                    e.preventDefault();
                    setArtHighlight((i) => Math.min(artSuggestions.length - 1, i + 1));
                  } else if (e.key === 'ArrowUp') {
                    e.preventDefault();
                    setArtHighlight((i) => Math.max(0, i - 1));
                  } else if (e.key === 'Enter') {
                    e.preventDefault();
                    addArticle(artSuggestions[artHighlight]);
                  }
                }}
                placeholder="Código o descripción del artículo..."
                className="h-10 w-full rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] pl-9 pr-3 text-[13.5px] text-[#111A17] placeholder:text-[#65766F] transition focus:border-[#0F6B54] focus:bg-white focus:outline-none"
              />
            </div>
            <button
              type="button"
              onClick={() => setArticuloExplorerOpen(true)}
              className="inline-flex h-10 items-center gap-1.5 rounded-xl border border-[#B5DFD2] bg-[#EBF7F3] px-4 text-[13px] font-semibold text-[#0B5542] transition hover:bg-[#daf0e8]"
            >
              <Package className="h-4 w-4" />
              Explorar catálogo
            </button>

            <AnimatePresence>
              {artDropOpen && artSuggestions.length > 0 && (
                <motion.div
                  initial={{ opacity: 0, y: -4 }}
                  animate={{ opacity: 1, y: 0 }}
                  exit={{ opacity: 0, y: -4 }}
                  transition={{ duration: 0.14 }}
                  className="absolute left-0 right-0 top-11 z-40 overflow-hidden rounded-xl border border-[#E2E6DF] bg-white p-1.5 shadow-xl shadow-black/10"
                >
                  {artSuggestions.map((a, idx) => (
                    <button
                      key={a.id}
                      type="button"
                      onMouseEnter={() => setArtHighlight(idx)}
                      onClick={() => addArticle(a)}
                      className={`flex w-full items-center justify-between gap-3 rounded-lg px-3 py-2 text-left transition ${
                        idx === artHighlight ? 'bg-[#EBF7F3]' : 'hover:bg-[#F9FAF8]'
                      }`}
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-2">
                          <span className="mono-code text-[11.5px] text-[#65766F]">{a.codigo}</span>
                          <span className="truncate text-[13.5px] font-medium text-[#111A17]">
                            {a.denominacion}
                          </span>
                        </div>
                        <div className="text-[11.5px] text-[#65766F]">
                          {a.tipo === 'SERVICIO'
                            ? 'Servicio'
                            : a.controlaStock
                              ? `Stock: ${formatNumber(a.stockActual)} ${a.unidadMedida}`
                              : 'Producto'}
                        </div>
                      </div>
                      <span className="shrink-0 text-[13.5px] font-semibold text-[#111A17] tabular">
                        {formatARS(a.precioVenta, activeMoneda?.simbolo)}
                      </span>
                    </button>
                  ))}
                </motion.div>
              )}
            </AnimatePresence>
          </div>
        </div>

        {/* Section 4: Flush-aligned Notes & Summary Ledger */}
        <div className="grid grid-cols-1 items-stretch gap-6 rounded-b-2xl border-t border-[#E2E6DF] bg-[#F9FAF8]/70 p-6 lg:grid-cols-12">
          <div className="flex flex-col lg:col-span-7">
            <label htmlFor="obs-factura" className="mb-1.5 block text-[12.5px] font-semibold text-[#41514B]">
              Observaciones (opcional)
            </label>
            <textarea
              id="obs-factura"
              rows={3}
              value={observaciones}
              onChange={(e) => {
                setObservaciones(e.target.value);
                setDirty(true);
              }}
              placeholder="Notas comerciales, número de orden de compra o condiciones de entrega..."
              className="min-h-[108px] flex-1 resize-none rounded-xl border border-[#E2E6DF] bg-white p-3 text-[13px] text-[#111A17] placeholder:text-[#65766F] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>

          <div className="flex flex-col lg:col-span-5">
            <div className="mb-1.5 text-[12.5px] font-semibold text-[#41514B]">Resumen</div>
            <div className="flex flex-1 flex-col justify-between rounded-xl border border-[#E2E6DF] bg-white p-4">
              <div className="space-y-1.5 text-[13px]">
                <div className="flex justify-between text-[#65766F]">
                  <span>
                    {items.length} {items.length === 1 ? 'ítem' : 'ítems'}
                  </span>
                  <span className="font-medium text-[#111A17] tabular">
                    {formatARS(totals.brutoSinDto, activeMoneda?.simbolo)}
                  </span>
                </div>
                {totals.descuento > 0 && (
                  <div className="flex justify-between text-[#65766F]">
                    <span>Bonificaciones</span>
                    <span className="font-medium text-[#047857] tabular">
                      -{formatARS(totals.descuento, activeMoneda?.simbolo)}
                    </span>
                  </div>
                )}
                {discriminaIva && (
                  <>
                    <div className="flex justify-between text-[#65766F]">
                      <span>Neto gravado</span>
                      <span className="font-medium text-[#111A17] tabular">
                        {formatARS(totals.neto, activeMoneda?.simbolo)}
                      </span>
                    </div>
                    <div className="flex justify-between text-[#65766F]">
                      <span>IVA discriminado</span>
                      <span className="font-medium text-[#111A17] tabular">
                        {formatARS(totals.iva, activeMoneda?.simbolo)}
                      </span>
                    </div>
                  </>
                )}
              </div>

              <div className="mt-3 flex items-baseline justify-between border-t border-[#E2E6DF] pt-3">
                <span className="text-[13.5px] font-semibold text-[#41514B]">Total a facturar</span>
                <span className="text-[22px] font-semibold tracking-[-0.02em] text-[#111A17] tabular">
                  {formatARS(totals.total, activeMoneda?.simbolo)}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Client Explorer Modal with INLINE Quick-Create */}
      <EntityExplorerModal<Cliente>
        open={clienteExplorerOpen}
        onClose={() => {
          setClienteExplorerOpen(false);
          resetQuickCreateClient();
        }}
        title="Explorar clientes"
        subtitle="Buscá por razón social o CUIT/CUIL"
        searchPlaceholder="Razón social o CUIT..."
        fetchPage={fetchClientsExplorerPage}
        getRowKey={(c) => c.id}
        onSelect={selectCliente}
        createLabel={perms.canManageClients ? 'Nuevo cliente' : undefined}
        renderCreateForm={
          perms.canManageClients
            ? ({ onCancel, onCreated }) => (
                <form
                  onSubmit={async (e) => {
                    e.preventDefault();
                    if (!qcDenom.trim() || !qcCuit.trim()) {
                      toast.warning('Completá razón social y CUIT/CUIL');
                      return;
                    }
                    const cuitCheck = validateCuitCuil(qcCuit, { allowDni: true });
                    if (cuitCheck.status === 'invalid' || cuitCheck.status === 'incomplete') {
                      toast.warning(cuitCheck.message || 'CUIT/CUIL inválido o incompleto');
                      return;
                    }
                    setQcSaving(true);
                    try {
                      const created = await clientesApi.crear({
                        denominacion: qcDenom.trim(),
                        cuitCuil: qcCuit.replace(/\D/g, ''),
                        condicionIvaId: qcIvaId ? Number(qcIvaId) : null,
                      });
                      toast.success('Cliente creado y seleccionado');
                      resetQuickCreateClient();
                      onCreated(created);
                    } catch (err) {
                      toast.error('Error al crear cliente', err instanceof Error ? err.message : undefined);
                    } finally {
                      setQcSaving(false);
                    }
                  }}
                  className="space-y-4"
                >
                  <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
                    <div>
                      <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                        Razón social / nombre *
                      </label>
                      <input
                        type="text"
                        required
                        autoFocus
                        value={qcDenom}
                        onChange={(e) => setQcDenom(e.target.value)}
                        placeholder="Ej: Estudio Sur S.R.L."
                        className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                      />
                    </div>
                    <div>
                      <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                        CUIT / CUIL / DNI *
                      </label>
                      <input
                        type="text"
                        required
                        value={qcCuit}
                        onChange={(e) => setQcCuit(e.target.value)}
                        placeholder="30-71589234-9"
                        className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
                      />
                      <CuitValidationHint value={qcCuit} allowDni />
                    </div>
                  </div>
                  <div>
                    <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                      Condición frente al IVA
                    </label>
                    <Select
                      value={qcIvaId}
                      onChange={setQcIvaId}
                      placeholder="Seleccionar condición..."
                      options={condicionesIva.map((c) => ({ value: String(c.id), label: c.denominacion }))}
                    />
                  </div>
                  <div className="flex justify-end gap-2 pt-2">
                    <button
                      type="button"
                      onClick={() => {
                        resetQuickCreateClient();
                        onCancel();
                      }}
                      className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
                    >
                      Cancelar
                    </button>
                    <button
                      type="submit"
                      disabled={qcSaving}
                      className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
                    >
                      {qcSaving ? 'Creando...' : 'Crear y seleccionar'}
                    </button>
                  </div>
                </form>
              )
            : undefined
        }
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

      {/* Article Explorer Modal with Filters + Role-Gated Inline Quick-Create */}
      <EntityExplorerModal<ArticuloPrecio>
        open={articuloExplorerOpen}
        onClose={() => {
          setArticuloExplorerOpen(false);
          resetQuickCreateArticle();
        }}
        title="Explorar catálogo"
        subtitle={`Lista activa: ${listasPrecio.find((l) => String(l.id) === listaPrecioId)?.denominacion ?? '—'}`}
        searchPlaceholder="Buscar por código o descripción..."
        fetchPage={fetchArticlesExplorer}
        refreshTrigger={artExplorerRefresh}
        getRowKey={(a) => a.id}
        onSelect={addArticle}
        extraFilters={
          <div className="flex items-center gap-2">
            <div className="w-40">
              <Select
                size="sm"
                value={artExplorerRubro}
                onChange={(v) => {
                  setArtExplorerRubro(v);
                  setArtExplorerRefresh((n) => n + 1);
                }}
                options={[
                  { value: '', label: 'Todos los rubros' },
                  ...rubros.map((r) => ({ value: String(r.id), label: r.denominacion })),
                ]}
              />
            </div>
            <button
              type="button"
              onClick={() => {
                setArtExplorerSoloStock((v) => !v);
                setArtExplorerRefresh((n) => n + 1);
              }}
              className={`h-9 rounded-lg border px-2.5 text-[12px] font-medium transition ${
                artExplorerSoloStock
                  ? 'border-[#B5DFD2] bg-[#EBF7F3] text-[#0B5542]'
                  : 'border-[#E2E6DF] bg-white text-[#41514B]'
              }`}
            >
              Con stock
            </button>
          </div>
        }
        createLabel={perms.canManageCatalog ? 'Nuevo artículo' : undefined}
        renderCreateForm={
          perms.canManageCatalog
            ? ({ onCancel, onCreated }) => (
                <form
                  onSubmit={async (e) => {
                    e.preventDefault();
                    const precioNum = Number(qaPrecio);
                    if (!qaCodigo.trim() || !qaDenom.trim() || !Number.isFinite(precioNum) || precioNum <= 0 || !listaPrecioId) {
                      toast.warning('Completá código, descripción y un precio mayor a cero');
                      return;
                    }
                    setQaSaving(true);
                    try {
                      const created = await articulosApi.crear({
                        codigo: qaCodigo.trim(),
                        denominacion: qaDenom.trim(),
                        tipo: qaTipo,
                        controlaStock: qaTipo === 'PRODUCTO',
                        stockActual: 0,
                        stockMinimo: 0,
                        unidadMedida: qaTipo === 'SERVICIO' ? 'hs' : 'u.',
                        alicuotaIva: 21,
                        precios: [{ listaPrecioId: Number(listaPrecioId), precioVenta: precioNum }],
                      });
                      const priceRow = created.precios.find((p) => p.listaPrecioId === Number(listaPrecioId));
                      if (priceRow) {
                        onCreated({
                          id: created.id,
                          codigo: created.codigo,
                          denominacion: created.denominacion,
                          marca: created.marcaDenominacion,
                          precioVenta: priceRow.precioVenta,
                          listaPrecioArticuloId: priceRow.id,
                          listaPrecioId: priceRow.listaPrecioId,
                          listaPrecioDenominacion: priceRow.listaPrecio,
                          tipo: created.tipo,
                          controlaStock: created.controlaStock,
                          stockActual: created.stockActual,
                          stockMinimo: created.stockMinimo,
                          unidadMedida: created.unidadMedida,
                          alicuotaIva: created.alicuotaIva,
                        });
                        toast.success('Artículo creado y agregado');
                      } else {
                        toast.warning('Artículo creado, pero no pudimos vincularlo a la lista activa');
                      }
                      resetQuickCreateArticle();
                    } catch (err) {
                      toast.error('Error al crear artículo', err instanceof Error ? err.message : undefined);
                    } finally {
                      setQaSaving(false);
                    }
                  }}
                  className="space-y-4"
                >
                  <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-3">
                    <div>
                      <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Código *</label>
                      <input
                        type="text"
                        required
                        autoFocus
                        value={qaCodigo}
                        onChange={(e) => setQaCodigo(e.target.value)}
                        placeholder="ART-100"
                        className="mono-code h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                      />
                    </div>
                    <div className="sm:col-span-2">
                      <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Descripción *</label>
                      <input
                        type="text"
                        required
                        value={qaDenom}
                        onChange={(e) => setQaDenom(e.target.value)}
                        placeholder="Nombre del producto o servicio"
                        className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                      />
                    </div>
                  </div>
                  <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
                    <div>
                      <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Tipo</label>
                      <Select
                        value={qaTipo}
                        onChange={(v) => setQaTipo(v as TipoArticulo)}
                        options={[
                          { value: 'PRODUCTO', label: 'Producto' },
                          { value: 'SERVICIO', label: 'Servicio' },
                        ]}
                      />
                    </div>
                    <div>
                      <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                        Precio en lista activa ($) *
                      </label>
                      <input
                        type="number"
                        step="0.01"
                        min="0.01"
                        required
                        value={qaPrecio}
                        onChange={(e) => setQaPrecio(e.target.value)}
                        placeholder="0,00"
                        className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3 text-right text-[13.5px] font-semibold tabular focus:border-[#0F6B54] focus:outline-none"
                      />
                    </div>
                  </div>
                  <div className="flex justify-end gap-2 pt-2">
                    <button
                      type="button"
                      onClick={() => {
                        resetQuickCreateArticle();
                        onCancel();
                      }}
                      className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
                    >
                      Cancelar
                    </button>
                    <button
                      type="submit"
                      disabled={qaSaving}
                      className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
                    >
                      {qaSaving ? 'Creando...' : 'Crear y agregar'}
                    </button>
                  </div>
                </form>
              )
            : undefined
        }
        columns={[
          {
            key: 'cod',
            header: 'Código',
            render: (a) => <span className="mono-code text-[12px] text-[#65766F]">{a.codigo}</span>,
          },
          {
            key: 'den',
            header: 'Descripción',
            render: (a) => (
              <div>
                <div className="font-medium text-[#111A17]">{a.denominacion}</div>
                {a.marca && <div className="text-[11.5px] text-[#65766F]">{a.marca}</div>}
              </div>
            ),
          },
          {
            key: 'stock',
            header: 'Stock',
            align: 'right',
            render: (a) =>
              a.tipo === 'SERVICIO' ? (
                <span className="text-[12px] text-[#65766F]">Servicio</span>
              ) : a.controlaStock ? (
                <span
                  className={`font-medium tabular ${
                    a.stockActual <= a.stockMinimo ? 'text-[#B91C1C]' : 'text-[#41514B]'
                  }`}
                >
                  {formatNumber(a.stockActual)} {a.unidadMedida}
                </span>
              ) : (
                <span className="text-[#65766F]">—</span>
              ),
          },
          {
            key: 'precio',
            header: 'Precio',
            align: 'right',
            render: (a) => (
              <span className="font-semibold text-[#111A17] tabular">
                {formatARS(a.precioVenta, activeMoneda?.simbolo)}
              </span>
            ),
          },
        ]}
      />

      {/* Confirm ARCA Issuance */}
      <ConfirmModal
        open={arcaConfirmOpen}
        onClose={() => setArcaConfirmOpen(false)}
        onConfirm={() => handleSave(true)}
        loading={saving}
        tone="brand"
        title={`Emitir ${tipoComprobanteLabel(tipoComprobante)} ante ARCA`}
        confirmLabel="Confirmar y solicitar CAE"
        description={
          <div className="space-y-2">
            <p>
              Se emitirá <strong>{tipoComprobanteLabel(tipoComprobante)}</strong> a nombre de{' '}
              <strong>{receptorDisplayName}</strong> por un total de{' '}
              <strong className="tabular">{formatARS(totals.total, activeMoneda?.simbolo)}</strong>.
            </p>
            <p className="text-[12.5px] text-[#65766F]">
              Una vez autorizado con CAE no puede modificarse ni eliminarse (solo anularse con nota de crédito).
            </p>
          </div>
        }
      />

      {/* Unsaved Changes Guard */}
      <ConfirmModal
        open={leaveConfirmOpen}
        onClose={() => setLeaveConfirmOpen(false)}
        onConfirm={() => navigate('/comprobantes')}
        tone="warning"
        title="¿Salir sin guardar?"
        confirmLabel="Salir sin guardar"
        cancelLabel="Seguir editando"
        description={
          editId
            ? 'Tenés modificaciones sin guardar en este borrador. Si salís ahora, se perderán.'
            : 'Tenés cambios sin guardar. Podés recuperar tu progreso al volver a Nuevo comprobante, o guardar un borrador antes de salir.'
        }
      />
    </motion.div>
  );
}
