import { AlertCircle, CheckCircle2, Info } from 'lucide-react';
import { validateCuitCuil } from '../../utils/format';

interface CuitValidationHintProps {
  value: string;
  allowDni?: boolean;
}

export function CuitValidationHint({ value, allowDni = false }: CuitValidationHintProps) {
  const res = validateCuitCuil(value, { allowDni });
  if (res.status === 'empty') return null;

  if (res.status === 'valid') {
    return (
      <div role="status" aria-live="polite" className="mt-1 flex items-center gap-1.5 text-[11.5px] font-medium text-[#047857] tabular">
        <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
        <span>
          {res.message} · {res.formatted}
        </span>
      </div>
    );
  }

  if (res.status === 'dni') {
    return (
      <div role="status" aria-live="polite" className="mt-1 flex items-center gap-1.5 text-[11.5px] font-medium text-[#1D4ED8]">
        <Info className="h-3.5 w-3.5 shrink-0" />
        <span>{res.message}</span>
      </div>
    );
  }

  if (res.status === 'invalid') {
    return (
      <div role="alert" className="mt-1 flex items-center gap-1.5 text-[11.5px] font-medium text-[#B91C1C]">
        <AlertCircle className="h-3.5 w-3.5 shrink-0" />
        <span>{res.message}</span>
      </div>
    );
  }

  return <div role="status" aria-live="polite" className="mt-1 text-[11.5px] text-[#65766F] tabular">{res.message}</div>;
}
