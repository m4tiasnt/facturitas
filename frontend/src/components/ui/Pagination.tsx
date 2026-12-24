import React from 'react';
import { ChevronLeft, ChevronRight } from 'lucide-react';

export function Pagination({
  page,
  totalPages,
  totalElements,
  pageSize,
  onPageChange,
}: {
  page: number;
  totalPages: number;
  totalElements: number;
  pageSize: number;
  onPageChange: (p: number) => void;
}) {
  if (totalElements === 0) return null;
  const safePage = Math.min(Math.max(0, page), Math.max(0, totalPages - 1));
  const from = safePage * pageSize + 1;
  const to = Math.min(totalElements, (safePage + 1) * pageSize);

  return (
    <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#E2E6DF] bg-[#F9FAF8]/60 px-4 py-3 text-[12.5px] text-[#65766F]">
      <span className="tabular">
        Mostrando <strong className="font-semibold text-[#111A17]">{from}–{to}</strong> de{' '}
        <strong className="font-semibold text-[#111A17]">{totalElements}</strong>
      </span>
      {totalPages > 1 && (
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            disabled={page === 0}
            onClick={() => onPageChange(page - 1)}
            className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#E2E6DF] bg-white px-2.5 font-medium text-[#41514B] transition hover:bg-[#F5F6F3] disabled:opacity-40"
          >
            <ChevronLeft className="h-3.5 w-3.5" />
            Anterior
          </button>
          <span className="px-2 font-medium text-[#111A17] tabular">
            Página {page + 1} de {totalPages}
          </span>
          <button
            type="button"
            disabled={page >= totalPages - 1}
            onClick={() => onPageChange(page + 1)}
            className="inline-flex h-8 items-center gap-1 rounded-lg border border-[#E2E6DF] bg-white px-2.5 font-medium text-[#41514B] transition hover:bg-[#F5F6F3] disabled:opacity-40"
          >
            Siguiente
            <ChevronRight className="h-3.5 w-3.5" />
          </button>
        </div>
      )}
    </div>
  );
}

export function EmptyState({
  icon,
  title,
  description,
  action,
}: {
  icon: React.ReactNode;
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center px-6 py-14 text-center">
      <div className="flex h-12 w-12 items-center justify-center rounded-2xl border border-[#E2E6DF] bg-[#F9FAF8] text-[#65766F]">
        {icon}
      </div>
      <h3 className="mt-4 text-[15px] font-semibold text-[#111A17]">{title}</h3>
      <p className="mt-1 max-w-sm text-[13.5px] leading-relaxed text-[#65766F]">{description}</p>
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}
