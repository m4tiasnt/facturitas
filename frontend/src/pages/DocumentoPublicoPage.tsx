import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { motion } from 'motion/react';
import {
  AlertTriangle,
  ArrowRight,
  Building2,
  Calendar,
  CheckCircle2,
  Clock,
  Download,
  Landmark,
  Link2Off,
  Printer,
  ShieldCheck,
  XCircle,
} from 'lucide-react';
import { publicApi } from '../api/client';
import type { ComprobantePublico, PresupuestoPublico } from '../types';
import {
  formatARS,
  formatCuit,
  formatDateAR,
  formatDateTimeAR,
  formatNumber,
  formatPtoVta,
  tipoComprobanteLabel,
} from '../utils/format';
import { BrandLogo } from '../components/ui/BrandLogo';
import { CopyButton } from '../components/ui/CopyButton';
import {
  EstadoCobroPill,
  EstadoFacturaPill,
  EstadoPresupuestoPill,
  FiscalStamp,
} from '../components/ui/StatusPill';

interface DocumentoPublicoPageProps {
  kind: 'presupuesto' | 'comprobante';
}

export function DocumentoPublicoPage({ kind }: DocumentoPublicoPageProps) {
  const { token = '' } = useParams<{ token: string }>();

  const [loading, setLoading] = useState(true);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [presupuesto, setPresupuesto] = useState<PresupuestoPublico | null>(null);
  const [comprobante, setComprobante] = useState<ComprobantePublico | null>(null);

  const [downloadingPdf, setDownloadingPdf] = useState(false);
  const [pdfError, setPdfError] = useState<string | null>(null);

  // Estado de respuesta del cliente en presupuestos
  const [comentario, setComentario] = useState('');
  const [showCommentBox, setShowCommentBox] = useState(false);
  const [confirmReject, setConfirmReject] = useState(false);
  const [submittingResp, setSubmittingResp] = useState<'ACEPTAR' | 'RECHAZAR' | null>(null);
  const [respError, setRespError] = useState<string | null>(null);
  const [justResponded, setJustResponded] = useState(false);

  const load = useCallback(async () => {
    if (!token) {
      setErrorMsg('El enlace ingresado no es válido.');
      setLoading(false);
      return;
    }
    setLoading(true);
    setErrorMsg(null);
    setPresupuesto(null);
    setComprobante(null);
    setPdfError(null);
    setComentario('');
    setShowCommentBox(false);
    setConfirmReject(false);
    setRespError(null);
    setJustResponded(false);
    try {
      if (kind === 'presupuesto') {
        const data = await publicApi.obtenerPresupuesto(token);
        setPresupuesto(data);
        document.title = `Presupuesto ${data.numeroFormateado} · ${data.emisor.nombreFantasia}`;
      } else {
        const data = await publicApi.obtenerComprobante(token);
        setComprobante(data);
        document.title = `${tipoComprobanteLabel(data.tipoComprobante)} ${data.numeroComprobante} · ${data.emisor.nombreFantasia}`;
      }
    } catch (err) {
      setErrorMsg(
        err instanceof Error
          ? err.message
          : 'Este enlace no está disponible o fue revocado por el emisor.'
      );
      document.title = 'Documento no disponible · Facturitas';
    } finally {
      setLoading(false);
    }
  }, [kind, token]);

  useEffect(() => {
    load();
    return () => {
      document.title = 'Facturitas';
    };
  }, [load]);

  const handleDownloadPdf = async () => {
    if (!token) return;
    setDownloadingPdf(true);
    setPdfError(null);
    try {
      if (kind === 'presupuesto' && presupuesto) {
        await publicApi.descargarPdfPresupuesto(token, `presupuesto-${presupuesto.numeroFormateado}.pdf`);
      } else if (kind === 'comprobante' && comprobante) {
        await publicApi.descargarPdfComprobante(
          token,
          `${comprobante.tipoComprobanteCodigoCorto}-${comprobante.numeroComprobante}.pdf`
        );
      }
    } catch (err) {
      setPdfError(err instanceof Error ? err.message : 'No pudimos descargar el PDF. Intentá nuevamente.');
    } finally {
      setDownloadingPdf(false);
    }
  };

  const handleResponder = async (accion: 'ACEPTAR' | 'RECHAZAR') => {
    if (!token || submittingResp) return;
    setSubmittingResp(accion);
    setRespError(null);
    try {
      const updated = await publicApi.responderPresupuesto(token, {
        accion,
        comentario: comentario.trim() || undefined,
      });
      setPresupuesto(updated);
      setConfirmReject(false);
      setShowCommentBox(false);
      setJustResponded(true);
    } catch (err) {
      setRespError(
        err instanceof Error
          ? err.message
          : 'No pudimos registrar tu respuesta. Verificá si el presupuesto sigue vigente.'
      );
    } finally {
      setSubmittingResp(null);
    }
  };

  const emisorNombre = presupuesto?.emisor.nombreFantasia ?? comprobante?.emisor.nombreFantasia ?? 'Facturitas';

  return (
    <div className="min-h-screen bg-[#F5F6F3] text-[#111A17] selection:bg-[#EBF7F3] selection:text-[#0B5542]">
      {/* Barra superior editorial */}
      <header className="sticky top-0 z-20 border-b border-[#E2E6DF] bg-white/95 backdrop-blur-sm print:hidden">
        <div className="mx-auto flex h-16 max-w-[880px] items-center justify-between gap-4 px-4 sm:px-6">
          <div className="flex min-w-0 items-center gap-3">
            <BrandLogo variant="dark" size="sm" />
            {(presupuesto || comprobante) && (
              <>
                <span className="hidden h-4 w-px bg-[#E2E6DF] sm:inline-block" aria-hidden="true" />
                <span className="hidden truncate text-[13px] font-medium text-[#41514B] sm:inline">
                  {emisorNombre}
                </span>
              </>
            )}
          </div>

          {(presupuesto || comprobante) && (
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => window.print()}
                className="hidden h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] font-medium text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8] hover:text-[#111A17] sm:inline-flex"
              >
                <Printer className="h-3.5 w-3.5" />
                Imprimir
              </button>
              <button
                type="button"
                disabled={downloadingPdf}
                onClick={handleDownloadPdf}
                className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3.5 text-[13px] font-semibold text-white transition hover:bg-[#0B5542] disabled:opacity-60"
              >
                <Download className="h-3.5 w-3.5" />
                {downloadingPdf ? 'Generando PDF...' : 'Descargar PDF'}
              </button>
            </div>
          )}
        </div>
      </header>

      <main className="mx-auto max-w-[880px] px-4 py-7 sm:px-6 sm:py-10 print:max-w-none print:p-0">
        {pdfError && (
          <div className="mb-4 flex items-center gap-2 rounded-xl border border-[#FECACA] bg-[#FEF2F2] px-4 py-3 text-[13px] text-[#B91C1C] print:hidden">
            <AlertTriangle className="h-4 w-4 shrink-0" />
            <span>{pdfError}</span>
          </div>
        )}

        {loading ? (
          <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white p-6 sm:p-8">
            <div className="flex items-start justify-between gap-4">
              <div className="space-y-2.5">
                <div className="h-7 w-48 animate-pulse rounded-lg bg-[#EDF0EB]" />
                <div className="h-4 w-64 animate-pulse rounded bg-[#F2F4F0]" />
              </div>
              <div className="h-6 w-24 animate-pulse rounded-full bg-[#EDF0EB]" />
            </div>
            <div className="mt-8 grid gap-4 sm:grid-cols-2">
              <div className="h-24 animate-pulse rounded-xl bg-[#F5F6F3]" />
              <div className="h-24 animate-pulse rounded-xl bg-[#F5F6F3]" />
            </div>
            <div className="mt-8 space-y-3">
              <div className="h-10 animate-pulse rounded-lg bg-[#F5F6F3]" />
              <div className="h-10 animate-pulse rounded-lg bg-[#F9FAF8]" />
              <div className="h-10 animate-pulse rounded-lg bg-[#F9FAF8]" />
            </div>
          </div>
        ) : errorMsg ? (
          <motion.div
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
            className="mx-auto max-w-md rounded-2xl border border-[#E2E6DF] bg-white p-8 text-center"
          >
            <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-xl border border-[#E2E6DF] bg-[#F5F6F3] text-[#65766F]">
              <Link2Off className="h-5 w-5" />
            </div>
            <h1 className="mt-4 text-[18px] font-semibold tracking-[-0.02em] text-[#111A17]">
              Enlace no disponible
            </h1>
            <p className="mt-2 text-[13.5px] leading-relaxed text-[#65766F]">{errorMsg}</p>
            <p className="mt-4 text-[12.5px] text-[#65766F]">
              Si necesitás una copia actualizada del documento, pedile un nuevo enlace al emisor.
            </p>
          </motion.div>
        ) : presupuesto ? (
          <PresupuestoPublicoView
            data={presupuesto}
            comentario={comentario}
            onComentarioChange={setComentario}
            showCommentBox={showCommentBox}
            onToggleCommentBox={() => setShowCommentBox((v) => !v)}
            confirmReject={confirmReject}
            onConfirmRejectChange={setConfirmReject}
            submittingResp={submittingResp}
            respError={respError}
            justResponded={justResponded}
            onResponder={handleResponder}
          />
        ) : comprobante ? (
          <ComprobantePublicoView data={comprobante} />
        ) : null}

        {/* Pie discreto */}
        <footer className="mt-8 flex flex-wrap items-center justify-between gap-2 px-1 text-[12px] text-[#65766F] print:mt-6">
          <span>Documento compartido de forma segura mediante Facturitas</span>
          <span className="tabular">Moneda expresada en pesos argentinos (ARS) salvo indicación contraria</span>
        </footer>
      </main>
    </div>
  );
}

interface PresupuestoPublicoViewProps {
  data: PresupuestoPublico;
  comentario: string;
  onComentarioChange: (v: string) => void;
  showCommentBox: boolean;
  onToggleCommentBox: () => void;
  confirmReject: boolean;
  onConfirmRejectChange: (v: boolean) => void;
  submittingResp: 'ACEPTAR' | 'RECHAZAR' | null;
  respError: string | null;
  justResponded: boolean;
  onResponder: (accion: 'ACEPTAR' | 'RECHAZAR') => void;
}

function PresupuestoPublicoView({
  data,
  comentario,
  onComentarioChange,
  showCommentBox,
  onToggleCommentBox,
  confirmReject,
  onConfirmRejectChange,
  submittingResp,
  respError,
  justResponded,
  onResponder,
}: PresupuestoPublicoViewProps) {
  const hasBonif = data.detalles.some((d) => d.porcentajeBonificacion > 0);
  const condicionLabel = data.condicionVenta === 'CUENTA_CORRIENTE' ? 'Cuenta corriente' : 'Contado';

  return (
    <motion.article
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
      className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white print:rounded-none print:border-0"
    >
      {/* Cabecera */}
      <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[#E2E6DF] px-6 py-6 sm:px-8">
        <div>
          <div className="flex flex-wrap items-center gap-2.5">
            <FiscalStamp code="PRE" />
            <h1 className="text-[22px] font-semibold tracking-[-0.025em] text-[#111A17] tabular sm:text-[24px]">
              Presupuesto {data.numeroFormateado}
            </h1>
            <EstadoPresupuestoPill estado={data.estado} />
          </div>
          <p className="mt-1.5 text-[13px] text-[#65766F]">
            Cotización comercial no válida como factura · Condición: {condicionLabel}
          </p>
        </div>

        <div className="flex flex-wrap gap-6 text-[13px]">
          <div>
            <div className="text-[11.5px] font-medium text-[#65766F]">Fecha de emisión</div>
            <div className="mt-0.5 flex items-center gap-1.5 font-medium text-[#111A17] tabular">
              <Calendar className="h-3.5 w-3.5 text-[#65766F]" />
              {formatDateAR(data.fechaEmision)}
            </div>
          </div>
          {data.fechaValidez && (
            <div>
              <div className="text-[11.5px] font-medium text-[#65766F]">Válido hasta</div>
              <div
                className={`mt-0.5 flex items-center gap-1.5 font-medium tabular ${
                  data.vencido && (data.estado === 'BORRADOR' || data.estado === 'ENVIADO')
                    ? 'text-[#B45309]'
                    : 'text-[#111A17]'
                }`}
              >
                <Clock className="h-3.5 w-3.5 opacity-75" />
                {formatDateAR(data.fechaValidez)}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Estado de decisión / confirmación interactiva */}
      {data.puedeResponder && (
        <section className="border-b border-[#B5DFD2] bg-[#EBF7F3]/70 px-6 py-5 sm:px-8 print:hidden">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <h2 className="text-[14.5px] font-semibold text-[#111A17]">
                ¿Confirmás este presupuesto?
              </h2>
              <p className="mt-0.5 text-[13px] text-[#41514B]">
                Tu respuesta se registra de inmediato para que {data.emisor.nombreFantasia} pueda avanzar.
              </p>
            </div>

            {!confirmReject ? (
              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  disabled={submittingResp !== null}
                  onClick={() => onResponder('ACEPTAR')}
                  className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white transition hover:bg-[#0B5542] disabled:opacity-60"
                >
                  <CheckCircle2 className="h-4 w-4" />
                  {submittingResp === 'ACEPTAR' ? 'Confirmando...' : 'Aprobar presupuesto'}
                </button>
                <button
                  type="button"
                  disabled={submittingResp !== null}
                  onClick={() => onConfirmRejectChange(true)}
                  className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#C5CCC0] bg-white px-3.5 text-[13px] font-medium text-[#41514B] transition hover:border-[#FECACA] hover:bg-[#FEF2F2] hover:text-[#B91C1C] disabled:opacity-60"
                >
                  <XCircle className="h-4 w-4" />
                  Rechazar
                </button>
              </div>
            ) : (
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-[12.5px] font-medium text-[#B91C1C]">¿Confirmás el rechazo?</span>
                <button
                  type="button"
                  disabled={submittingResp !== null}
                  onClick={() => onResponder('RECHAZAR')}
                  className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#B91C1C] px-3.5 text-[13px] font-semibold text-white transition hover:bg-[#991B1B] disabled:opacity-60"
                >
                  {submittingResp === 'RECHAZAR' ? 'Enviando...' : 'Sí, rechazar'}
                </button>
                <button
                  type="button"
                  disabled={submittingResp !== null}
                  onClick={() => onConfirmRejectChange(false)}
                  className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-3 text-[13px] font-medium text-[#41514B] hover:bg-[#F9FAF8]"
                >
                  Cancelar
                </button>
              </div>
            )}
          </div>

          <div className="mt-3">
            {!showCommentBox && !confirmReject ? (
              <button
                type="button"
                onClick={onToggleCommentBox}
                className="text-[12.5px] font-medium text-[#0B5542] underline-offset-2 hover:underline"
              >
                Agregar una aclaración o comentario antes de responder
              </button>
            ) : (
              <div className="mt-2">
                <label htmlFor="pub-comentario" className="mb-1 block text-[12px] font-medium text-[#41514B]">
                  Comentario para el emisor (opcional)
                </label>
                <textarea
                  id="pub-comentario"
                  rows={2}
                  maxLength={500}
                  value={comentario}
                  onChange={(e) => onComentarioChange(e.target.value)}
                  placeholder="Ej.: Conforme, coordinamos entrega para el martes por la mañana."
                  className="w-full rounded-lg border border-[#B5DFD2] bg-white px-3 py-2 text-[13px] text-[#111A17] placeholder:text-[#65766F] focus:border-[#0F6B54] focus:outline-none"
                />
                <div className="mt-1 text-right text-[11px] text-[#65766F] tabular">
                  {comentario.length}/500
                </div>
              </div>
            )}
          </div>

          {respError && (
            <div className="mt-3 rounded-lg border border-[#FECACA] bg-[#FEF2F2] px-3 py-2 text-[12.5px] text-[#B91C1C]">
              {respError}
            </div>
          )}
        </section>
      )}

      {data.estado === 'ACEPTADO' && (
        <motion.section
          initial={justResponded ? { opacity: 0.4, scale: 0.99 } : false}
          animate={{ opacity: 1, scale: 1 }}
          className="border-b border-[#A7F3D0] bg-[#ECFDF5] px-6 py-4 sm:px-8"
        >
          <div className="flex items-start gap-2.5 text-[#047857]">
            <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
            <div className="text-[13.5px]">
              <div className="font-semibold">
                Presupuesto aprobado
                {data.fechaRespuestaCliente ? ` el ${formatDateTimeAR(data.fechaRespuestaCliente)}` : ''}
              </div>
              {data.comentarioCliente && (
                <p className="mt-1 text-[13px] text-[#065F46]">“{data.comentarioCliente}”</p>
              )}
            </div>
          </div>
        </motion.section>
      )}

      {data.estado === 'RECHAZADO' && (
        <section className="border-b border-[#FECACA] bg-[#FEF2F2] px-6 py-4 sm:px-8">
          <div className="flex items-start gap-2.5 text-[#B91C1C]">
            <XCircle className="mt-0.5 h-4 w-4 shrink-0" />
            <div className="text-[13.5px]">
              <div className="font-semibold">
                Presupuesto rechazado
                {data.fechaRespuestaCliente ? ` el ${formatDateTimeAR(data.fechaRespuestaCliente)}` : ''}
              </div>
              {data.comentarioCliente && (
                <p className="mt-1 text-[13px] text-[#991B1B]">“{data.comentarioCliente}”</p>
              )}
            </div>
          </div>
        </section>
      )}

      {data.estado === 'FACTURADO' && (
        <section className="flex flex-wrap items-center justify-between gap-3 border-b border-[#B5DFD2] bg-[#EBF7F3]/75 px-6 py-4 sm:px-8">
          <div className="flex items-center gap-2.5 text-[13.5px] font-medium text-[#0B5542]">
            <CheckCircle2 className="h-4 w-4 shrink-0 text-[#0F6B54]" />
            Este presupuesto ya fue convertido en comprobante fiscal.
          </div>
          {data.facturaGeneradaTokenPublico && (
            <Link
              to={`/c/${data.facturaGeneradaTokenPublico}`}
              className="inline-flex items-center gap-1.5 rounded-lg bg-[#0F6B54] px-3 py-1.5 text-[12.5px] font-semibold text-white transition hover:bg-[#0B5542] print:hidden"
            >
              Ver comprobante emitido
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          )}
        </section>
      )}

      {data.vencido && (data.estado === 'BORRADOR' || data.estado === 'ENVIADO' || data.estado === 'VENCIDO') && (
        <section className="border-b border-[#FDE68A] bg-[#FFFBEB] px-6 py-3.5 text-[13px] text-[#B45309] sm:px-8">
          <div className="flex items-center gap-2">
            <AlertTriangle className="h-4 w-4 shrink-0" />
            <span>
              Este presupuesto venció el <strong className="tabular">{formatDateAR(data.fechaValidez)}</strong>.
              Consultá con el emisor para actualizar precios y vigencia.
            </span>
          </div>
        </section>
      )}

      {/* Emisor y Cliente */}
      <div className="grid divide-y divide-[#E2E6DF] border-b border-[#E2E6DF] bg-[#F9FAF8] sm:grid-cols-2 sm:divide-x sm:divide-y-0">
        <div className="px-6 py-5 sm:px-8">
          <div className="flex items-center gap-1.5 text-[12px] font-semibold text-[#65766F]">
            <Building2 className="h-3.5 w-3.5" />
            Emitido por
          </div>
          <div className="mt-1.5 text-[14.5px] font-semibold text-[#111A17]">{data.emisor.razonSocial}</div>
          {data.emisor.nombreFantasia && data.emisor.nombreFantasia !== data.emisor.razonSocial && (
            <div className="text-[13px] text-[#41514B]">{data.emisor.nombreFantasia}</div>
          )}
          <div className="mt-1.5 space-y-0.5 text-[12.5px] text-[#65766F]">
            <div className="tabular">CUIT {formatCuit(data.emisor.cuit)} · {data.emisor.condicionIva}</div>
            {data.emisor.domicilioFiscal && <div>{data.emisor.domicilioFiscal}</div>}
          </div>
        </div>

        <div className="px-6 py-5 sm:px-8">
          <div className="text-[12px] font-semibold text-[#65766F]">Destinatario</div>
          <div className="mt-1.5 text-[14.5px] font-semibold text-[#111A17]">{data.cliente.denominacion}</div>
          <div className="mt-1.5 space-y-0.5 text-[12.5px] text-[#65766F]">
            {data.cliente.cuitCuil && <div className="tabular">CUIT / CUIL {formatCuit(data.cliente.cuitCuil)}</div>}
            {data.cliente.condicionIva && <div>{data.cliente.condicionIva}</div>}
          </div>
        </div>
      </div>

      {/* Tabla de ítems */}
      <div className="px-6 py-6 sm:px-8">
        <div className="table-scroll-container">
          <table className="w-full min-w-[520px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] text-[11.5px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="pb-2.5 pr-3">Descripción</th>
                <th className="pb-2.5 px-3 text-right">Cant.</th>
                <th className="pb-2.5 px-3 text-right">Precio unit.</th>
                {hasBonif && <th className="pb-2.5 px-3 text-right">Bonif.</th>}
                <th className="pb-2.5 pl-3 text-right">Subtotal</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70 text-[13.5px]">
              {data.detalles.map((item, idx) => (
                <tr key={idx}>
                  <td className="py-3.5 pr-3 font-medium text-[#111A17]">{item.descripcion}</td>
                  <td className="whitespace-nowrap py-3.5 px-3 text-right text-[#41514B] tabular">
                    {formatNumber(item.cantidad)}
                  </td>
                  <td className="whitespace-nowrap py-3.5 px-3 text-right font-medium text-[#41514B] tabular">
                    {formatARS(item.precioUnitario, data.tipoMonedaSimbolo)}
                  </td>
                  {hasBonif && (
                    <td className="whitespace-nowrap py-3.5 px-3 text-right text-[#65766F] tabular">
                      {item.porcentajeBonificacion > 0 ? `${formatNumber(item.porcentajeBonificacion)}%` : '—'}
                    </td>
                  )}
                  <td className="whitespace-nowrap py-3.5 pl-3 text-right font-semibold text-[#111A17] tabular">
                    {formatARS(item.importeSubtotal, data.tipoMonedaSimbolo)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Resumen total */}
        <div className="mt-6 flex flex-col items-end border-t border-[#E2E6DF] pt-5">
          <div className="flex w-full max-w-[300px] items-baseline justify-between gap-4">
            <span className="text-[13.5px] font-medium text-[#41514B]">Total presupuestado</span>
            <span className="text-[22px] font-semibold tracking-[-0.02em] text-[#111A17] tabular">
              {formatARS(data.importeTotal, data.tipoMonedaSimbolo)}
            </span>
          </div>
        </div>

        {data.observaciones && (
          <div className="mt-6 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] px-4 py-3.5 text-[13px] text-[#41514B]">
            <div className="text-[11.5px] font-semibold text-[#65766F]">Observaciones</div>
            <p className="mt-1 whitespace-pre-line leading-relaxed">{data.observaciones}</p>
          </div>
        )}
      </div>

      {/* Datos de transferencia si existen */}
      {data.emisor.aliasCbu && data.estado !== 'RECHAZADO' && (
        <div className="border-t border-[#E2E6DF] bg-[#F9FAF8] px-6 py-4 sm:px-8">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <Landmark className="h-4 w-4 text-[#0F6B54]" />
              <div>
                <div className="text-[12px] font-semibold text-[#41514B]">Datos para transferencia bancaria</div>
                <div className="mt-0.5 flex flex-wrap items-center gap-2 text-[13px]">
                  <span className="mono-code font-medium text-[#111A17]">{data.emisor.aliasCbu}</span>
                  {data.emisor.titularCuenta && (
                    <span className="text-[#65766F]">· Titular: {data.emisor.titularCuenta}</span>
                  )}
                </div>
              </div>
            </div>
            <CopyButton
              value={data.emisor.aliasCbu}
              label="Copiar alias / CBU"
              className="border border-[#E2E6DF] bg-white px-2.5 py-1.5 text-[12px] print:hidden"
            />
          </div>
        </div>
      )}
    </motion.article>
  );
}

function ComprobantePublicoView({ data }: { data: ComprobantePublico }) {
  const hasBonif = data.detalles.some((d) => d.porcentajeBonificacion > 0);
  const condicionLabel = data.condicionVenta === 'CUENTA_CORRIENTE' ? 'Cuenta corriente' : 'Contado';
  const showTransferCard = Boolean(data.emisor.aliasCbu) && data.importeSaldo > 0;

  return (
    <motion.article
      initial={{ opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
      className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white print:rounded-none print:border-0"
    >
      {/* Aviso honesto de entorno no productivo */}
      {data.modoArca && data.modoArca !== 'PRODUCCION' && (
        <div className="border-b border-[#FDE68A] bg-[#FFFBEB] px-6 py-2.5 text-[12.5px] font-medium text-[#B45309] sm:px-8">
          {data.modoArca === 'SIMULACION'
            ? 'Entorno de demostración · Comprobante simulado sin validez fiscal real ante ARCA.'
            : 'Entorno de homologación ARCA · Comprobante de prueba.'}
        </div>
      )}

      {/* Cabecera */}
      <div className="flex flex-wrap items-start justify-between gap-4 border-b border-[#E2E6DF] px-6 py-6 sm:px-8">
        <div>
          <div className="flex flex-wrap items-center gap-2.5">
            <FiscalStamp code={data.tipoComprobanteCodigoCorto} tipo={data.tipoComprobante} />
            <h1 className="text-[22px] font-semibold tracking-[-0.025em] text-[#111A17] tabular sm:text-[24px]">
              {data.numeroComprobante}
            </h1>
            <EstadoFacturaPill estado="AUTORIZADA" />
            <EstadoCobroPill estado={data.estadoCobro} />
          </div>
          <p className="mt-1.5 text-[13px] text-[#65766F]">
            {tipoComprobanteLabel(data.tipoComprobante)}
            {data.emisor.puntoVentaNumero != null && (
              <>
                {' · '}PdV <span className="mono-code text-[12px]">{formatPtoVta(data.emisor.puntoVentaNumero)}</span>
                {data.emisor.puntoVentaDescripcion ? ` (${data.emisor.puntoVentaDescripcion})` : ''}
              </>
            )}
            {' · '}Condición: {condicionLabel}
          </p>
          {data.comprobanteAsociadoNumero && (
            <p className="mt-1 text-[12.5px] font-medium text-[#B45309] tabular">
              Comprobante asociado: {data.comprobanteAsociadoNumero}
            </p>
          )}
        </div>

        <div className="flex flex-wrap gap-6 text-[13px]">
          <div>
            <div className="text-[11.5px] font-medium text-[#65766F]">Fecha de emisión</div>
            <div className="mt-0.5 flex items-center gap-1.5 font-medium text-[#111A17] tabular">
              <Calendar className="h-3.5 w-3.5 text-[#65766F]" />
              {formatDateAR(data.fechaEmision)}
            </div>
          </div>
          {data.fechaVencimientoPago && (
            <div>
              <div className="text-[11.5px] font-medium text-[#65766F]">Vencimiento de pago</div>
              <div className="mt-0.5 flex items-center gap-1.5 font-medium text-[#111A17] tabular">
                <Clock className="h-3.5 w-3.5 text-[#65766F]" />
                {formatDateAR(data.fechaVencimientoPago)}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Banda CAE */}
      {data.cae && (
        <div className="flex flex-wrap items-center justify-between gap-4 border-b border-[#B5DFD2] bg-[#EBF7F3]/75 px-6 py-4 sm:px-8">
          <div className="flex items-center gap-3">
            <ShieldCheck className="h-5 w-5 shrink-0 text-[#0F6B54]" />
            <div>
              <div className="text-[11.5px] font-semibold uppercase tracking-wider text-[#0B5542]">
                Código de autorización electrónico (CAE)
              </div>
              <div className="mt-0.5 flex items-center gap-2">
                <span className="mono-code text-[15px] font-medium text-[#111A17]">{data.cae}</span>
                <CopyButton value={data.cae} label="Copiar" className="print:hidden" />
              </div>
            </div>
          </div>
          {data.caeFechaVencimiento && (
            <div className="text-left sm:text-right">
              <div className="text-[11.5px] text-[#41514B]">Vencimiento CAE</div>
              <div className="text-[13.5px] font-semibold text-[#111A17] tabular">
                {formatDateAR(data.caeFechaVencimiento)}
              </div>
            </div>
          )}
        </div>
      )}

      {/* Emisor y Cliente */}
      <div className="grid divide-y divide-[#E2E6DF] border-b border-[#E2E6DF] bg-[#F9FAF8] sm:grid-cols-2 sm:divide-x sm:divide-y-0">
        <div className="px-6 py-5 sm:px-8">
          <div className="flex items-center gap-1.5 text-[12px] font-semibold text-[#65766F]">
            <Building2 className="h-3.5 w-3.5" />
            Emisor
          </div>
          <div className="mt-1.5 text-[14.5px] font-semibold text-[#111A17]">{data.emisor.razonSocial}</div>
          {data.emisor.nombreFantasia && data.emisor.nombreFantasia !== data.emisor.razonSocial && (
            <div className="text-[13px] text-[#41514B]">{data.emisor.nombreFantasia}</div>
          )}
          <div className="mt-1.5 space-y-0.5 text-[12.5px] text-[#65766F]">
            <div className="tabular">CUIT {formatCuit(data.emisor.cuit)} · {data.emisor.condicionIva}</div>
            {data.emisor.domicilioFiscal && <div>{data.emisor.domicilioFiscal}</div>}
            {(data.emisor.ingresosBrutos || data.emisor.inicioActividades) && (
              <div className="tabular">
                {data.emisor.ingresosBrutos ? `IIBB: ${data.emisor.ingresosBrutos}` : ''}
                {data.emisor.ingresosBrutos && data.emisor.inicioActividades ? ' · ' : ''}
                {data.emisor.inicioActividades ? `Inicio act.: ${data.emisor.inicioActividades}` : ''}
              </div>
            )}
          </div>
        </div>

        <div className="px-6 py-5 sm:px-8">
          <div className="text-[12px] font-semibold text-[#65766F]">Receptor</div>
          <div className="mt-1.5 text-[14.5px] font-semibold text-[#111A17]">{data.cliente.denominacion}</div>
          <div className="mt-1.5 space-y-0.5 text-[12.5px] text-[#65766F]">
            {data.cliente.cuitCuil && <div className="tabular">CUIT / CUIL {formatCuit(data.cliente.cuitCuil)}</div>}
            {data.cliente.condicionIva && <div>{data.cliente.condicionIva}</div>}
          </div>
        </div>
      </div>

      {/* Tabla de ítems */}
      <div className="px-6 py-6 sm:px-8">
        <div className="table-scroll-container">
          <table className="w-full min-w-[540px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] text-[11.5px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="pb-2.5 pr-3">Descripción</th>
                <th className="pb-2.5 px-3 text-right">Cant.</th>
                <th className="pb-2.5 px-3 text-right">Precio unit.</th>
                {hasBonif && <th className="pb-2.5 px-3 text-right">Bonif.</th>}
                {data.discriminaIva && <th className="pb-2.5 px-3 text-right">IVA</th>}
                <th className="pb-2.5 pl-3 text-right">Subtotal</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70 text-[13.5px]">
              {data.detalles.map((item, idx) => (
                <tr key={idx}>
                  <td className="py-3.5 pr-3 font-medium text-[#111A17]">{item.descripcion}</td>
                  <td className="whitespace-nowrap py-3.5 px-3 text-right text-[#41514B] tabular">
                    {formatNumber(item.cantidad)}
                  </td>
                  <td className="whitespace-nowrap py-3.5 px-3 text-right font-medium text-[#41514B] tabular">
                    {formatARS(item.precioUnitario, data.tipoMonedaSimbolo)}
                  </td>
                  {hasBonif && (
                    <td className="whitespace-nowrap py-3.5 px-3 text-right text-[#65766F] tabular">
                      {item.porcentajeBonificacion > 0 ? `${formatNumber(item.porcentajeBonificacion)}%` : '—'}
                    </td>
                  )}
                  {data.discriminaIva && (
                    <td className="whitespace-nowrap py-3.5 px-3 text-right text-[#65766F] tabular">
                      {formatNumber(item.alicuotaIva)}%
                    </td>
                  )}
                  <td className="whitespace-nowrap py-3.5 pl-3 text-right font-semibold text-[#111A17] tabular">
                    {formatARS(item.importeSubtotal, data.tipoMonedaSimbolo)}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>

        {/* Totales */}
        <div className="mt-6 flex flex-col items-end border-t border-[#E2E6DF] pt-5">
          <div className="w-full max-w-[320px] space-y-2 text-[13.5px]">
            {data.discriminaIva && (
              <>
                <div className="flex items-center justify-between text-[#41514B]">
                  <span>Importe neto gravado</span>
                  <span className="font-medium tabular">{formatARS(data.importeNeto, data.tipoMonedaSimbolo)}</span>
                </div>
                <div className="flex items-center justify-between text-[#41514B]">
                  <span>IVA discriminado</span>
                  <span className="font-medium tabular">{formatARS(data.importeIva, data.tipoMonedaSimbolo)}</span>
                </div>
              </>
            )}
            <div className="flex items-baseline justify-between border-t border-[#E2E6DF] pt-2.5">
              <span className="font-semibold text-[#111A17]">Total</span>
              <span className="text-[22px] font-semibold tracking-[-0.02em] text-[#111A17] tabular">
                {formatARS(data.importeTotal, data.tipoMonedaSimbolo)}
              </span>
            </div>
            {data.importeSaldo > 0 && (
              <div className="space-y-1 border-t border-dashed border-[#E2E6DF] pt-2 text-[12.5px]">
                {data.importeCobrado > 0 && (
                  <div className="flex items-center justify-between text-[#047857]">
                    <span>Pagado a cuenta</span>
                    <span className="font-medium tabular">{formatARS(data.importeCobrado, data.tipoMonedaSimbolo)}</span>
                  </div>
                )}
                <div className="flex items-center justify-between font-semibold text-[#B45309]">
                  <span>Saldo pendiente</span>
                  <span className="tabular">{formatARS(data.importeSaldo, data.tipoMonedaSimbolo)}</span>
                </div>
              </div>
            )}
          </div>
        </div>

        {data.observaciones && (
          <div className="mt-6 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] px-4 py-3.5 text-[13px] text-[#41514B]">
            <div className="text-[11.5px] font-semibold text-[#65766F]">Observaciones</div>
            <p className="mt-1 whitespace-pre-line leading-relaxed">{data.observaciones}</p>
          </div>
        )}
      </div>

      {/* Datos de transferencia si hay saldo pendiente */}
      {showTransferCard && (
        <div className="border-t border-[#FDE68A] bg-[#FFFBEB]/80 px-6 py-4 sm:px-8">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex items-center gap-2.5">
              <Landmark className="h-4 w-4 text-[#B45309]" />
              <div>
                <div className="text-[12px] font-semibold text-[#B45309] tabular">
                  Datos para abonar saldo pendiente ({formatARS(data.importeSaldo, data.tipoMonedaSimbolo)})
                </div>
                <div className="mt-0.5 flex flex-wrap items-center gap-2 text-[13px]">
                  <span className="mono-code font-medium text-[#111A17]">{data.emisor.aliasCbu}</span>
                  {data.emisor.titularCuenta && (
                    <span className="text-[#41514B]">· Titular: {data.emisor.titularCuenta}</span>
                  )}
                </div>
              </div>
            </div>
            <CopyButton
              value={data.emisor.aliasCbu!}
              label="Copiar alias / CBU"
              className="border border-[#FDE68A] bg-white px-2.5 py-1.5 text-[12px] text-[#B45309] hover:bg-[#FEF3C7] print:hidden"
            />
          </div>
        </div>
      )}

      {data.estadoCobro === 'COBRADA' && (
        <div className="border-t border-[#A7F3D0] bg-[#ECFDF5] px-6 py-3.5 text-[13px] font-medium text-[#047857] sm:px-8">
          <div className="flex items-center gap-2">
            <CheckCircle2 className="h-4 w-4 shrink-0" />
            Comprobante cancelado en su totalidad.
          </div>
        </div>
      )}
    </motion.article>
  );
}
