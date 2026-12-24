import React, { useEffect, useRef, useState } from 'react';
import { ArrowLeft, ChevronLeft, ChevronRight, CornerDownLeft, Plus, Search } from 'lucide-react';
import { Modal } from './Modal';

export interface ExplorerColumn<T> {
  key: string;
  header: string;
  align?: 'left' | 'right';
  render: (item: T) => React.ReactNode;
}

interface EntityExplorerModalProps<T> {
  open: boolean;
  onClose: () => void;
  title: string;
  subtitle?: string;
  searchPlaceholder: string;
  fetchPage: (params: { query: string; page: number; size: number }) => Promise<{
    items: T[];
    totalPages: number;
    totalElements: number;
  }>;
  columns: ExplorerColumn<T>[];
  getRowKey: (item: T) => string | number;
  onSelect: (item: T) => void;
  createLabel?: string;
  /** Optional inline creation view rendered inside the modal (no page navigation!) */
  renderCreateForm?: (helpers: {
    onCancel: () => void;
    onCreated: (item: T) => void;
  }) => React.ReactNode;
  extraFilters?: React.ReactNode;
  refreshTrigger?: number;
  pageSize?: number;
}

export function EntityExplorerModal<T>({
  open,
  onClose,
  title,
  subtitle,
  searchPlaceholder,
  fetchPage,
  columns,
  getRowKey,
  onSelect,
  createLabel,
  renderCreateForm,
  extraFilters,
  refreshTrigger = 0,
  pageSize = 6,
}: EntityExplorerModalProps<T>) {
  const [mode, setMode] = useState<'browse' | 'create'>('browse');
  const [query, setQuery] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [page, setPage] = useState(0);
  const [items, setItems] = useState<T[]>([]);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(false);
  const [fetchError, setFetchError] = useState<string | null>(null);
  const [selectedIdx, setSelectedIdx] = useState(0);
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (!open) {
      setMode('browse');
      setQuery('');
      setDebouncedQuery('');
      setPage(0);
      setFetchError(null);
      return;
    }
    setTimeout(() => inputRef.current?.focus(), 40);
  }, [open]);

  useEffect(() => {
    setPage(0);
  }, [refreshTrigger]);

  useEffect(() => {
    const t = setTimeout(() => {
      setDebouncedQuery(query);
      setPage(0);
    }, 200);
    return () => clearTimeout(t);
  }, [query]);

  useEffect(() => {
    if (!open || mode !== 'browse') return;
    let active = true;
    setLoading(true);
    setFetchError(null);
    fetchPage({ query: debouncedQuery, page, size: pageSize })
      .then((res) => {
        if (!active) return;
        setItems(res.items);
        setTotalPages(res.totalPages);
        setTotalElements(res.totalElements);
        setSelectedIdx(0);
      })
      .catch((err) => {
        if (!active) return;
        setItems([]);
        setTotalPages(0);
        setTotalElements(0);
        setFetchError(err instanceof Error ? err.message : 'No pudimos cargar los resultados.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [open, mode, debouncedQuery, page, pageSize, fetchPage, refreshTrigger]);

  const handleInputKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
    if (mode !== 'browse') return;
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      if (items.length > 0) setSelectedIdx((i) => Math.min(items.length - 1, i + 1));
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setSelectedIdx((i) => Math.max(0, i - 1));
    } else if (e.key === 'Enter' && items[selectedIdx]) {
      e.preventDefault();
      onSelect(items[selectedIdx]);
      onClose();
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={mode === 'create' && createLabel ? createLabel : title}
      subtitle={mode === 'browse' ? subtitle : 'Se seleccionará automáticamente al guardarlo.'}
      size="lg"
    >
      {mode === 'create' && renderCreateForm ? (
        <div className="space-y-4">
          <button
            type="button"
            onClick={() => setMode('browse')}
            className="inline-flex items-center gap-1.5 text-[12.5px] font-medium text-[#65766F] hover:text-[#111A17]"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Volver al listado
          </button>
          {renderCreateForm({
            onCancel: () => setMode('browse'),
            onCreated: (created) => {
              onSelect(created);
              onClose();
            },
          })}
        </div>
      ) : (
        <div className="space-y-3.5">
          <div className="flex flex-wrap items-center gap-2">
            <div className="relative min-w-[210px] flex-1">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
              <input
                ref={inputRef}
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                onKeyDown={handleInputKeyDown}
                placeholder={searchPlaceholder}
                className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] pl-9 pr-3 text-[13.5px] text-[#111A17] placeholder:text-[#65766F] transition focus:border-[#0F6B54] focus:bg-white focus:outline-none"
              />
            </div>
            {extraFilters}
            {renderCreateForm && createLabel && (
              <button
                type="button"
                onClick={() => setMode('create')}
                className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-3 text-[12.5px] font-semibold text-[#0B5542] transition hover:bg-[#daf0e8]"
              >
                <Plus className="h-3.5 w-3.5" />
                {createLabel}
              </button>
            )}
          </div>

          <div className="overflow-hidden rounded-xl border border-[#E2E6DF]">
            <table className="w-full border-collapse text-left">
              <thead>
                <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8]">
                  {columns.map((col) => (
                    <th
                      key={col.key}
                      className={`px-3.5 py-2 text-[11px] font-semibold uppercase tracking-wider text-[#65766F] ${
                        col.align === 'right' ? 'text-right' : 'text-left'
                      }`}
                    >
                      {col.header}
                    </th>
                  ))}
                  <th className="w-9 px-2 py-2" />
                </tr>
              </thead>
              <tbody className="divide-y divide-[#E2E6DF]/70">
                {loading ? (
                  Array.from({ length: pageSize }).map((_, i) => (
                    <tr key={i}>
                      <td colSpan={columns.length + 1} className="px-3.5 py-2.5">
                        <div className="h-4 w-full animate-pulse rounded bg-[#F0F2EE]" />
                      </td>
                    </tr>
                  ))
                ) : fetchError ? (
                  <tr>
                    <td colSpan={columns.length + 1} className="px-4 py-10 text-center text-[13px] text-[#B91C1C]">
                      {fetchError}
                    </td>
                  </tr>
                ) : items.length === 0 ? (
                  <tr>
                    <td colSpan={columns.length + 1} className="px-4 py-10 text-center text-[13px] text-[#65766F]">
                      No encontramos resultados para tu búsqueda.
                    </td>
                  </tr>
                ) : (
                  items.map((item, idx) => {
                    const active = idx === selectedIdx;
                    return (
                      <tr
                        key={getRowKey(item)}
                        onMouseEnter={() => setSelectedIdx(idx)}
                        onClick={() => {
                          onSelect(item);
                          onClose();
                        }}
                        className={`cursor-pointer transition-colors ${
                          active ? 'bg-[#EBF7F3]/80' : 'bg-white hover:bg-[#F9FAF8]'
                        }`}
                      >
                        {columns.map((col) => (
                          <td
                            key={col.key}
                            className={`px-3.5 py-2.5 text-[13px] text-[#111A17] ${
                              col.align === 'right' ? 'text-right tabular' : ''
                            }`}
                          >
                            {col.render(item)}
                          </td>
                        ))}
                        <td className="px-2 py-2.5 text-right">
                          <span
                            className={`inline-flex h-6 w-6 items-center justify-center rounded-md transition ${
                              active ? 'bg-[#0F6B54] text-white' : 'text-transparent'
                            }`}
                          >
                            <CornerDownLeft className="h-3.5 w-3.5" />
                          </span>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
            </table>
          </div>

          <div className="flex items-center justify-between text-[12px] text-[#65766F]">
            <span className="tabular">
              {totalElements} {totalElements === 1 ? 'registro' : 'registros'} · Clic o Enter para seleccionar
            </span>
            {totalPages > 1 && (
              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  disabled={page === 0}
                  aria-label="Página anterior"
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="inline-flex h-7 w-7 items-center justify-center rounded-lg border border-[#E2E6DF] bg-white text-[#41514B] hover:bg-[#F5F6F3] disabled:opacity-40"
                >
                  <ChevronLeft className="h-3.5 w-3.5" />
                </button>
                <span className="px-1.5 font-medium text-[#111A17] tabular">
                  {page + 1} / {totalPages}
                </span>
                <button
                  type="button"
                  disabled={page >= totalPages - 1}
                  aria-label="Página siguiente"
                  onClick={() => setPage((p) => p + 1)}
                  className="inline-flex h-7 w-7 items-center justify-center rounded-lg border border-[#E2E6DF] bg-white text-[#41514B] hover:bg-[#F5F6F3] disabled:opacity-40"
                >
                  <ChevronRight className="h-3.5 w-3.5" />
                </button>
              </div>
            )}
          </div>
        </div>
      )}
    </Modal>
  );
}
