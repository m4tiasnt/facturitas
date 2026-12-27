import type {
  AbonoMensual,
  AbonoMensualRequest,
  ActualizacionMasivaPreciosRequest,
  ActualizacionMasivaPreciosResponse,
  AjusteStockRequest,
  ArticuloDetalle,
  ArticuloPrecio,
  ArticuloRequest,
  AuditoriaEvento,
  Cliente,
  ClienteDetalle,
  ClienteRequest,
  Cobro,
  CobroRequest,
  ComprobantePublico,
  CondicionIva,
  ConfigSistema,
  ConfiguracionEmisor,
  ConfiguracionEmisorRequest,
  CuentaCorrienteCliente,
  DashboardResumen,
  EnlacePublico,
  EstadoCobro,
  EstadoFactura,
  EstadoPresupuesto,
  FacturaVenta,
  FacturaVentaListado,
  FacturaVentaRequest,
  LibroIvaVentas,
  ListaPrecio,
  ListaPrecioArticulo,
  LoginResponse,
  Marca,
  MovimientoStock,
  Presupuesto,
  PresupuestoPublico,
  PresupuestoRequest,
  PuntoVenta,
  PuntoVentaRequest,
  RespuestaPaginada,
  ResultadoAutorizacion,
  RolUsuario,
  Rubro,
  TipoComprobante,
  TipoMoneda,
  Usuario,
  UsuarioCreateRequest,
  UsuarioPerfil,
  UsuarioUpdateRequest,
} from '../types';

const TOKEN_KEY = 'facturitas_jwt_v2';
const API_BASE = (import.meta.env.VITE_API_URL ?? '').replace(/\/+$/, '');

function resolveApiUrl(path: string): string {
  if (!API_BASE || /^https?:\/\//i.test(path)) return path;
  return `${API_BASE}${path.startsWith('/') ? path : `/${path}`}`;
}

export function getStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setStoredToken(token: string | null): void {
  try {
    if (token) {
      localStorage.setItem(TOKEN_KEY, token);
    } else {
      localStorage.removeItem(TOKEN_KEY);
    }
  } catch {
    // ignore storage errors
  }
}

export class ApiError extends Error {
  status: number;
  detalles?: Record<string, string>;

  constructor(message: string, status: number, detalles?: Record<string, string>) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.detalles = detalles;
  }
}

let unauthorizedHandler: (() => void) | null = null;
export function registerUnauthorizedHandler(fn: () => void): void {
  unauthorizedHandler = fn;
}

type WakeupListener = (waking: boolean) => void;
const wakeupListeners = new Set<WakeupListener>();
let activeWakeupSignals = 0;

function notifyWakeupListeners(): void {
  const isWaking = activeWakeupSignals > 0;
  wakeupListeners.forEach((fn) => fn(isWaking));
}

export function subscribeServerWakeup(fn: WakeupListener): () => void {
  wakeupListeners.add(fn);
  fn(activeWakeupSignals > 0);
  return () => {
    wakeupListeners.delete(fn);
  };
}

const TRANSIENT_WAKEUP_STATUSES = new Set([502, 503, 504]);
const WAKEUP_RETRY_DELAYS_MS = [2000, 3000, 4000, 5000, 6000];
const SLOW_REQUEST_THRESHOLD_MS = 2500;

function canRetryOnColdStart(path: string, method?: string): boolean {
  const m = (method ?? 'GET').toUpperCase();
  if (m === 'GET' || m === 'HEAD') return true;
  if (m === 'POST' && path.startsWith('/api/auth/login')) return true;
  return false;
}

function sleep(ms: number): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function buildQuery(params: Record<string, unknown>): string {
  const qs = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      qs.set(k, String(v));
    }
  });
  const str = qs.toString();
  return str ? `?${str}` : '';
}

