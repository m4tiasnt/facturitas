import React, { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { AlertCircle, AlertTriangle, CheckCircle2, Info, X } from 'lucide-react';

export type ToastVariant = 'success' | 'error' | 'warning' | 'info';

interface ToastItem {
  id: string;
  title: string;
  description?: string;
  variant: ToastVariant;
  action?: { label: string; onClick: () => void };
}

interface ToastContextValue {
  toast: (item: Omit<ToastItem, 'id'>) => void;
  success: (title: string, description?: string) => void;
  error: (title: string, description?: string) => void;
  warning: (title: string, description?: string) => void;
  info: (title: string, description?: string) => void;
}

const ToastContext = createContext<ToastContextValue | null>(null);

export function ToastProvider({ children }: { children: React.ReactNode }) {
  const [items, setItems] = useState<ToastItem[]>([]);
  const timersRef = useRef<Map<string, ReturnType<typeof setTimeout>>>(new Map());

  const dismiss = useCallback((id: string) => {
    const t = timersRef.current.get(id);
    if (t) {
      clearTimeout(t);
      timersRef.current.delete(id);
    }
    setItems((prev) => prev.filter((item) => item.id !== id));
  }, []);

  useEffect(() => {
    const timers = timersRef.current;
    return () => {
      timers.forEach((t) => clearTimeout(t));
      timers.clear();
    };
  }, []);

  const toast = useCallback(
    (item: Omit<ToastItem, 'id'>) => {
      const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`;
      setItems((prev) => [...prev.slice(-3), { ...item, id }]);
      const duration = item.variant === 'error' ? 6000 : 4200;
      const timer = setTimeout(() => dismiss(id), duration);
      timersRef.current.set(id, timer);
    },
    [dismiss]
  );

  const success = useCallback((title: string, description?: string) => toast({ title, description, variant: 'success' }), [toast]);
  const error = useCallback((title: string, description?: string) => toast({ title, description, variant: 'error' }), [toast]);
  const warning = useCallback((title: string, description?: string) => toast({ title, description, variant: 'warning' }), [toast]);
  const info = useCallback((title: string, description?: string) => toast({ title, description, variant: 'info' }), [toast]);

  const value = useMemo(
    () => ({ toast, success, error, warning, info }),
    [toast, success, error, warning, info]
  );

  return (
    <ToastContext.Provider value={value}>
      {children}
      <div
        aria-live="polite"
        className="pointer-events-none fixed bottom-5 right-5 z-[100] flex w-full max-w-sm flex-col gap-2.5 px-4 sm:px-0"
      >
        <AnimatePresence mode="popLayout">
          {items.map((item) => {
            const styles =
              item.variant === 'success'
                ? 'border-[#B5DFD2] bg-white text-[#111A17]'
                : item.variant === 'error'
                  ? 'border-[#FECACA] bg-white text-[#111A17]'
                  : item.variant === 'warning'
                    ? 'border-[#FDE68A] bg-white text-[#111A17]'
                    : 'border-[#E2E6DF] bg-white text-[#111A17]';

            const Icon =
              item.variant === 'success'
                ? CheckCircle2
                : item.variant === 'error'
                  ? AlertCircle
                  : item.variant === 'warning'
                    ? AlertTriangle
                    : Info;

            const iconColor =
              item.variant === 'success'
                ? 'text-[#0F6B54]'
                : item.variant === 'error'
                  ? 'text-[#B91C1C]'
                  : item.variant === 'warning'
                    ? 'text-[#B45309]'
                    : 'text-[#1D4ED8]';

            return (
              <motion.div
                key={item.id}
                layout
                initial={{ opacity: 0, y: 16, scale: 0.96 }}
                animate={{ opacity: 1, y: 0, scale: 1 }}
                exit={{ opacity: 0, y: 8, scale: 0.96 }}
                transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
                role={item.variant === 'error' ? 'alert' : 'status'}
                className={`pointer-events-auto flex items-start gap-3 rounded-xl border p-3.5 shadow-lg shadow-black/8 ${styles}`}
              >
                <Icon className={`mt-0.5 h-4.5 w-4.5 shrink-0 ${iconColor}`} />
                <div className="min-w-0 flex-1">
                  <p className="text-[13.5px] font-semibold leading-snug">{item.title}</p>
                  {item.description && (
                    <p className="mt-0.5 text-[12.5px] leading-relaxed text-[#41514B]">{item.description}</p>
                  )}
                  {item.action && (
                    <button
                      type="button"
                      onClick={() => {
                        item.action?.onClick();
                        dismiss(item.id);
                      }}
                      className="mt-1.5 text-[12px] font-semibold text-[#0F6B54] hover:underline"
                    >
                      {item.action.label}
                    </button>
                  )}
                </div>
                <button
                  type="button"
                  onClick={() => dismiss(item.id)}
                  aria-label="Cerrar notificación"
                  className="rounded-md p-1 text-[#65766F] transition hover:bg-[#F5F6F3] hover:text-[#111A17]"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              </motion.div>
            );
          })}
        </AnimatePresence>
      </div>
    </ToastContext.Provider>
  );
}

export function useToast(): ToastContextValue {
  const ctx = useContext(ToastContext);
  if (!ctx) throw new Error('useToast debe usarse dentro de ToastProvider');
  return ctx;
}
