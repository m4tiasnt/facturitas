import React, { useEffect, useId } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'motion/react';
import { AlertTriangle, X } from 'lucide-react';
import { registerEscapeHandler } from '../../utils/overlayStack';

interface ModalProps {
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  size?: 'sm' | 'md' | 'lg' | 'xl';
  dismissible?: boolean;
  children: React.ReactNode;
  footer?: React.ReactNode;
}

const widthClasses = {
  sm: 'max-w-md',
  md: 'max-w-xl',
  lg: 'max-w-3xl',
  xl: 'max-w-5xl',
};

export function Modal({
  open,
  onClose,
  title,
  subtitle,
  size = 'md',
  dismissible = true,
  children,
  footer,
}: ModalProps) {
  const titleId = useId();

  useEffect(() => {
    if (!open) return;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const unregister = registerEscapeHandler(() => {
      if (dismissible) onClose();
    });
    return () => {
      document.body.style.overflow = prevOverflow;
      unregister();
    };
  }, [open, dismissible, onClose]);

  const content = (
    <AnimatePresence>
      {open && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.16 }}
            onClick={() => dismissible && onClose()}
            className="fixed inset-0 bg-[#111A17]/45 backdrop-blur-[2px]"
          />
          <motion.div
            role="dialog"
            aria-modal="true"
            aria-labelledby={titleId}
            initial={{ opacity: 0, y: 12, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: 8, scale: 0.98 }}
            transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
            className={`relative z-10 flex max-h-[90vh] w-full flex-col overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white shadow-2xl shadow-black/20 ${widthClasses[size]}`}
          >
            <div className="flex items-start justify-between gap-4 border-b border-[#E2E6DF] px-6 py-4">
              <div className="min-w-0">
                <h2 id={titleId} className="text-[16px] font-semibold tracking-tight text-[#111A17]">
                  {title}
                </h2>
                {subtitle && <p className="mt-0.5 text-[13px] text-[#65766F]">{subtitle}</p>}
              </div>
              <button
                type="button"
                disabled={!dismissible}
                onClick={onClose}
                aria-label="Cerrar"
                className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F5F6F3] hover:text-[#111A17] disabled:opacity-40"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
            <div className="overflow-y-auto px-6 py-5">{children}</div>
            {footer && (
              <div className="flex items-center justify-end gap-2.5 border-t border-[#E2E6DF] bg-[#F9FAF8] px-6 py-3.5">
                {footer}
              </div>
            )}
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );

  return typeof document !== 'undefined' ? createPortal(content, document.body) : content;
}

interface ConfirmModalProps {
  open: boolean;
  onClose: () => void;
  onConfirm: () => void;
  title: string;
  description: React.ReactNode;
  confirmLabel?: string;
  cancelLabel?: string;
  tone?: 'brand' | 'danger' | 'warning';
  loading?: boolean;
}

export function ConfirmModal({
  open,
  onClose,
  onConfirm,
  title,
  description,
  confirmLabel = 'Confirmar',
  cancelLabel = 'Cancelar',
  tone = 'brand',
  loading = false,
}: ConfirmModalProps) {
  const btnTone =
    tone === 'danger'
      ? 'bg-[#B91C1C] hover:bg-[#991B1B] text-white'
      : tone === 'warning'
        ? 'bg-[#B45309] hover:bg-[#92400E] text-white'
        : 'bg-[#0F6B54] hover:bg-[#0B5542] text-white';

  return (
    <Modal
      open={open}
      onClose={onClose}
      dismissible={!loading}
      title={title}
      size="sm"
      footer={
        <>
          <button
            type="button"
            disabled={loading}
            onClick={onClose}
            className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B] transition hover:bg-[#F5F6F3] disabled:opacity-50"
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            disabled={loading}
            onClick={onConfirm}
            className={`inline-flex h-9 items-center gap-2 rounded-lg px-4 text-[13px] font-semibold transition disabled:opacity-60 ${btnTone}`}
          >
            {loading && (
              <span className="h-3.5 w-3.5 animate-spin rounded-full border-2 border-white/40 border-t-white" />
            )}
            {confirmLabel}
          </button>
        </>
      }
    >
      <div className="flex items-start gap-3.5">
        {(tone === 'danger' || tone === 'warning') && (
          <div
            className={`mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${
              tone === 'danger' ? 'bg-[#FEF2F2] text-[#B91C1C]' : 'bg-[#FFFBEB] text-[#B45309]'
            }`}
          >
            <AlertTriangle className="h-4.5 w-4.5" />
          </div>
        )}
        <div className="text-[13.5px] leading-relaxed text-[#41514B]">{description}</div>
      </div>
    </Modal>
  );
}