async function fetchWithColdStartRetry(
  url: string,
  init: RequestInit,
  retryable: boolean
): Promise<Response> {
  let signaled = false;
  const markWaking = () => {
    if (!signaled) {
      signaled = true;
      activeWakeupSignals += 1;
      notifyWakeupListeners();
    }
  };
  const clearWaking = () => {
    if (signaled) {
      signaled = false;
      activeWakeupSignals = Math.max(0, activeWakeupSignals - 1);
      notifyWakeupListeners();
    }
  };

  const slowTimer = setTimeout(markWaking, SLOW_REQUEST_THRESHOLD_MS);
  const maxAttempts = retryable ? WAKEUP_RETRY_DELAYS_MS.length + 1 : 1;

  try {
    let lastError: unknown = null;
    for (let attempt = 0; attempt < maxAttempts; attempt++) {
      try {
        const res = await fetch(url, init);
        if (retryable && TRANSIENT_WAKEUP_STATUSES.has(res.status) && attempt < maxAttempts - 1) {
          markWaking();
          await sleep(WAKEUP_RETRY_DELAYS_MS[attempt]);
          continue;
        }
        return res;
      } catch (err) {
        lastError = err;
        if (retryable && attempt < maxAttempts - 1) {
          markWaking();
          await sleep(WAKEUP_RETRY_DELAYS_MS[attempt]);
          continue;
        }
        throw err;
      }
    }
    throw lastError ?? new Error('No pudimos conectar con el servidor.');
  } finally {
    clearTimeout(slowTimer);
    clearWaking();
  }
}

async function apiFetch<T>(
  path: string,
  options: RequestInit & { skipAuthRedirect?: boolean; omitAuthHeader?: boolean } = {}
): Promise<T> {
  const { skipAuthRedirect, omitAuthHeader, headers, ...rest } = options;
  const token = omitAuthHeader ? null : getStoredToken();
  const mergedHeaders: Record<string, string> = {
    Accept: 'application/json',
    ...(rest.body ? { 'Content-Type': 'application/json' } : {}),
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
    ...(headers as Record<string, string> | undefined),
  };

  const retryable = canRetryOnColdStart(path, rest.method);
  const res = await fetchWithColdStartRetry(resolveApiUrl(path), { ...rest, headers: mergedHeaders }, retryable);

  if (res.status === 401 && !skipAuthRedirect) {
    setStoredToken(null);
    unauthorizedHandler?.();
  }

  if (res.status === 204) {
    return undefined as unknown as T;
  }

  const contentType = res.headers.get('content-type') ?? '';
  let data: unknown = null;
  if (contentType.includes('application/json')) {
    data = await res.json().catch(() => null);
  } else {
    const text = await res.text().catch(() => '');
    data = text ? { mensaje: text } : null;
  }

  if (!res.ok) {
    if (TRANSIENT_WAKEUP_STATUSES.has(res.status)) {
      throw new ApiError(
        'El servidor está iniciando o temporalmente no disponible. Intentá nuevamente en unos segundos.',
        res.status
      );
    }
    const errObj = (data ?? {}) as { mensaje?: string; message?: string; error?: string; errores?: Record<string, string> };
    const msg =
      errObj.mensaje ||
      errObj.message ||
      errObj.error ||
      (res.status >= 500 ? 'No pudimos conectar con el servidor. Intentá nuevamente.' : `Error (${res.status})`);
    throw new ApiError(msg, res.status, errObj.errores);
  }

  return data as T;
}

async function apiDownloadBlob(
  path: string,
  fallbackFilename: string,
  options: { skipAuthRedirect?: boolean; omitAuthHeader?: boolean } = {}
): Promise<void> {
  const token = options.omitAuthHeader ? null : getStoredToken();
  const res = await fetch(resolveApiUrl(path), {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (res.status === 401) {
    if (!options.skipAuthRedirect) {
      setStoredToken(null);
      unauthorizedHandler?.();
    }
    throw new ApiError('Sesión expirada. Iniciá sesión nuevamente.', 401);
  }
  if (!res.ok) {
    let msg = `Error al descargar (${res.status})`;
    try {
      const json = await res.json();
      if (json?.mensaje) msg = json.mensaje;
    } catch {
      // ignore
    }
    throw new ApiError(msg, res.status);
  }

  const blob = await res.blob();
  const disposition = res.headers.get('content-disposition') ?? '';
  const match = disposition.match(/filename="?([^";]+)"?/i);
  const filename = match?.[1]?.trim() || fallbackFilename;

  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 2000);
}

