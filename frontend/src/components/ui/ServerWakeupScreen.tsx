import { useEffect, useState } from 'react';
import { AnimatePresence, motion } from 'motion/react';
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

export function ServerWakeupScreen({ waking = false }: { waking?: boolean }) {
  const [activeIndex, setActiveIndex] = useState(0);

  useEffect(() => {
    SHOWCASE_SLIDES.forEach((slide) => {
      const img = new Image();
      img.src = slide.image;
    });
  }, []);

  useEffect(() => {
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % SHOWCASE_SLIDES.length);
    }, 3800);
    return () => window.clearInterval(timer);
  }, []);

  const currentSlide = SHOWCASE_SLIDES[activeIndex];

  return (
    <div className="flex min-h-dvh flex-col items-center justify-center bg-[#F5F6F3] px-5 py-6 sm:px-8 sm:py-8">
      <div className="w-full max-w-[780px]">
        {/* Clean single-canvas header — unmistakably a loading screen, not Login */}
        <header className="mb-5 flex flex-col items-center justify-between gap-3 sm:flex-row">
          <BrandLogo variant="dark" size="sm" />

          <div
            role="status"
            aria-live="polite"
            className="flex items-center gap-2.5 text-[13.5px] text-[#41514B]"
          >
            <span className="h-4 w-4 shrink-0 animate-spin rounded-full border-2 border-[#0F6B54]/20 border-t-[#0F6B54]" />
            <span>
              <strong className="font-semibold text-[#111A17]">Por favor esperá un momento.</strong>{' '}
              <span className="text-[#65766F]">
                {waking ? 'Iniciando el servidor…' : 'Preparando tu espacio…'}
              </span>
            </span>
          </div>
        </header>

        {/* Big clean screenshot showcase */}
        <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white shadow-[0_16px_44px_rgba(17,26,23,0.08)]">
          <div className="relative aspect-[16/10] w-full bg-[#F9FAF8]">
            <AnimatePresence mode="wait">
              <motion.img
                key={currentSlide.id}
                src={currentSlide.image}
                alt={currentSlide.alt}
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                transition={{ duration: 0.28, ease: [0.16, 1, 0.3, 1] }}
                className="block h-full w-full object-cover object-top"
              />
            </AnimatePresence>
          </div>
        </div>

        {/* Simple caption + dots underneath */}
        <div className="mt-5 flex flex-col items-center text-center">
          <AnimatePresence mode="wait">
            <motion.div
              key={currentSlide.id}
              initial={{ opacity: 0, y: 4 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -4 }}
              transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
            >
              <h2 className="text-[17px] font-semibold tracking-[-0.015em] text-[#111A17] sm:text-[18px]">
                {currentSlide.title}
              </h2>
              <p className="mt-1 max-w-[540px] text-[13.5px] leading-relaxed text-[#65766F]">
                {currentSlide.subtitle}
              </p>
            </motion.div>
          </AnimatePresence>

          <div
            className="mt-4 flex items-center justify-center gap-2"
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
        </div>
      </div>
    </div>
  );
}
