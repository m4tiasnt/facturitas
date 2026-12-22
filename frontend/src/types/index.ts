export type RolUsuario = 'ADMIN' | 'ENCARGADO' | 'FACTURADOR' | 'CONTADOR';

export type EstadoFactura = 'BORRADOR' | 'EN_PROCESO' | 'AUTORIZADA' | 'RECHAZADA' | 'ANULADA';

export type TipoComprobante =
  | 'FACTURA_A'
  | 'NOTA_DEBITO_A'
  | 'NOTA_CREDITO_A'
  | 'FACTURA_B'
  | 'NOTA_DEBITO_B'
  | 'NOTA_CREDITO_B'
  | 'FACTURA_C'
  | 'NOTA_DEBITO_C'
  | 'NOTA_CREDITO_C';

export type ConceptoFactura = 'PRODUCTOS' | 'SERVICIOS' | 'PRODUCTOS_Y_SERVICIOS';

export type CondicionVenta = 'CONTADO' | 'CUENTA_CORRIENTE';

export type EstadoCobro = 'NO_APLICA' | 'PENDIENTE' | 'PARCIAL' | 'COBRADA' | 'ACREDITADA';

export type MedioPago =
  | 'EFECTIVO'
  | 'TRANSFERENCIA'
  | 'TARJETA_DEBITO'
  | 'TARJETA_CREDITO'
  | 'MERCADOPAGO'
  | 'CHEQUE'
  | 'OTRO';

export type TipoArticulo = 'PRODUCTO' | 'SERVICIO';

export type TipoMovimientoStock = 'INGRESO' | 'EGRESO' | 'AJUSTE' | 'VENTA' | 'DEVOLUCION_NC';

export type EstadoPresupuesto = 'BORRADOR' | 'ENVIADO' | 'ACEPTADO' | 'FACTURADO' | 'VENCIDO' | 'RECHAZADO';

export interface RespuestaPaginada<T> {
  contenido: T[];
  paginaActual: number;
  tamanioPagina: number;
  totalElementos: number;
  totalPaginas: number;
}

export interface UsuarioPerfil {
  id: number;
  usuario: string;
  nombre: string;
  apellido: string;
  email: string | null;
  rol: RolUsuario;
  puntoVentaDefaultId: number | null;
  listaPrecioDefaultId: number | null;
}

export interface LoginResponse {
  token: string;
  usuario: UsuarioPerfil;
}

export interface ConfigSistema {
  modoArca: string;
  modoDemo: boolean;
  emisor: {
    nombreFantasia: string;
  };
}

export interface ConfiguracionEmisor {
  modoArca: string;
  nombreFantasia: string;
  razonSocial: string;
  cuit: string;
  condicionIva: string;
  ingresosBrutos: string | null;
  inicioActividades: string | null;
  domicilioFiscal: string | null;
  categoriaMonotributo: string | null;
  topeAnualMonotributo: number | null;
  aliasCbu: string | null;
  titularCuenta: string | null;
  puntoVentaDefaultId: number | null;
  listaPrecioDefaultId: number | null;
  fechaModificacion: string | null;
}

export interface ConfiguracionEmisorRequest {
  nombreFantasia: string;
  razonSocial: string;
  cuit: string;
  condicionIva: string;
  ingresosBrutos?: string | null;
  inicioActividades?: string | null;
  domicilioFiscal?: string | null;
  categoriaMonotributo?: string | null;
  topeAnualMonotributo?: number | null;
  aliasCbu?: string | null;
  titularCuenta?: string | null;
  puntoVentaDefaultId?: number | null;
  listaPrecioDefaultId?: number | null;
}

export interface CondicionIva {
  id: number;
  codigoAfip: number;
  denominacion: string;
}

export interface TipoMoneda {
  id: number;
  codigoAfip: number;
  denominacion: string;
  simbolo: string;
}

export interface ListaPrecio {
  id: number;
  codigo: string;
  denominacion: string;
  activo: boolean;
}

export interface Rubro {
  id: number;
  codigo: number;
  denominacion: string;
  activo: boolean;
}

export interface Marca {
  id: number;
  codigo: number;
  denominacion: string;
  activo: boolean;
}

export interface PuntoVenta {
  id: number;
  numero: number;
  descripcion: string;
  tipoEmision: string | null;
  domicilioComercial: string | null;
  activo: boolean;
  fechaBaja: string | null;
}

export interface PuntoVentaRequest {
  numero: number;
  descripcion: string;
  tipoEmision?: string | null;
  domicilioComercial?: string | null;
}

