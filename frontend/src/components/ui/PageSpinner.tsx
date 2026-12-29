import { useEffect, useState } from 'react';

interface SpinnerProps {
  className?: string;
}

export function Spinner({ className = 'h-4 w-4 border-2 border-[#E2E6DF] border-t-[#0F6B54]' }: SpinnerProps) {
  return (
    <span
      aria-hidden="true"
      className={`inline-block shrink-0 rounded-full animate-spin motion-reduce:animate-none ${className}`}
    />
  );
}

interface PageSpinnerProps {
  label?: string;
  delayMs?: number;
}

export function PageSpinner({ label = 'Cargando…', delayMs = 250 }: PageSpinnerProps) {
  const [visible, setVisible] = useState(delayMs <= 0);

  useEffect(() => {
    if (delayMs <= 0) {
      setVisible(true);
      return;
    }
    const timer = window.setTimeout(() => setVisible(true), delayMs);
    return () => window.clearTimeout(timer);
  }, [delayMs]);

  if (!visible) {
    return <div className="min-h-dvh bg-[#F5F6F3]" aria-busy="true" />;
  }

  return (
    <div
      role="status"
      aria-live="polite"
      aria-busy="true"
      className="flex min-h-dvh items-center justify-center bg-[#F5F6F3] px-6"
    >
      <span
        aria-hidden="true"
        className="h-7 w-7 rounded-full border-2 border-[#E2E6DF] border-t-[#0F6B54] animate-spin motion-reduce:animate-none"
      />
      <span className="sr-only">{label}</span>
    </div>
  );
}
