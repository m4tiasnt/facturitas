import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
import { X } from 'lucide-react';
import { BrandLogo } from './BrandLogo';

interface ShowcaseSlide {
  id: string;
  title: string;
  subtitle: string;
  image: string;
  alt: string;
}

const SHOWCASE_SLIDES: readonly ShowcaseSlide[] = [
  {
    id: 'dashboard',
    title: 'Todo tu negocio en un vistazo',
    subtitle: 'Facturación mensual, cobranzas, pendientes y control de Monotributo.',
    image: '/preview/dashboard.png',
    alt: 'Pantalla de inicio de Facturitas con resumen de facturación y alertas',
  },
  {
    id: 'comprobantes',
    title: 'Facturación electrónica sin vueltas',
    subtitle: 'Comprobantes, notas de crédito, abonos mensuales y autorización ARCA.',
    image: '/preview/comprobantes.png',
    alt: 'Listado de comprobantes en Facturitas',
  },
  {
    id: 'presupuestos',
    title: 'Presupuestos listos para aprobar',
    subtitle: 'Tus clientes ven la cotización desde un enlace sin clave, la aprueban y descargan el PDF.',
    image: '/preview/presupuestos.png',
    alt: 'Vista pública de un presupuesto en Facturitas para el cliente',
  },
  {
    id: 'cobranzas',
    title: 'Cobranzas y saldos al día',
    subtitle: 'Registrá cobros totales o parciales y seguí la cuenta corriente por cliente.',
    image: '/preview/cobranzas.png',
    alt: 'Pantalla de cobranzas en Facturitas',
  },
];

const SHOW_DELAY_MS = 450;

export function ServerWakeupScreen({
  waking = false,
  onDismiss,
}: {
  waking?: boolean;
  onDismiss?: () => void;
}) {
  const [activeIndex, setActiveIndex] = useState(0);
  const [showShowcase, setShowShowcase] = useState(waking);

  useEffect(() => {
    if (waking) {
      setShowShowcase(true);
      return;
    }
    const t = window.setTimeout(() => setShowShowcase(true), SHOW_DELAY_MS);
    return () => window.clearTimeout(t);
  }, [waking]);

  useEffect(() => {
    if (!showShowcase) return;
    SHOWCASE_SLIDES.forEach((slide) => {
      const img = new Image();
      img.src = slide.image;
    });
  }, [showShowcase]);

  useEffect(() => {
    if (!showShowcase) return;
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % SHOWCASE_SLIDES.length);
    }, 3800);
    return () => window.clearInterval(timer);
  }, [showShowcase]);

  const currentSlide = SHOWCASE_SLIDES[activeIndex];

  // On fast reloads (< 450ms) stay calm and avoid flashing the full showcase
  if (!showShowcase) {
    return <div className="h-dvh bg-[#F5F6F3]" aria-busy="true" />;
  }

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
      className="flex h-dvh flex-col overflow-hidden bg-[#F5F6F3] px-5 py-4 sm:px-8 sm:py-5"
    >
      {/* Top bar — fixed height, never pushes content off-screen */}
      <header className="mx-auto flex w-full max-w-[1120px] shrink-0 items-center justify-between gap-3">
        <BrandLogo variant="dark" size="sm" />

        <div className="flex items-center gap-3">
          <div
            role="status"
            aria-live="polite"
            className="flex items-center gap-2 text-[13px] text-[#41514B]"
          >
            <span className="h-3.5 w-3.5 shrink-0 animate-spin rounded-full border-2 border-[#0F6B54]/20 border-t-[#0F6B54]" />
            <span className="hidden sm:inline">
              <strong className="font-semibold text-[#111A17]">Por favor esperá un momento.</strong>{' '}
              <span className="text-[#65766F]">
                {waking ? 'Iniciando el servidor…' : 'Preparando tu espacio…'}
              </span>
            </span>
            <span className="sm:hidden">
              <strong className="font-semibold text-[#111A17]">
                {waking ? 'Iniciando servidor…' : 'Cargando…'}
              </strong>
            </span>
          </div>

          {onDismiss && (
            <button
              type="button"
              onClick={onDismiss}
              aria-label="Cerrar vista previa e ir al inicio de sesión"
              title="Ir al inicio de sesión"
              className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-[#E2E6DF] bg-white text-[#41514B] transition hover:border-[#C5CCC0] hover:bg-[#F9FAF8] hover:text-[#111A17] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#0F6B54]/35"
            >
              <X className="h-4 w-4" aria-hidden="true" />
            </button>
          )}
        </div>
      </header>

      {/* Flex-1 image viewport — scales to fit EVERY screen height without ever clipping dots */}
      <div className="mx-auto flex min-h-0 w-full max-w-[1120px] flex-1 items-center justify-center py-3 sm:py-4">
        <AnimatePresence mode="wait">
          <motion.img
            key={currentSlide.id}
            src={currentSlide.image}
            alt={currentSlide.alt}
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.28, ease: [0.16, 1, 0.3, 1] }}
            className="block max-h-full max-w-full rounded-xl border border-[#E2E6DF] bg-white object-contain shadow-[0_14px_40px_rgba(17,26,23,0.08)]"
          />
        </AnimatePresence>
      </div>

      {/* Footer caption + dots — always visible inside the viewport */}
      <footer className="mx-auto flex w-full max-w-[680px] shrink-0 flex-col items-center pb-1 text-center">
        <AnimatePresence mode="wait">
          <motion.div
            key={currentSlide.id}
            initial={{ opacity: 0, y: 3 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -3 }}
            transition={{ duration: 0.2, ease: [0.16, 1, 0.3, 1] }}
          >
            <h2 className="text-[16px] font-semibold tracking-[-0.015em] text-[#111A17] sm:text-[17px]">
              {currentSlide.title}
            </h2>
            <p className="mt-0.5 text-[13px] leading-snug text-[#65766F]">
              {currentSlide.subtitle}
            </p>
          </motion.div>
        </AnimatePresence>

        <div
          className="mt-3 flex items-center justify-center gap-2"
          role="tablist"
          aria-label="Vistas previas del sistema"
        >
          {SHOWCASE_SLIDES.map((slide, idx) => {
            const isActive = idx === activeIndex;
            return (
              <button
                key={slide.id}
                type="button"
                role="tab"
                aria-selected={isActive}
                aria-label={slide.title}
                onClick={() => setActiveIndex(idx)}
                className={`h-2 rounded-full transition-all focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#0F6B54]/40 ${
                  isActive
                    ? 'w-6 bg-[#0F6B54]'
                    : 'w-2 bg-[#CBD3C7] hover:bg-[#93ABA2]'
                }`}
              />
            );
          })}
        </div>
      </footer>
    </motion.div>
  );
}