export interface Cliente {
  id: number;
  cuitCuil: string;
  denominacion: string;
  condicionIvaId: number | null;
  condicionIvaDenominacion: string | null;
  listaPrecioDefaultId: number | null;
  listaPrecioDefaultDenominacion: string | null;
}

export interface ClienteDetalle extends Cliente {
  saldoCuentaCorriente: number;
  activo: boolean;
  fechaBaja: string | null;
  contacto: {
    id?: number;
    email: string | null;
    telefono: string | null;
    celular: string | null;
  } | null;
  domicilio: {
    id?: number;
    nombreCalle: string | null;
    numeroCalle: string | null;
  } | null;
}

export interface ClienteRequest {
  cuitCuil: string;
  denominacion: string;
  condicionIvaId?: number | null;
  listaPrecioDefaultId?: number | null;
  contacto?: {
    email?: string | null;
    telefono?: string | null;
    celular?: string | null;
  } | null;
  domicilio?: {
    nombreCalle?: string | null;
    numeroCalle?: string | null;
  } | null;
}

export interface ListaPrecioArticulo {
  id: number;
  listaPrecioId: number;
  listaPrecio: string;
  precioVenta: number;
}

export interface ArticuloPrecio {
  id: number;
  codigo: string;
  denominacion: string;
  marca: string | null;
  precioVenta: number;
  listaPrecioArticuloId: number;
  listaPrecioId: number;
  listaPrecioDenominacion: string;
  tipo: TipoArticulo;
  controlaStock: boolean;
  stockActual: number;
  stockMinimo: number;
  unidadMedida: string;
  alicuotaIva: number;
}

export interface ArticuloDetalle {
  id: number;
  codigo: string;
  denominacion: string;
  rubroId: number | null;
  rubroDenominacion: string | null;
  marcaId: number | null;
  marcaDenominacion: string | null;
  tipo: TipoArticulo;
  controlaStock: boolean;
  stockActual: number;
  stockMinimo: number;
  stockBajo: boolean;
  unidadMedida: string;
  costo: number | null;
  alicuotaIva: number;
  activo: boolean;
  fechaBaja: string | null;
  precios: ListaPrecioArticulo[];
}

export interface ArticuloRequest {
  codigo: string;
  denominacion: string;
  rubroId?: number | null;
  marcaId?: number | null;
  tipo: TipoArticulo;
  controlaStock: boolean;
  stockActual?: number;
  stockMinimo?: number;
  unidadMedida?: string;
  costo?: number;
  alicuotaIva?: number;
  precios: { listaPrecioId: number; precioVenta: number }[];
}

export interface FacturaVentaListado {
  id: number;
  numero: number | null;
  numeroComprobante: string | null;
  fechaEmision: string | null;
  tipoComprobante: TipoComprobante;
  tipoComprobanteCodigoCorto: string;
  clienteDenominacion: string;
  clienteCuitCuil: string | null;
  condicionIva: string | null;
  puntoVentaNumero: number;
  puntoVentaDescripcion: string;
  importeTotal: number;
  importeSaldo: number;
  cantidadItems: number;
  estado: EstadoFactura;
  condicionVenta: CondicionVenta;
  estadoCobro: EstadoCobro;
  cae: string | null;
  comprobanteAsociadoId: number | null;
  comprobanteAsociadoNumero: string | null;
}

export interface FacturaVentaDetalle {
  id: number;
  articuloId: number;
  codigoArticulo: string;
  denominacionArticulo: string;
  listaPrecioArticuloId: number;
  listaPrecio: string;
  descripcion: string;
  cantidad: number;
  precioUnitario: number;
  porcentajeBonificacion: number;
  alicuotaIva: number;
  importeNeto: number;
  importeIva: number;
  importeSubtotal: number;
  controlaStock: boolean;
  articuloTipo?: TipoArticulo;
  stockActual: number | null;
  unidadMedida: string;
}

