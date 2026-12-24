import React, { useCallback, useEffect, useId, useLayoutEffect, useMemo, useRef, useState } from 'react';
import { createPortal } from 'react-dom';
import { AnimatePresence, motion } from 'motion/react';
import { Check, ChevronDown, Search } from 'lucide-react';
import { registerEscapeHandler } from '../../utils/overlayStack';

export interface SelectOption {
  value: string;
  label: string;
  sublabel?: string;
  disabled?: boolean;
}

interface SelectProps {
  value: string;
  onChange: (value: string) => void;
  options: SelectOption[];
  placeholder?: string;
  disabled?: boolean;
  searchable?: boolean;
  size?: 'sm' | 'md';
  id?: string;
  ariaLabel?: string;
  className?: string;
  error?: boolean;
}

interface PopoverPos {
  top: number;
  left: number;
  width: number;
  maxHeight: number;
  flipUp: boolean;
}

export function Select({
  value,
  onChange,
  options,
  placeholder = 'Seleccionar...',
  disabled = false,
  searchable = false,
  size = 'md',
  id,
  ariaLabel,
  className = '',
  error = false,
}: SelectProps) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const [highlightIdx, setHighlightIdx] = useState(0);
  const [pos, setPos] = useState<PopoverPos | null>(null);

  const triggerRef = useRef<HTMLButtonElement>(null);
  const menuRef = useRef<HTMLDivElement>(null);
  const searchInputRef = useRef<HTMLInputElement>(null);
  const optionRefs = useRef<(HTMLLIElement | null)[]>([]);
  const listboxId = useId();

  const selected = useMemo(
    () => options.find((o) => o.value === value) ?? null,
    [options, value]
  );

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return options;
    return options.filter(
      (o) =>
        o.label.toLowerCase().includes(q) ||
        (o.sublabel && o.sublabel.toLowerCase().includes(q))
    );
  }, [options, query]);

  const computePosition = useCallback(() => {
    const btn = triggerRef.current;
    if (!btn) return;
    const rect = btn.getBoundingClientRect();
    const viewportH = window.innerHeight;
    const viewportW = window.innerWidth;
    const margin = 12;
    const gap = 6;
    const spaceBelow = viewportH - rect.bottom - margin;
    const spaceAbove = rect.top - margin;
    const preferredHeight = Math.min(280, Math.max(140, options.length * 42 + (searchable ? 52 : 16)));
    const flipUp = spaceBelow < Math.min(preferredHeight, 220) && spaceAbove > spaceBelow;
    const maxHeight = Math.max(120, Math.min(280, (flipUp ? spaceAbove : spaceBelow) - gap));
    const width = Math.min(viewportW - margin * 2, Math.max(rect.width, 240));
    const left = Math.min(rect.left, viewportW - width - margin);

    setPos({
      top: flipUp ? rect.top - gap : rect.bottom + gap,
      left: Math.max(margin, left),
      width,
      maxHeight,
      flipUp,
    });
  }, [options.length, searchable]);

  useLayoutEffect(() => {
    if (!open) return;
    computePosition();
  }, [open, computePosition]);

  useEffect(() => {
    if (!open) {
      setQuery('');
      return;
    }
    const idx = options.findIndex((o) => o.value === value && !o.disabled);
    const firstEnabled = options.findIndex((o) => !o.disabled);
    setHighlightIdx(idx >= 0 ? idx : Math.max(0, firstEnabled));
    if (searchable) {
      setTimeout(() => searchInputRef.current?.focus(), 20);
    }
  }, [open, searchable, options, value]);

  useEffect(() => {
    if (!open) return;
    optionRefs.current[highlightIdx]?.scrollIntoView({ block: 'nearest' });
  }, [open, highlightIdx]);

  useEffect(() => {
    if (!open) return;
    const handleOutside = (e: MouseEvent | TouchEvent) => {
      const target = e.target as Node;
      if (
        triggerRef.current?.contains(target) ||
        menuRef.current?.contains(target)
      ) {
        return;
      }
      setOpen(false);
    };
    const unregisterEsc = registerEscapeHandler(() => {
      setOpen(false);
      triggerRef.current?.focus();
    });
    const handleReposition = (e: Event) => {
      if (menuRef.current && e.target instanceof Node && menuRef.current.contains(e.target)) {
        return;
      }
      computePosition();
    };
    document.addEventListener('mousedown', handleOutside);
    document.addEventListener('touchstart', handleOutside);
    window.addEventListener('resize', handleReposition);
    window.addEventListener('scroll', handleReposition, true);
    return () => {
      document.removeEventListener('mousedown', handleOutside);
      document.removeEventListener('touchstart', handleOutside);
      unregisterEsc();
      window.removeEventListener('resize', handleReposition);
      window.removeEventListener('scroll', handleReposition, true);
    };
  }, [open, computePosition]);

  const moveHighlight = (delta: 1 | -1) => {
    if (filtered.length === 0) return;
    setHighlightIdx((current) => {
      let next = current;
      for (let step = 0; step < filtered.length; step++) {
        next = Math.min(filtered.length - 1, Math.max(0, next + delta));
        if (!filtered[next]?.disabled) return next;
        if (next === 0 || next === filtered.length - 1) break;
      }
      return current;
    });
  };

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (disabled) return;
    if (!open) {
      if (e.key === 'Enter' || e.key === ' ' || e.key === 'ArrowDown') {
        e.preventDefault();
        setOpen(true);
      }
      return;
    }
    if (e.key === 'Tab') {
      setOpen(false);
    } else if (e.key === 'ArrowDown') {
      e.preventDefault();
      moveHighlight(1);
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      moveHighlight(-1);
    } else if (e.key === 'Enter') {
      e.preventDefault();
      const opt = filtered[highlightIdx];
      if (opt && !opt.disabled) {
        onChange(opt.value);
        setOpen(false);
        triggerRef.current?.focus();
      }
    }
  };

  const heightClass = size === 'sm' ? 'h-9 text-[13px] px-3' : 'h-[42px] text-[13.5px] px-3.5';

  const dropdownPortal = createPortal(
    <AnimatePresence>
      {open && pos && (
        <motion.div
          ref={menuRef}
          initial={{ opacity: 0, y: pos.flipUp ? 4 : -4, scale: 0.98 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: pos.flipUp ? 4 : -4, scale: 0.98 }}
          transition={{ duration: 0.13, ease: [0.16, 1, 0.3, 1] }}
          style={{
            position: 'fixed',
            left: pos.left,
            width: pos.width,
            ...(pos.flipUp
              ? { bottom: window.innerHeight - pos.top }
              : { top: pos.top }),
          }}
          className="z-[90] overflow-hidden rounded-xl border border-[#E2E6DF] bg-white shadow-xl shadow-black/12"
        >
          {searchable && (
            <div className="border-b border-[#E2E6DF] p-2">
              <div className="relative">
                <Search className="pointer-events-none absolute left-2.5 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-[#65766F]" />
                <input
                  ref={searchInputRef}
                  type="text"
                  value={query}
                  onChange={(e) => {
                    setQuery(e.target.value);
                    setHighlightIdx(0);
                  }}
                  onKeyDown={handleKeyDown}
                  placeholder="Filtrar opciones..."
                  className="h-8 w-full rounded-md border border-[#E2E6DF] bg-[#F9FAF8] pl-8 pr-2.5 text-[12.5px] text-[#111A17] placeholder:text-[#65766F] focus:border-[#0F6B54] focus:bg-white focus:outline-none"
                />
              </div>
            </div>
          )}

          <ul
            id={listboxId}
            role="listbox"
            style={{ maxHeight: pos.maxHeight }}
            className="overflow-y-auto p-1.5"
          >
            {filtered.length === 0 ? (
              <li className="px-3 py-4 text-center text-[12.5px] text-[#65766F]">
                Sin coincidencias
              </li>
            ) : (
              filtered.map((opt, idx) => {
                const isSelected = opt.value === value;
                const isHighlighted = idx === highlightIdx;
                return (
                  <li
                    key={opt.value}
                    ref={(el) => {
                      optionRefs.current[idx] = el;
                    }}
                    role="option"
                    aria-selected={isSelected}
                    aria-disabled={opt.disabled}
                    onMouseEnter={() => setHighlightIdx(idx)}
                    onClick={() => {
                      if (opt.disabled) return;
                      onChange(opt.value);
                      setOpen(false);
                    }}
                    className={`flex items-center justify-between gap-2 rounded-lg px-2.5 py-2 text-[13px] transition-colors ${
                      opt.disabled
                        ? 'cursor-not-allowed opacity-45'
                        : isSelected
                          ? 'cursor-pointer bg-[#EBF7F3] font-semibold text-[#0B5542]'
                          : isHighlighted
                            ? 'cursor-pointer bg-[#F5F6F3] text-[#111A17]'
                            : 'cursor-pointer text-[#111A17]'
                    }`}
                  >
                    <div className="min-w-0">
                      <div className="leading-snug">{opt.label}</div>
                      {opt.sublabel && (
                        <div className="mt-0.5 whitespace-normal text-[11.5px] font-normal leading-snug text-[#65766F]">
                          {opt.sublabel}
                        </div>
                      )}
                    </div>
                    {isSelected && <Check className="h-4 w-4 shrink-0 text-[#0F6B54]" />}
                  </li>
                );
              })
            )}
          </ul>
        </motion.div>
      )}
    </AnimatePresence>,
    document.body
  );

  return (
    <div className={`relative ${className}`}>
      <button
        ref={triggerRef}
        type="button"
        id={id}
        disabled={disabled}
        aria-haspopup="listbox"
        aria-expanded={open}
        aria-controls={open ? listboxId : undefined}
        aria-label={ariaLabel}
        onClick={() => !disabled && setOpen((o) => !o)}
        onKeyDown={handleKeyDown}
        className={`flex w-full items-center justify-between gap-2 rounded-lg border bg-white text-left transition-colors ${heightClass} ${
          error
            ? 'border-[#B91C1C]'
            : open
              ? 'border-[#0F6B54] ring-2 ring-[#0F6B54]/15'
              : 'border-[#E2E6DF] hover:border-[#C5CCC0]'
        } ${disabled ? 'cursor-not-allowed bg-[#F9FAF8] text-[#65766F]' : 'cursor-pointer text-[#111A17]'}`}
      >
        <span className={`truncate ${selected ? 'font-medium text-[#111A17]' : 'text-[#65766F]'}`}>
          {selected ? selected.label : placeholder}
        </span>
        <ChevronDown
          className={`h-4 w-4 shrink-0 text-[#65766F] transition-transform duration-150 ${
            open ? 'rotate-180 text-[#0F6B54]' : ''
          }`}
        />
      </button>
      {dropdownPortal}
    </div>
  );
}
