import { useEffect, useRef, useState } from 'react';
import { Check, Copy, ExternalLink, Link2, MessageCircle, RefreshCw, ShieldOff } from 'lucide-react';
import { Modal } from './Modal';
import type { EnlacePublico } from '../../types';

interface SharePublicLinkModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle: string;
  canManage: boolean;
  existingToken?: string | null;
  routePrefix: '/p/' | '/c/';
  onEnsureLink: (regenerar: boolean) => Promise<EnlacePublico>;
  onRevokeLink: () => Promise<void>;
  onShareWhatsapp?: (fullUrl: string) => void;
}

export function SharePublicLinkModal({
  open,
  onClose,
  title,
  subtitle,
  canManage,
  existingToken,
  routePrefix,
  onEnsureLink,
  onRevokeLink,
  onShareWhatsapp,
}: SharePublicLinkModalProps) {
  const [token, setToken] = useState<string | null>(existingToken ?? null);
  const [loading, setLoading] = useState(false);
  const [busyAction, setBusyAction] = useState<'regen' | 'revoke' | null>(null);
  const [confirmRevoke, setConfirmRevoke] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copied, setCopied] = useState(false);
  const onEnsureLinkRef = useRef(onEnsureLink);
  onEnsureLinkRef.current = onEnsureLink;
  const copyTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => {
    return () => {
      if (copyTimerRef.current) clearTimeout(copyTimerRef.current);
    };
  }, []);

  useEffect(() => {
    if (!open) return;
    setError(null);
    setCopied(false);
    setConfirmRevoke(false);

    if (existingToken) {
      setToken(existingToken);
      return;
    }

    if (!canManage) {
      setToken(null);
      return;
    }

    let cancelled = false;
    setLoading(true);
    onEnsureLinkRef.current(false)
      .then((res) => {
        if (!cancelled) setToken(res.tokenPublico);
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err instanceof Error ? err.message : 'No pudimos generar el enlace público.');
        }
      })
      .finally(() => {
        if (!cancelled) setLoading(false);
      });

    return () => {
      cancelled = true;
    };
  }, [open, existingToken, canManage]);

  const fullUrl = token ? `${window.location.origin}${routePrefix}${token}` : '';

  const handleCopy = async () => {
    if (!fullUrl) return;
    try {
      await navigator.clipboard.writeText(fullUrl);
    } catch {
      try {
        const ta = document.createElement('textarea');
        ta.value = fullUrl;
        ta.style.position = 'fixed';
        ta.style.opacity = '0';
        document.body.appendChild(ta);
        ta.select();
        document.execCommand('copy');
        ta.remove();
      } catch {
        return;
      }
    }
    setCopied(true);
    if (copyTimerRef.current) clearTimeout(copyTimerRef.current);
    copyTimerRef.current = setTimeout(() => setCopied(false), 1800);
  };

  const handleRegenerate = async () => {
    setBusyAction('regen');
    setError(null);
    try {
      const res = await onEnsureLink(true);
      setToken(res.tokenPublico);
      setCopied(false);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos regenerar el enlace.');
    } finally {
      setBusyAction(null);
    }
  };

  const handleRevoke = async () => {
    setBusyAction('revoke');
    setError(null);
    try {
      await onRevokeLink();
      setToken(null);
      onClose();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'No pudimos revocar el enlace.');
    } finally {
      setBusyAction(null);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      dismissible={busyAction === null}
      title={title}
      subtitle={subtitle}
      size="md"
      footer={
        <div className="flex w-full flex-wrap items-center justify-between gap-2">
          <div>
            {canManage && token && (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  disabled={busyAction !== null}
                  onClick={handleRegenerate}
                  title="Invalida el enlace anterior y crea uno nuevo"
                  className="inline-flex h-8 items-center gap-1.5 rounded-lg px-2.5 text-[12px] font-medium text-[#41514B] hover:bg-[#F5F6F3] disabled:opacity-50"
                >
                  <RefreshCw className={`h-3.5 w-3.5 ${busyAction === 'regen' ? 'animate-spin' : ''}`} />
                  Regenerar
                </button>
                {confirmRevoke ? (
                  <button
                    type="button"
                    disabled={busyAction !== null}
                    onClick={handleRevoke}
                    className="inline-flex h-8 items-center gap-1.5 rounded-lg bg-[#B91C1C] px-2.5 text-[12px] font-semibold text-white hover:bg-[#991B1B] disabled:opacity-50"
                  >
                    <ShieldOff className="h-3.5 w-3.5" />
                    {busyAction === 'revoke' ? 'Revocando...' : 'Confirmar revocación'}
                  </button>
                ) : (
                  <button
                    type="button"
                    disabled={busyAction !== null}
                    onClick={() => setConfirmRevoke(true)}
                    className="inline-flex h-8 items-center gap-1.5 rounded-lg px-2.5 text-[12px] font-medium text-[#B91C1C] hover:bg-[#FEF2F2] disabled:opacity-50"
                  >
                    <ShieldOff className="h-3.5 w-3.5" />
                    Revocar enlace
                  </button>
                )}
              </div>
            )}
          </div>
          <button
            type="button"
            disabled={busyAction !== null}
            onClick={onClose}
            className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B] hover:bg-[#F5F6F3] disabled:opacity-50"
          >
            Cerrar
          </button>
        </div>
      }
    >
      <div className="space-y-4">
        {loading ? (
          <div className="space-y-2.5">
            <div className="h-10 animate-pulse rounded-lg bg-[#F0F2EE]" />
            <div className="h-4 w-2/3 animate-pulse rounded bg-[#F5F6F3]" />
          </div>
        ) : error ? (
          <div className="rounded-xl border border-[#FECACA] bg-[#FEF2F2] px-4 py-3 text-[13px] text-[#B91C1C]">
            {error}
          </div>
        ) : !token ? (
          <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] px-4 py-4 text-[13px] text-[#65766F]">
            Este documento todavía no tiene un enlace público activo.
          </div>
        ) : (
          <>
            <div>
              <label className="mb-1.5 flex items-center gap-1.5 text-[12px] font-medium text-[#41514B]">
                <Link2 className="h-3.5 w-3.5 text-[#0F6B54]" />
                Enlace público activo (sin inicio de sesión)
              </label>
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  readOnly
                  value={fullUrl}
                  onFocus={(e) => e.currentTarget.select()}
                  className="mono-code h-10 w-full rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3 text-[12.5px] text-[#111A17] focus:border-[#0F6B54] focus:outline-none"
                />
                <button
                  type="button"
                  onClick={handleCopy}
                  className={`inline-flex h-10 shrink-0 items-center gap-1.5 rounded-lg px-3.5 text-[13px] font-semibold transition ${
                    copied
                      ? 'bg-[#ECFDF5] text-[#047857] ring-1 ring-[#A7F3D0]'
                      : 'bg-[#0F6B54] text-white hover:bg-[#0B5542]'
                  }`}
                >
                  {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
                  {copied ? 'Copiado' : 'Copiar'}
                </button>
              </div>
              <p className="mt-2 text-[12px] leading-relaxed text-[#65766F]">
                Quien reciba este enlace podrá consultar el documento y descargar el PDF sin iniciar sesión. Podés revocarlo o regenerarlo cuando quieras.
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2 pt-1">
              <a
                href={fullUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3.5 text-[13px] font-medium text-[#111A17] hover:bg-[#F5F6F3]"
              >
                <ExternalLink className="h-3.5 w-3.5 text-[#65766F]" />
                Abrir vista del cliente
              </a>
              {onShareWhatsapp && (
                <button
                  type="button"
                  onClick={() => onShareWhatsapp(fullUrl)}
                  className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3.5 text-[13px] font-semibold text-[#0B5542] hover:bg-[#daf0e8]"
                >
                  <MessageCircle className="h-3.5 w-3.5" />
                  Enviar enlace por WhatsApp
                </button>
              )}
            </div>
          </>
        )}
      </div>
    </Modal>
  );
}