export interface FacturaVenta {
  id: number;
  numero: number | null;
  numeroComprobante: string | null;
  fechaEmision: string | null;
  tipoComprobante: TipoComprobante;
  tipoComprobanteCodigoCorto: string;
  tipoComprobanteLetra: string;
  tipoComprobanteCodigoAfip: number;
  concepto: ConceptoFactura;
  fechaServicioDesde: string | null;
  fechaServicioHasta: string | null;
  fechaVencimientoPago: string | null;
  condicionVenta: CondicionVenta;
  estadoCobro: EstadoCobro;
  comprobanteAsociadoId: number | null;
  comprobanteAsociadoNumero: string | null;
  presupuestoOrigenId: number | null;
  clienteId: number | null;
  clienteDenominacion: string;
  clienteCuitCuil: string | null;
  clienteEmail: string | null;
  clienteTelefono: string | null;
  condicionIvaId: number;
  condicionIva: string;
  puntoVentaId: number;
  puntoVentaNumero: number;
  puntoVentaDescripcion: string;
  tipoMonedaId: number;
  tipoMoneda: string;
  tipoMonedaSimbolo: string;
  importeNeto: number;
  importeIva: number;
  importeTotal: number;
  importeCobrado: number;
  importeSaldo: number;
  estado: EstadoFactura;
  cae: string | null;
  caeFechaVencimiento: string | null;
  resultadoAfip: string | null;
  motivoRechazo: string | null;
  observaciones: string | null;
  tokenPublico?: string | null;
  fechaAlta: string;
  fechaModificacion: string | null;
  fechaAnulacion: string | null;
  usuarioCargaNombre?: string | null;
  usuarioModificacionNombre?: string | null;
  detalles: FacturaVentaDetalle[];
}

export interface FacturaVentaDetalleRequest {
  articuloId: number;
  listaPrecioArticuloId: number;
  descripcion?: string;
  cantidad: number;
  porcentajeBonificacion?: number;
  alicuotaIva?: number;
}

export interface FacturaVentaRequest {
  clienteId: number | null;
  condicionIvaId: number;
  puntoVentaId: number;
  tipoMonedaId: number;
  tipoComprobante?: TipoComprobante;
  concepto?: ConceptoFactura;
  fechaServicioDesde?: string | null;
  fechaServicioHasta?: string | null;
  fechaVencimientoPago?: string | null;
  condicionVenta?: CondicionVenta;
  comprobanteAsociadoId?: number | null;
  observaciones?: string | null;
  detalles: FacturaVentaDetalleRequest[];
}

export interface ResultadoAutorizacion {
  id: number;
  numero: number | null;
  estado: EstadoFactura;
  cae: string | null;
  caeFechaVencimiento: string | null;
  fechaEmision: string | null;
  motivoRechazo: string | null;
  mensaje: string;
}

export interface DashboardResumen {
  totalFacturadoMesActual: number;
  totalCobradoMesActual: number;
  totalPendienteCobro: number;
  totalFacturadoTotal: number;
  facturadoUltimos12Meses: number;
  categoriaMonotributo: string | null;
  topeAnualMonotributo: number | null;
  condicionIvaEmisor: string | null;
  cantidadAutorizadas: number;
  cantidadBorradores: number;
  cantidadRechazadas: number;
  cantidadAnuladas: number;
  cantidadPendientesCobro: number;
  cantidadPresupuestosActivos: number;
  cantidadArticulosStockBajo: number;
  cantidadClientesActivos: number;
  cantidadArticulosActivos: number;
  facturacionMensual: {
    mes: string;
    totalFacturado: number;
    cantidadFacturas: number;
  }[];
  topClientes: {
    clienteId: number;
    denominacion: string;
    cuitCuil: string;
    totalFacturado: number;
    cantidadFacturas: number;
  }[];
  ultimasFacturas: FacturaVentaListado[];
}

export interface Presupuesto {
  id: number;
  numero: number;
  numeroFormateado: string;
  clienteId: number | null;
  clienteDenominacion: string;
  clienteCuitCuil: string | null;
  condicionIvaId: number;
  condicionIva: string;
  puntoVentaId: number;
  puntoVentaNumero: number;
  puntoVentaDescripcion: string;
  tipoMonedaId: number;
  tipoMonedaSimbolo: string;
  listaPrecioId: number | null;
  listaPrecioDenominacion: string | null;
  condicionVenta: CondicionVenta;
  fechaEmision: string;
  fechaValidez: string | null;
  importeTotal: number;
  estado: EstadoPresupuesto;
  observaciones: string | null;
  tokenPublico?: string | null;
  fechaRespuestaCliente?: string | null;
  comentarioCliente?: string | null;
  facturaGeneradaId: number | null;
  fechaAlta: string;
  detalles?: {
    id: number;
    articuloId: number;
    codigoArticulo: string;
    denominacionArticulo: string;
    listaPrecioArticuloId: number;
    descripcion: string;
    cantidad: number;
    precioUnitario: number;
    porcentajeBonificacion: number;
    alicuotaIva: number;
    importeSubtotal: number;
  }[] | null;
}

export interface PresupuestoRequest {
  clienteId: number | null;
  condicionIvaId: number;
  puntoVentaId: number;
  tipoMonedaId: number;
  listaPrecioId?: number | null;
  condicionVenta?: CondicionVenta;
  fechaValidez?: string | null;
  estado?: EstadoPresupuesto;
  observaciones?: string | null;
  detalles: FacturaVentaDetalleRequest[];
}

