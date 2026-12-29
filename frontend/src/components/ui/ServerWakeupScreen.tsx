import { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { BarChart3, Check, ClipboardCheck, FileText, Wallet } from 'lucide-react';
import { BrandLogo } from './BrandLogo';

interface WakeupStage {
  id: string;
  label: string;
  startSec: number;
  doneSec: number | null;
}

const WAKEUP_STAGES: readonly WakeupStage[] = [
  { id: 'wake', label: 'Despertando servidor', startSec: 0, doneSec: 4 },
  { id: 'services', label: 'Iniciando servicios y base de datos', startSec: 4, doneSec: 14 },
  { id: 'access', label: 'Preparando acceso', startSec: 14, doneSec: null },
];

interface CorePillar {
  id: string;
  title: string;
  description: string;
  icon: typeof FileText;
}

const CORE_PILLARS: readonly CorePillar[] = [
  {
    id: 'facturacion',
    title: 'Facturación ARCA',
    description: 'Facturas A, B y C, notas de crédito y abonos mensuales.',
    icon: FileText,
  },
  {
    id: 'presupuestos',
    title: 'Presupuestos',
    description: 'Cotizaciones claras que tus clientes aprueban desde un enlace.',
    icon: ClipboardCheck,
  },
  {
    id: 'cobranzas',
    title: 'Cobranzas',
    description: 'Pagos parciales o totales, recibos y cuenta corriente al día.',
    icon: Wallet,
  },
  {
    id: 'control',
    title: 'Control fiscal',
    description: 'Seguimiento de Monotributo y Libro IVA listo para exportar.',
    icon: BarChart3,
  },
];

function formatElapsed(totalSeconds: number): string {
  const mins = Math.floor(totalSeconds / 60);
  const secs = totalSeconds % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}

export function ServerWakeupScreen({
  onDismiss,
}: {
  onDismiss?: () => void;
}) {
  const [elapsedSec, setElapsedSec] = useState(0);

  useEffect(() => {
    const start = Date.now();
    const timer = window.setInterval(() => {
      setElapsedSec(Math.floor((Date.now() - start) / 1000));
    }, 1000);
    return () => window.clearInterval(timer);
  }, []);

  return (
    <motion.div
      initial={{ opacity: 0 }}
      animate={{ opacity: 1 }}
      exit={{ opacity: 0 }}
      transition={{ duration: 0.28, ease: [0.16, 1, 0.3, 1] }}
      className="relative flex min-h-dvh flex-col overflow-hidden bg-[#132520] text-[#F2F5F3]"
      style={{
        backgroundImage:
          'radial-gradient(circle at 86% 12%, rgba(95,209,168,0.14) 0%, rgba(95,209,168,0) 44%), radial-gradient(circle at 12% 92%, rgba(15,107,84,0.22) 0%, rgba(15,107,84,0) 46%)',
      }}
    >
      {/* Top indeterminate activity bar */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 top-0 z-20 h-[2.5px] overflow-hidden bg-white/[0.06] motion-reduce:hidden"
      >
        <div className="wakeup-progress-bar h-full w-1/3 bg-[#5FD1A8]" />
      </div>

      {/* Subtle brand medialuna watermark (top-right) */}
      <svg
        aria-hidden="true"
        viewBox="0 0 256 256"
        className="pointer-events-none absolute -right-24 -top-20 h-[360px] w-[360px] text-[#5FD1A8] opacity-[0.055] sm:h-[460px] sm:w-[460px]"
        fill="currentColor"
      >
        <path d="M 39.05 109.43 A 106.5 106.5 0 0 0 23.24 187.17 A 14.8 14.8 0 0 0 51.95 188.82 A 79.5 79.5 0 0 1 67.81 160.07 Q 73.69 153.94 69.44 146.58 L 48.26 109.88 Q 44.01 102.52 39.05 109.43 Z" />
        <path d="M 60.38 78.09 A 112.5 112.5 0 0 1 195.62 78.09 Q 202.22 83.45 197.97 90.81 L 172 135.79 Q 167.75 143.15 160.18 139.3 A 79.5 79.5 0 0 0 95.82 139.3 Q 88.25 143.15 84 135.79 L 58.03 90.81 Q 53.78 83.45 60.38 78.09 Z" />
        <path d="M 216.95 109.43 A 106.5 106.5 0 0 1 232.76 187.17 A 14.8 14.8 0 0 1 204.05 188.82 A 79.5 79.5 0 0 0 188.19 160.07 Q 182.31 153.94 186.56 146.58 L 207.74 109.88 Q 211.99 102.52 216.95 109.43 Z" />
      </svg>

      <div className="relative z-10 mx-auto flex w-full max-w-[1040px] flex-1 flex-col justify-between px-6 py-6 sm:px-10 sm:py-8">
        {/* Header */}
        <header className="flex flex-wrap items-center justify-between gap-3">
          <BrandLogo variant="light" size="sm" />

          <div className="flex flex-wrap items-center gap-2.5 sm:gap-3">
            <div
              role="status"
              aria-live="polite"
              className="inline-flex items-center gap-2.5 rounded-full border border-[#5FD1A8]/25 bg-white/[0.06] px-3.5 py-1.5 text-[12.5px] font-medium text-[#DFECE6]"
            >
              <span
                aria-hidden="true"
                className="h-2 w-2 shrink-0 rounded-full bg-[#5FD1A8] animate-pulse motion-reduce:animate-none"
              />
              <span>Iniciando servidor</span>
              <span className="h-3 w-px bg-white/15" aria-hidden="true" />
              <span className="mono-code text-[12px] text-[#5FD1A8]">
                {formatElapsed(elapsedSec)}
              </span>
            </div>

            {onDismiss && (
              <button
                type="button"
                onClick={onDismiss}
                className="inline-flex h-8 shrink-0 items-center rounded-full border border-white/15 bg-white/[0.04] px-3.5 text-[12.5px] font-medium text-[#DFECE6] transition hover:bg-white/[0.1] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#5FD1A8]/50 focus-visible:ring-offset-2 focus-visible:ring-offset-[#132520]"
              >
                Ir al inicio de sesión
              </button>
            )}
          </div>
        </header>

        {/* Main message + real-time stage strip */}
        <main className="my-auto py-12 sm:py-16">
          <div className="max-w-[700px]">
            <p className="text-[13px] font-medium text-[#5FD1A8]">
              Entorno de prueba
            </p>
            <h1 className="mt-3 text-balance text-[28px] font-bold leading-[1.08] tracking-[-0.03em] text-white sm:text-[36px]">
              Tu facturación y tus cobros, ordenados en un solo lugar.
            </h1>
            <p className="mt-4 max-w-[560px] text-[14px] leading-relaxed text-[#A6BDB4] sm:text-[15px]">
              Este entorno de demostración se pausa tras unos minutos sin uso y tarda unos segundos en reactivarse. Apenas esté listo ingresás automáticamente.
            </p>
          </div>

          {/* Honest 3-stage progress strip */}
          <ol
            aria-label="Estado de inicio del servidor"
            className="mt-8 flex flex-col gap-3 sm:mt-10 sm:flex-row sm:flex-wrap sm:items-center sm:gap-x-6 sm:gap-y-3"
          >
            {WAKEUP_STAGES.map((stage, idx) => {
              const isDone = stage.doneSec !== null && elapsedSec >= stage.doneSec;
              const isActive =
                elapsedSec >= stage.startSec &&
                (stage.doneSec === null || elapsedSec < stage.doneSec);

              return (
                <li key={stage.id} className="flex items-center gap-2.5">
                  {isDone ? (
                    <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[#5FD1A8]/[0.16] text-[#5FD1A8]">
                      <Check className="h-3 w-3" strokeWidth={2.5} aria-hidden="true" />
                    </span>
                  ) : isActive ? (
                    <span className="flex h-5 w-5 shrink-0 items-center justify-center">
                      <span
                        aria-hidden="true"
                        className="h-4 w-4 rounded-full border-2 border-[#5FD1A8]/25 border-t-[#5FD1A8] animate-spin motion-reduce:animate-none"
                      />
                    </span>
                  ) : (
                    <span
                      aria-hidden="true"
                      className="flex h-5 w-5 shrink-0 items-center justify-center"
                    >
                      <span className="h-2 w-2 rounded-full bg-white/20" />
                    </span>
                  )}
                  <span
                    className={`text-[13px] transition-colors ${
                      isDone
                        ? 'text-[#A6BDB4]'
                        : isActive
                          ? 'font-medium text-white'
                          : 'text-[#7F998F]'
                    }`}
                  >
                    {stage.label}
                  </span>
                  {idx < WAKEUP_STAGES.length - 1 && (
                    <span
                      aria-hidden="true"
                      className="ml-3 hidden h-px w-6 bg-white/15 sm:inline-block"
                    />
                  )}
                </li>
              );
            })}
          </ol>
        </main>

        {/* Core pillars showcase */}
        <section
          aria-label="Funcionalidades principales de Facturitas"
          className="border-t border-white/10 pt-7 pb-1 sm:pt-8"
        >
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-4">
            {CORE_PILLARS.map((pillar) => {
              const Icon = pillar.icon;
              return (
                <div key={pillar.id} className="flex flex-col gap-2.5">
                  <div className="flex h-8 w-8 items-center justify-center rounded-[9px] border border-[#5FD1A8]/[0.22] bg-[#5FD1A8]/[0.11] text-[#5FD1A8]">
                    <Icon className="h-4 w-4" strokeWidth={1.8} aria-hidden="true" />
                  </div>
                  <div>
                    <h2 className="text-[14px] font-semibold tracking-[-0.01em] text-white">
                      {pillar.title}
                    </h2>
                    <p className="mt-1 text-[13px] leading-snug text-[#A6BDB4]">
                      {pillar.description}
                    </p>
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </motion.div>
  );
}
