import React, { useEffect, useId } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'motion/react';
import { X } from 'lucide-react';
import { registerEscapeHandler } from '../../utils/overlayStack';

interface SlideOverProps {
  open: boolean;
  onClose: () => void;
  title: React.ReactNode;
  subtitle?: React.ReactNode;
  widthClass?: string;
  children: React.ReactNode;
  footer?: React.ReactNode;
}

export function SlideOver({
  open,
  onClose,
  title,
  subtitle,
  widthClass = 'max-w-xl',
  children,
  footer,
}: SlideOverProps) {
  const titleId = useId();

  useEffect(() => {
    if (!open) return;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    const unregister = registerEscapeHandler(onClose);
    return () => {
      document.body.style.overflow = prevOverflow;
      unregister();
    };
  }, [open, onClose]);

  const content = (
    <AnimatePresence>
      {open && (
        <div className="fixed inset-0 z-50 flex justify-end">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.18 }}
            onClick={onClose}
            className="fixed inset-0 bg-[#111A17]/35 backdrop-blur-[1.5px]"
          />
          <motion.aside
            role="dialog"
            aria-modal="true"
            aria-labelledby={titleId}
            initial={{ x: '100%' }}
            animate={{ x: 0 }}
            exit={{ x: '100%' }}
            transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
            className={`relative z-10 flex h-full w-full flex-col border-l border-[#E2E6DF] bg-white shadow-2xl ${widthClass}`}
          >
            <div className="flex items-start justify-between gap-4 border-b border-[#E2E6DF] px-6 py-4">
              <div className="min-w-0">
                <div id={titleId} className="text-[16px] font-semibold tracking-tight text-[#111A17]">
                  {title}
                </div>
                {subtitle && <div className="mt-1 text-[12.5px] text-[#65766F]">{subtitle}</div>}
              </div>
              <button
                type="button"
                onClick={onClose}
                aria-label="Cerrar panel"
                className="rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F5F6F3] hover:text-[#111A17]"
              >
                <X className="h-4.5 w-4.5" />
              </button>
            </div>
            <div className="flex-1 overflow-y-auto px-6 py-5">{children}</div>
            {footer && (
              <div className="border-t border-[#E2E6DF] bg-[#F9FAF8] px-6 py-3.5">{footer}</div>
            )}
          </motion.aside>
        </div>
      )}
    </AnimatePresence>
  );

  return typeof document !== 'undefined' ? createPortal(content, document.body) : content;
}