export interface Cobro {
  id: number;
  facturaVentaId: number;
  facturaNumero: string;
  clienteId: number | null;
  clienteDenominacion: string;
  clienteTelefono?: string | null;
  fecha: string;
  monto: number;
  facturaSaldoActual?: number;
  medioPago: MedioPago;
  referencia: string | null;
  observaciones: string | null;
  usuario: string | null;
}

export interface CobroRequest {
  facturaVentaId: number;
  monto: number;
  medioPago: MedioPago;
  referencia?: string | null;
  observaciones?: string | null;
}

export interface CuentaCorrienteCliente {
  clienteId: number | null;
  clienteDenominacion: string;
  clienteCuitCuil: string | null;
  clienteTelefono?: string | null;
  totalFacturado: number;
  totalCobrado: number;
  saldoPendiente: number;
  movimientos: {
    fecha: string;
    tipo: 'FACTURA' | 'NOTA_CREDITO' | 'NOTA_DEBITO' | 'COBRO' | string;
    referenciaId: number;
    comprobante: string;
    detalle: string;
    debe: number;
    haber: number;
    saldoAcumulado: number;
  }[];
}

export interface MovimientoStock {
  id: number;
  articuloId: number;
  articuloCodigo: string;
  articuloDenominacion: string;
  unidadMedida: string;
  tipo: TipoMovimientoStock;
  cantidad: number;
  stockAnterior: number;
  stockPosterior: number;
  facturaVentaId: number | null;
  facturaNumero: string | null;
  motivo: string | null;
  usuario: string | null;
  fecha: string;
}

export interface AjusteStockRequest {
  articuloId: number;
  tipo: 'INGRESO' | 'EGRESO' | 'AJUSTE';
  cantidad: number;
  motivo?: string;
}

export interface ActualizacionMasivaPreciosRequest {
  listaPrecioId: number;
  rubroId?: number | null;
  marcaId?: number | null;
  porcentaje: number;
  redondeoMultiplo?: number;
  aplicar: boolean;
}

export interface ActualizacionMasivaPreciosResponse {
  listaPrecioId: number;
  listaPrecioDenominacion: string;
  porcentajeAplicado: number;
  redondeoMultiplo: number;
  aplicado: boolean;
  cantidadArticulosAfectados: number;
  items: {
    listaPrecioArticuloId: number;
    articuloId: number;
    codigo: string;
    denominacion: string;
    precioAnterior: number;
    precioNuevo: number;
    diferencia: number;
  }[];
}

export interface Usuario {
  id: number;
  usuario: string;
  nombre: string;
  apellido: string;
  email: string | null;
  rol: RolUsuario;
  activo: boolean;
  puntoVentaDefaultId: number | null;
  listaPrecioDefaultId: number | null;
}

export interface UsuarioCreateRequest {
  usuario: string;
  clave: string;
  nombre: string;
  apellido: string;
  email?: string | null;
  rol: RolUsuario;
  activo?: boolean;
  puntoVentaDefaultId?: number | null;
  listaPrecioDefaultId?: number | null;
}

export interface UsuarioUpdateRequest {
  nombre: string;
  apellido: string;
  email?: string | null;
  rol: RolUsuario;
  activo: boolean;
  puntoVentaDefaultId?: number | null;
  listaPrecioDefaultId?: number | null;
}

export type SeveridadAuditoria = 'INFO' | 'IMPORTANTE' | 'CRITICO';

export interface AuditoriaEvento {
  id: number;
  fecha: string;
  usuarioId: number | null;
  usuarioNombre: string;
  usuarioRol: RolUsuario | string | null;
  modulo: string;
  accion: string;
  entidadTipo: string | null;
  entidadId: number | null;
  referencia: string | null;
  resumen: string;
  detalleJson: string | null;
  severidad: SeveridadAuditoria;
}

export type FrecuenciaAbono = 'MENSUAL' | 'BIMESTRAL' | 'TRIMESTRAL';