export const authApi = {
  login: (usuario: string, clave: string) =>
    apiFetch<LoginResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ usuario, clave }),
      skipAuthRedirect: true,
    }),
  me: () => apiFetch<UsuarioPerfil>('/api/auth/me'),
  cambiarClave: (claveActual: string, claveNueva: string) =>
    apiFetch<void>('/api/auth/cambiar-clave', {
      method: 'PUT',
      body: JSON.stringify({ claveActual, claveNueva }),
    }),
};

export const configApi = {
  sistema: () => apiFetch<ConfigSistema>('/api/config/sistema', { skipAuthRedirect: true, omitAuthHeader: true }),
  emisor: () => apiFetch<ConfiguracionEmisor>('/api/config/emisor'),
  actualizarEmisor: (body: ConfiguracionEmisorRequest) =>
    apiFetch<ConfiguracionEmisor>('/api/config/emisor', {
      method: 'PUT',
      body: JSON.stringify(body),
    }),
};

export const dashboardApi = {
  resumen: () => apiFetch<DashboardResumen>('/api/dashboard/resumen'),
};

export interface FacturasQuery {
  fechaDesde?: string;
  fechaHasta?: string;
  estado?: EstadoFactura;
  montoMinimo?: number;
  montoMaximo?: number;
  clienteId?: number;
  puntoVentaId?: number;
  tipoComprobante?: TipoComprobante;
  estadoCobro?: EstadoCobro;
  usuarioCargaId?: number;
  busqueda?: string;
  informadaArca?: boolean;
  pagina?: number;
  tamanio?: number;
}