export interface AbonoMensual {
  id: number;
  nombre: string;
  clienteId: number;
  clienteDenominacion: string;
  clienteCuitCuil: string;
  condicionIvaId: number;
  condicionIva: string;
  puntoVentaId: number;
  puntoVentaNumero: number;
  puntoVentaDescripcion: string;
  tipoMonedaId: number;
  tipoMonedaSimbolo: string;
  listaPrecioId: number | null;
  listaPrecioDenominacion: string | null;
  condicionVenta: CondicionVenta;
  frecuencia: FrecuenciaAbono;
  diaEmision: number;
  activo: boolean;
  ultimoPeriodoGenerado: string | null;
  proximaFecha: string;
  pendientePeriodoActual: boolean;
  importeEstimado: number;
  observaciones: string | null;
  detalles: {
    id: number;
    articuloId: number;
    codigoArticulo: string;
    listaPrecioArticuloId: number;
    descripcion: string;
    cantidad: number;
    precioUnitario: number;
    porcentajeBonificacion: number;
    alicuotaIva: number;
    subtotalEstimado: number;
  }[];
}

export interface AbonoMensualRequest {
  nombre: string;
  clienteId: number;
  condicionIvaId: number;
  puntoVentaId: number;
  tipoMonedaId: number;
  listaPrecioId?: number | null;
  condicionVenta?: CondicionVenta;
  frecuencia?: FrecuenciaAbono;
  diaEmision?: number;
  proximaFecha?: string;
  observaciones?: string | null;
  detalles: FacturaVentaDetalleRequest[];
}

export interface LibroIvaVentas {
  anio: number;
  mes: number;
  periodoLabel: string;
  cantidadComprobantes: number;
  cantidadNotasCredito: number;
  netoGravado21: number;
  iva21: number;
  netoGravado105: number;
  iva105: number;
  netoGravado27: number;
  iva27: number;
  exentoNoGravado: number;
  totalIva: number;
  totalVentasNeto: number;
  filas: {
    facturaId: number;
    fechaEmision: string;
    tipoComprobanteCodigoCorto: string;
    codigoAfip: number;
    puntoVentaNumero: number;
    numero: number;
    numeroComprobante: string;
    clienteDenominacion: string;
    clienteCuitCuil: string | null;
    condicionIva: string;
    cae: string | null;
    esNotaCredito: boolean;
    netoGravado: number;
    exentoNoGravado: number;
    iva21: number;
    iva105: number;
    iva27: number;
    totalIva: number;
    importeTotal: number;
  }[];
}

export interface EnlacePublico {
  tokenPublico: string;
  rutaPublica: string;
}

export interface PresupuestoPublico {
  numeroFormateado: string;
  fechaEmision: string;
  fechaValidez: string | null;
  vencido: boolean;
  estado: EstadoPresupuesto;
  puedeResponder: boolean;
  fechaRespuestaCliente: string | null;
  comentarioCliente: string | null;
  condicionVenta: CondicionVenta;
  tipoMonedaSimbolo: string;
  importeTotal: number;
  observaciones: string | null;
  facturaGeneradaTokenPublico: string | null;
  emisor: {
    nombreFantasia: string;
    razonSocial: string;
    cuit: string;
    condicionIva: string;
    domicilioFiscal: string | null;
    aliasCbu: string | null;
    titularCuenta: string | null;
  };
  cliente: {
    denominacion: string;
    cuitCuil: string | null;
    condicionIva: string | null;
  };
  detalles: {
    descripcion: string;
    cantidad: number;
    precioUnitario: number;
    porcentajeBonificacion: number;
    importeSubtotal: number;
  }[];
}

export interface ComprobantePublico {
  tipoComprobante: TipoComprobante;
  tipoComprobanteCodigoCorto: string;
  tipoComprobanteLetra: string;
  numeroComprobante: string;
  fechaEmision: string;
  fechaVencimientoPago: string | null;
  condicionVenta: CondicionVenta;
  estadoCobro: EstadoCobro;
  cae: string | null;
  caeFechaVencimiento: string | null;
  modoArca: string;
  comprobanteAsociadoNumero: string | null;
  tipoMonedaSimbolo: string;
  discriminaIva: boolean;
  importeNeto: number;
  importeIva: number;
  importeTotal: number;
  importeCobrado: number;
  importeSaldo: number;
  observaciones: string | null;
  emisor: {
    nombreFantasia: string;
    razonSocial: string;
    cuit: string;
    condicionIva: string;
    ingresosBrutos: string | null;
    inicioActividades: string | null;
    domicilioFiscal: string | null;
    puntoVentaNumero: number | null;
    puntoVentaDescripcion: string | null;
    aliasCbu: string | null;
    titularCuenta: string | null;
  };
  cliente: {
    denominacion: string;
    cuitCuil: string | null;
    condicionIva: string | null;
  };
  detalles: {
    descripcion: string;
    cantidad: number;
    precioUnitario: number;
    porcentajeBonificacion: number;
    alicuotaIva: number;
    importeNeto: number;
    importeIva: number;
    importeSubtotal: number;
  }[];
}