export const facturasApi = {
  listar: (q: FacturasQuery = {}) =>
    apiFetch<RespuestaPaginada<FacturaVentaListado>>(`/api/facturas${buildQuery(q as Record<string, unknown>)}`),
  obtener: (id: number) => apiFetch<FacturaVenta>(`/api/facturas/${id}`),
  crear: (body: FacturaVentaRequest) =>
    apiFetch<FacturaVenta>('/api/facturas', { method: 'POST', body: JSON.stringify(body) }),
  actualizar: (id: number, body: FacturaVentaRequest) =>
    apiFetch<FacturaVenta>(`/api/facturas/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  duplicar: (id: number) =>
    apiFetch<FacturaVenta>(`/api/facturas/${id}/duplicar`, { method: 'POST' }),
  emitirNotaCredito: (id: number, body: { motivo?: string; autorizarInmediatamente: boolean }) =>
    apiFetch<FacturaVenta>(`/api/facturas/${id}/nota-credito`, {
      method: 'POST',
      body: JSON.stringify(body),
    }),
  eliminar: (id: number) => apiFetch<void>(`/api/facturas/${id}`, { method: 'DELETE' }),
  anular: (id: number) => apiFetch<FacturaVenta>(`/api/facturas/${id}/anular`, { method: 'POST' }),
  informarArca: (id: number) =>
    apiFetch<ResultadoAutorizacion>(`/api/facturas/${id}/informar-arca`, { method: 'POST' }),
  informarArcaLote: (ids: number[]) =>
    apiFetch<ResultadoAutorizacion[]>('/api/facturas/informar-arca-lote', {
      method: 'POST',
      body: JSON.stringify(ids),
    }),
  descargarPdf: (id: number, filename?: string) =>
    apiDownloadBlob(`/api/facturas/${id}/pdf`, filename || `comprobante-${id}.pdf`),
  generarEnlacePublico: (id: number, regenerar = false) =>
    apiFetch<EnlacePublico>(`/api/facturas/${id}/enlace-publico${buildQuery({ regenerar: regenerar || undefined })}`, {
      method: 'POST',
    }),
  revocarEnlacePublico: (id: number) =>
    apiFetch<void>(`/api/facturas/${id}/enlace-publico`, { method: 'DELETE' }),
};

export const reportesApi = {
  descargarPdf: (q: FacturasQuery = {}) =>
    apiDownloadBlob(`/api/reportes/facturas/pdf${buildQuery(q as Record<string, unknown>)}`, 'reporte_comprobantes.pdf'),
  descargarExcel: (q: FacturasQuery = {}) =>
    apiDownloadBlob(`/api/reportes/facturas/excel${buildQuery(q as Record<string, unknown>)}`, 'reporte_comprobantes.xlsx'),
  libroIvaVentas: (anio: number, mes: number) =>
    apiFetch<LibroIvaVentas>(`/api/reportes/libro-iva-ventas${buildQuery({ anio, mes })}`),
  descargarLibroIvaExcel: (anio: number, mes: number) =>
    apiDownloadBlob(
      `/api/reportes/libro-iva-ventas/excel${buildQuery({ anio, mes })}`,
      `libro_iva_ventas_${anio}_${String(mes).padStart(2, '0')}.xlsx`
    ),
  descargarLibroIvaTxt: (anio: number, mes: number) =>
    apiDownloadBlob(
      `/api/reportes/libro-iva-ventas/txt${buildQuery({ anio, mes })}`,
      `LIBRO_IVA_DIGITAL_VENTAS_${anio}${String(mes).padStart(2, '0')}.txt`
    ),
};

export const presupuestosApi = {
  listar: (q: { estado?: EstadoPresupuesto; clienteId?: number; busqueda?: string; pagina?: number; tamanio?: number } = {}) =>
    apiFetch<RespuestaPaginada<Presupuesto>>(`/api/presupuestos${buildQuery(q)}`),
  obtener: (id: number) => apiFetch<Presupuesto>(`/api/presupuestos/${id}`),
  crear: (body: PresupuestoRequest) =>
    apiFetch<Presupuesto>('/api/presupuestos', { method: 'POST', body: JSON.stringify(body) }),
  actualizar: (id: number, body: PresupuestoRequest) =>
    apiFetch<Presupuesto>(`/api/presupuestos/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  cambiarEstado: (id: number, estado: EstadoPresupuesto) =>
    apiFetch<Presupuesto>(`/api/presupuestos/${id}/estado`, {
      method: 'PATCH',
      body: JSON.stringify({ estado }),
    }),
  convertirAFactura: (id: number) =>
    apiFetch<FacturaVenta>(`/api/presupuestos/${id}/convertir-factura`, { method: 'POST' }),
  eliminar: (id: number) => apiFetch<void>(`/api/presupuestos/${id}`, { method: 'DELETE' }),
  descargarPdf: (id: number, filename?: string) =>
    apiDownloadBlob(`/api/presupuestos/${id}/pdf`, filename || `presupuesto-${id}.pdf`),
  generarEnlacePublico: (id: number, regenerar = false) =>
    apiFetch<EnlacePublico>(`/api/presupuestos/${id}/enlace-publico${buildQuery({ regenerar: regenerar || undefined })}`, {
      method: 'POST',
    }),
  revocarEnlacePublico: (id: number) =>
    apiFetch<void>(`/api/presupuestos/${id}/enlace-publico`, { method: 'DELETE' }),
};

export const cobrosApi = {
  listar: (q: { clienteId?: number; pagina?: number; tamanio?: number } = {}) =>
    apiFetch<RespuestaPaginada<Cobro>>(`/api/cobros${buildQuery(q)}`),
  listarPorFactura: (facturaId: number) => apiFetch<Cobro[]>(`/api/cobros/factura/${facturaId}`),
  registrar: (body: CobroRequest) =>
    apiFetch<Cobro>('/api/cobros', { method: 'POST', body: JSON.stringify(body) }),
  anular: (id: number) => apiFetch<void>(`/api/cobros/${id}`, { method: 'DELETE' }),
  cuentaCorriente: (clienteId: number) =>
    apiFetch<CuentaCorrienteCliente>(`/api/cobros/cuenta-corriente/${clienteId}`),
  descargarReciboPdf: (id: number, filename?: string) =>
    apiDownloadBlob(`/api/cobros/${id}/pdf`, filename || `recibo_REC-${String(id).padStart(8, '0')}.pdf`),
};

export const abonosApi = {
  listar: () => apiFetch<AbonoMensual[]>('/api/abonos'),
  crear: (body: AbonoMensualRequest) =>
    apiFetch<AbonoMensual>('/api/abonos', { method: 'POST', body: JSON.stringify(body) }),
  crearDesdeFactura: (facturaId: number, body?: { nombre?: string; diaEmision?: number }) =>
    apiFetch<AbonoMensual>(`/api/abonos/desde-factura/${facturaId}`, {
      method: 'POST',
      body: JSON.stringify(body ?? {}),
    }),
  actualizar: (id: number, body: AbonoMensualRequest) =>
    apiFetch<AbonoMensual>(`/api/abonos/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  cambiarActivo: (id: number, activo: boolean) =>
    apiFetch<AbonoMensual>(`/api/abonos/${id}/activo`, {
      method: 'PATCH',
      body: JSON.stringify({ activo }),
    }),
  eliminar: (id: number) => apiFetch<void>(`/api/abonos/${id}`, { method: 'DELETE' }),
  generarPendientes: (abonoIds?: number[]) =>
    apiFetch<{ periodo: string; cantidad: number; comprobantes: FacturaVenta[] }>('/api/abonos/generar-pendientes', {
      method: 'POST',
      body: JSON.stringify(abonoIds ? { abonoIds } : {}),
    }),
};

export const stockApi = {
  listarMovimientos: (q: { articuloId?: number; pagina?: number; tamanio?: number } = {}) =>
    apiFetch<RespuestaPaginada<MovimientoStock>>(`/api/stock/movimientos${buildQuery(q)}`),
  registrarMovimiento: (body: AjusteStockRequest) =>
    apiFetch<MovimientoStock>('/api/stock/movimientos', {
      method: 'POST',
      body: JSON.stringify(body),
    }),
};

export const clientesApi = {
  buscar: (q: { cuit?: string; razonSocial?: string; page?: number; size?: number } = {}) =>
    apiFetch<RespuestaPaginada<Cliente>>(`/api/clientes/buscar${buildQuery(q)}`),
  listar: (q: { busqueda?: string; incluirInactivos?: boolean; pagina?: number; tamanio?: number } = {}) =>
    apiFetch<RespuestaPaginada<ClienteDetalle>>(`/api/clientes${buildQuery(q)}`),
  crear: (body: ClienteRequest) =>
    apiFetch<ClienteDetalle>('/api/clientes', { method: 'POST', body: JSON.stringify(body) }),
  actualizar: (id: number, body: ClienteRequest) =>
    apiFetch<ClienteDetalle>(`/api/clientes/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  eliminar: (id: number) => apiFetch<void>(`/api/clientes/${id}`, { method: 'DELETE' }),
  restaurar: (id: number) => apiFetch<ClienteDetalle>(`/api/clientes/${id}/restaurar`, { method: 'POST' }),
};

export const articulosApi = {
  buscar: (q: { listaPrecioId: number; codigo?: string; termino?: string; page?: number; size?: number }) =>
    apiFetch<RespuestaPaginada<ArticuloPrecio>>(`/api/articulos/buscar${buildQuery(q)}`),
  listasPrecio: (id: number) => apiFetch<ListaPrecioArticulo[]>(`/api/articulos/${id}/listas-precio`),
  listarGestion: (q: {
    busqueda?: string;
    rubroId?: number;
    marcaId?: number;
    soloStockBajo?: boolean;
    incluirInactivos?: boolean;
    pagina?: number;
    tamanio?: number;
  } = {}) =>
    apiFetch<RespuestaPaginada<ArticuloDetalle>>(`/api/articulos/gestion${buildQuery(q)}`),
  crear: (body: ArticuloRequest) =>
    apiFetch<ArticuloDetalle>('/api/articulos', { method: 'POST', body: JSON.stringify(body) }),
  actualizar: (id: number, body: ArticuloRequest) =>
    apiFetch<ArticuloDetalle>(`/api/articulos/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  eliminar: (id: number) => apiFetch<void>(`/api/articulos/${id}`, { method: 'DELETE' }),
  restaurar: (id: number) => apiFetch<ArticuloDetalle>(`/api/articulos/${id}/restaurar`, { method: 'POST' }),
};

export const catalogosApi = {
  listasPrecio: () => apiFetch<ListaPrecio[]>('/api/listas-precio'),
  crearListaPrecio: (body: { codigo: string; denominacion: string }) =>
    apiFetch<ListaPrecio>('/api/listas-precio', { method: 'POST', body: JSON.stringify(body) }),
  actualizarListaPrecio: (id: number, body: { codigo: string; denominacion: string }) =>
    apiFetch<ListaPrecio>(`/api/listas-precio/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  actualizacionMasivaPrecios: (body: ActualizacionMasivaPreciosRequest) =>
    apiFetch<ActualizacionMasivaPreciosResponse>('/api/listas-precio/actualizacion-masiva', {
      method: 'POST',
      body: JSON.stringify(body),
    }),

  rubros: () => apiFetch<Rubro[]>('/api/rubros'),
  crearRubro: (body: { codigo: number; denominacion: string }) =>
    apiFetch<Rubro>('/api/rubros', { method: 'POST', body: JSON.stringify(body) }),
  actualizarRubro: (id: number, body: { codigo: number; denominacion: string }) =>
    apiFetch<Rubro>(`/api/rubros/${id}`, { method: 'PUT', body: JSON.stringify(body) }),

  marcas: () => apiFetch<Marca[]>('/api/marcas'),
  crearMarca: (body: { codigo: number; denominacion: string }) =>
    apiFetch<Marca>('/api/marcas', { method: 'POST', body: JSON.stringify(body) }),
  actualizarMarca: (id: number, body: { codigo: number; denominacion: string }) =>
    apiFetch<Marca>(`/api/marcas/${id}`, { method: 'PUT', body: JSON.stringify(body) }),

  condicionesIva: () => apiFetch<CondicionIva[]>('/api/condiciones-iva'),
  tiposMoneda: () => apiFetch<TipoMoneda[]>('/api/tipos-moneda'),
};

export const puntosVentaApi = {
  listar: (incluirInactivos = false) =>
    apiFetch<PuntoVenta[]>(`/api/puntos-venta${buildQuery({ incluirInactivos })}`),
  crear: (body: PuntoVentaRequest) =>
    apiFetch<PuntoVenta>('/api/puntos-venta', { method: 'POST', body: JSON.stringify(body) }),
  actualizar: (id: number, body: PuntoVentaRequest) =>
    apiFetch<PuntoVenta>(`/api/puntos-venta/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  eliminar: (id: number) => apiFetch<void>(`/api/puntos-venta/${id}`, { method: 'DELETE' }),
  restaurar: (id: number) => apiFetch<PuntoVenta>(`/api/puntos-venta/${id}/restaurar`, { method: 'POST' }),
};

export const usuariosApi = {
  listar: (q: { busqueda?: string; rol?: RolUsuario; activo?: boolean; pagina?: number; tamanio?: number } = {}) =>
    apiFetch<RespuestaPaginada<Usuario>>(`/api/usuarios${buildQuery(q)}`),
  crear: (body: UsuarioCreateRequest) =>
    apiFetch<Usuario>('/api/usuarios', { method: 'POST', body: JSON.stringify(body) }),
  actualizar: (id: number, body: UsuarioUpdateRequest) =>
    apiFetch<Usuario>(`/api/usuarios/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
  resetearClave: (id: number, clave: string) =>
    apiFetch<void>(`/api/usuarios/${id}/clave`, { method: 'PUT', body: JSON.stringify({ clave }) }),
};

interface AuditoriaQuery {
  modulo?: string;
  accion?: string;
  severidad?: string;
  usuarioId?: number;
  entidadTipo?: string;
  entidadId?: number;
  fechaDesde?: string;
  fechaHasta?: string;
  busqueda?: string;
  pagina?: number;
  tamanio?: number;
}

export const auditoriaApi = {
  listar: (q: AuditoriaQuery = {}) =>
    apiFetch<RespuestaPaginada<AuditoriaEvento>>(`/api/auditoria${buildQuery(q as Record<string, unknown>)}`),
  porEntidad: (entidadTipo: string, entidadId: number) =>
    apiFetch<AuditoriaEvento[]>(`/api/auditoria/entidad/${entidadTipo}/${entidadId}`),
  exportarCsv: (q: AuditoriaQuery = {}) =>
    apiDownloadBlob(`/api/auditoria/export/csv${buildQuery(q as Record<string, unknown>)}`, 'auditoria-facturitas.csv'),
};

export const publicApi = {
  obtenerPresupuesto: (token: string) =>
    apiFetch<PresupuestoPublico>(`/api/public/presupuestos/${encodeURIComponent(token)}`, {
      skipAuthRedirect: true,
      omitAuthHeader: true,
    }),
  responderPresupuesto: (token: string, body: { accion: 'ACEPTAR' | 'RECHAZAR'; comentario?: string }) =>
    apiFetch<PresupuestoPublico>(`/api/public/presupuestos/${encodeURIComponent(token)}/responder`, {
      method: 'POST',
      body: JSON.stringify(body),
      skipAuthRedirect: true,
      omitAuthHeader: true,
    }),
  descargarPdfPresupuesto: (token: string, filename = 'presupuesto.pdf') =>
    apiDownloadBlob(`/api/public/presupuestos/${encodeURIComponent(token)}/pdf`, filename, {
      skipAuthRedirect: true,
      omitAuthHeader: true,
    }),

  obtenerComprobante: (token: string) =>
    apiFetch<ComprobantePublico>(`/api/public/comprobantes/${encodeURIComponent(token)}`, {
      skipAuthRedirect: true,
      omitAuthHeader: true,
    }),
  descargarPdfComprobante: (token: string, filename = 'comprobante.pdf') =>
    apiDownloadBlob(`/api/public/comprobantes/${encodeURIComponent(token)}/pdf`, filename, {
      skipAuthRedirect: true,
      omitAuthHeader: true,
    }),
};

/** Helper reutilizable para buscar clientes por CUIT o razón social */
export function fetchClientsForExplorer(q: string, page: number, size: number) {
  const trimmed = q.trim();
  const isDigits = trimmed.length > 0 && /^[\d-]+$/.test(trimmed);
  return clientesApi.buscar({
    cuit: isDigits ? trimmed : undefined,
    razonSocial: !isDigits && trimmed ? trimmed : undefined,
    page,
    size,
  });
}

/** Adaptador directo para EntityExplorerModal<Cliente> */
export async function fetchClientsExplorerPage({
  query,
  page,
  size,
}: {
  query: string;
  page: number;
  size: number;
}) {
  const res = await fetchClientsForExplorer(query, page, size);
  return {
    items: res.contenido,
    totalPages: res.totalPaginas,
    totalElements: res.totalElementos,
  };
}
