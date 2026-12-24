import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'motion/react';
import {
  ArrowRight,
  BookOpen,
  Building2,
  CalendarClock,
  ClipboardList,
  FilePlus2,
  FileText,
  LayoutDashboard,
  Package,
  Search,
  Settings,
  ShieldAlert,
  SlidersHorizontal,
  Users,
  Wallet,
} from 'lucide-react';
import { facturasApi, fetchClientsForExplorer } from '../../api/client';
import type { Cliente, FacturaVentaListado } from '../../types';
import type { Permissions } from '../../utils/permissions';
import { formatARS, formatCuit, isMacPlatform } from '../../utils/format';
import { registerEscapeHandler } from '../../utils/overlayStack';

interface CommandPaletteProps {
  open: boolean;
  onClose: () => void;
  perms: Permissions;
  onNavigate?: (path: string) => void;
}

interface PaletteItem {
  id: string;
  group: 'Acciones rápidas' | 'Navegación' | 'Comprobantes' | 'Clientes';
  label: string;
  sublabel?: string;
  icon: React.ReactNode;
  onSelect: () => void;
}

const IS_MAC = isMacPlatform();

export function CommandPalette({ open, onClose, perms, onNavigate }: CommandPaletteProps) {
  const navigate = useNavigate();
  const [query, setQuery] = useState('');
  const [selectedIdx, setSelectedIdx] = useState(0);
  const [facturas, setFacturas] = useState<FacturaVentaListado[]>([]);
  const [clientes, setClientes] = useState<Cliente[]>([]);
  const [searching, setSearching] = useState(false);
  const inputRef = useRef<HTMLInputElement>(null);
  const itemRefs = useRef<(HTMLButtonElement | null)[]>([]);

  useEffect(() => {
    if (!open) return;
    return registerEscapeHandler(onClose);
  }, [open, onClose]);

  useEffect(() => {
    if (!open) {
      setQuery('');
      setFacturas([]);
      setClientes([]);
      return;
    }
    setSelectedIdx(0);
    setTimeout(() => inputRef.current?.focus(), 30);
  }, [open]);

  useEffect(() => {
    if (!open) return;
    const q = query.trim();
    if (q.length < 2) {
      setFacturas([]);
      setClientes([]);
      return;
    }
    let active = true;
    setSearching(true);
    const timer = setTimeout(async () => {
      try {
        const [fRes, cRes] = await Promise.all([
          facturasApi.listar({ busqueda: q, pagina: 0, tamanio: 4 }).catch(() => null),
          fetchClientsForExplorer(q, 0, 4).catch(() => null),
        ]);
        if (!active) return;
        setFacturas(fRes?.contenido ?? []);
        setClientes(cRes?.contenido ?? []);
      } finally {
        if (active) setSearching(false);
      }
    }, 200);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [open, query]);

  const go = useCallback(
    (path: string) => {
      onClose();
      if (onNavigate) onNavigate(path);
      else navigate(path);
    },
    [onClose, onNavigate, navigate]
  );

  const baseItems: PaletteItem[] = useMemo(() => {
    const list: PaletteItem[] = [];
    if (perms.canEmitDocuments) {
      list.push({
        id: 'act-new-inv',
        group: 'Acciones rápidas',
        label: 'Nuevo comprobante',
        sublabel: perms.canEmitCreditNote
          ? 'Emitir factura, nota de crédito o débito (atajo: N)'
          : 'Emitir factura electrónica (atajo: N)',
        icon: <FilePlus2 className="h-4 w-4 text-[#0F6B54]" />,
        onSelect: () => go('/comprobantes/nuevo'),
      });
    }
    list.push(
      {
        id: 'nav-dash',
        group: 'Navegación',
        label: 'Inicio',
        icon: <LayoutDashboard className="h-4 w-4" />,
        onSelect: () => go('/'),
      },
      {
        id: 'nav-comp',
        group: 'Navegación',
        label: 'Comprobantes',
        sublabel: 'Facturas, notas de crédito y autorización ARCA',
        icon: <FileText className="h-4 w-4" />,
        onSelect: () => go('/comprobantes'),
      },
      {
        id: 'nav-abonos',
        group: 'Navegación',
        label: 'Abonos mensuales',
        sublabel: 'Facturación recurrente y generación de borradores',
        icon: <CalendarClock className="h-4 w-4" />,
        onSelect: () => go('/comprobantes?vista=abonos'),
      },
      ...(perms.canViewFinances
        ? [
            {
              id: 'nav-libro-iva',
              group: 'Acciones rápidas' as const,
              label: 'Libro IVA Ventas (ARCA)',
              sublabel: 'Resumen mensual por alícuota, Excel y TXT Libro IVA Digital',
              icon: <BookOpen className="h-4 w-4 text-[#0F6B54]" />,
              onSelect: () => go('/comprobantes?libroIva=1'),
            },
          ]
        : []),
      {
        id: 'nav-pre',
        group: 'Navegación',
        label: 'Presupuestos',
        sublabel: 'Cotizaciones comerciales y conversión a factura',
        icon: <ClipboardList className="h-4 w-4" />,
        onSelect: () => go('/presupuestos'),
      },
      {
        id: 'nav-cobros',
        group: 'Navegación',
        label: 'Cobranzas',
        sublabel: 'Cobros recibidos y cuenta corriente por cliente',
        icon: <Wallet className="h-4 w-4" />,
        onSelect: () => go('/cobros'),
      },
      {
        id: 'nav-cli',
        group: 'Navegación',
        label: 'Clientes',
        sublabel: 'Directorio de clientes y saldos',
        icon: <Users className="h-4 w-4" />,
        onSelect: () => go('/clientes'),
      },
      {
        id: 'nav-art',
        group: 'Navegación',
        label: 'Artículos y stock',
        sublabel: 'Catálogo e inventario',
        icon: <Package className="h-4 w-4" />,
        onSelect: () => go('/articulos'),
      },
      {
        id: 'nav-cat',
        group: 'Navegación',
        label: 'Listas y catálogos',
        sublabel: 'Listas de precios, rubros y marcas',
        icon: <SlidersHorizontal className="h-4 w-4" />,
        onSelect: () => go('/catalogos'),
      }
    );
    if (perms.canViewAudit) {
      list.push({
        id: 'nav-audit',
        group: 'Navegación',
        label: 'Auditoría',
        sublabel: 'Registro de actividad, cambios fiscales y trazabilidad',
        icon: <ShieldAlert className="h-4 w-4" />,
        onSelect: () => go('/auditoria'),
      });
    }
    if (perms.canAdminSystem) {
      list.push(
        {
          id: 'nav-pdv',
          group: 'Navegación',
          label: 'Puntos de venta',
          icon: <Building2 className="h-4 w-4" />,
          onSelect: () => go('/puntos-venta'),
        },
        {
          id: 'nav-usr',
          group: 'Navegación',
          label: 'Usuarios',
          icon: <Users className="h-4 w-4" />,
          onSelect: () => go('/usuarios'),
        },
        {
          id: 'nav-cfg',
          group: 'Navegación',
          label: 'Configuración fiscal',
          sublabel: 'Datos del emisor y tope de Monotributo',
          icon: <Settings className="h-4 w-4" />,
          onSelect: () => go('/configuracion'),
        }
      );
    }
    return list;
  }, [perms, go]);

  const items = useMemo(() => {
    const q = query.trim().toLowerCase();
    const filteredBase = q
      ? baseItems.filter(
          (i) =>
            i.label.toLowerCase().includes(q) ||
            (i.sublabel && i.sublabel.toLowerCase().includes(q))
        )
      : baseItems;

    const facturaItems: PaletteItem[] = facturas.map((f) => ({
      id: `f-${f.id}`,
      group: 'Comprobantes',
      label: `${f.tipoComprobanteCodigoCorto} ${f.numeroComprobante || `Borrador #${f.id}`}`,
      sublabel: `${f.clienteDenominacion} · ${formatARS(f.importeTotal)}`,
      icon: <FileText className="h-4 w-4 text-[#0F6B54]" />,
      onSelect: () => go(`/comprobantes?ver=${f.id}`),
    }));

    const clienteItems: PaletteItem[] = clientes.map((c) => ({
      id: `c-${c.id}`,
      group: 'Clientes',
      label: c.denominacion,
      sublabel: `CUIT ${formatCuit(c.cuitCuil)}`,
      icon: <Users className="h-4 w-4 text-[#41514B]" />,
      onSelect: () => go(`/clientes?q=${encodeURIComponent(c.denominacion)}`),
    }));

    return [...facturaItems, ...clienteItems, ...filteredBase];
  }, [baseItems, facturas, clientes, query, go]);

  useEffect(() => {
    setSelectedIdx(0);
  }, [items.length]);

  useEffect(() => {
    itemRefs.current[selectedIdx]?.scrollIntoView({ block: 'nearest' });
  }, [selectedIdx]);

  const handleKeyDown = (e: React.KeyboardEvent) => {
    if (e.key === 'ArrowDown') {
      e.preventDefault();
      if (items.length > 0) setSelectedIdx((i) => Math.min(items.length - 1, i + 1));
    } else if (e.key === 'ArrowUp') {
      e.preventDefault();
      setSelectedIdx((i) => Math.max(0, i - 1));
    } else if (e.key === 'Enter' && items[selectedIdx]) {
      e.preventDefault();
      items[selectedIdx].onSelect();
    }
  };

  const groups = useMemo(() => {
    const map = new Map<string, { item: PaletteItem; globalIdx: number }[]>();
    items.forEach((item, globalIdx) => {
      const arr = map.get(item.group) ?? [];
      arr.push({ item, globalIdx });
      map.set(item.group, arr);
    });
    return Array.from(map.entries());
  }, [items]);

  return (
    <AnimatePresence>
      {open && (
        <div className="fixed inset-0 z-[70] flex items-start justify-center px-4 pt-[12vh]">
          <motion.div
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0 }}
            transition={{ duration: 0.14 }}
            onClick={onClose}
            className="fixed inset-0 bg-[#111A17]/45 backdrop-blur-[2px]"
          />
          <motion.div
            role="dialog"
            aria-modal="true"
            aria-label="Buscador global"
            initial={{ opacity: 0, y: -10, scale: 0.98 }}
            animate={{ opacity: 1, y: 0, scale: 1 }}
            exit={{ opacity: 0, y: -8, scale: 0.98 }}
            transition={{ duration: 0.16, ease: [0.16, 1, 0.3, 1] }}
            onKeyDown={handleKeyDown}
            className="relative z-10 w-full max-w-xl overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white shadow-2xl shadow-black/20"
          >
            <div className="flex items-center gap-3 border-b border-[#E2E6DF] px-4 py-3.5">
              <Search className="h-4.5 w-4.5 shrink-0 text-[#65766F]" />
              <input
                ref={inputRef}
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Buscar comprobantes, clientes o ir a una sección..."
                className="w-full bg-transparent text-[14.5px] text-[#111A17] placeholder:text-[#65766F] focus:outline-none"
              />
              {searching && (
                <span className="h-4 w-4 shrink-0 animate-spin rounded-full border-2 border-[#E2E6DF] border-t-[#0F6B54]" />
              )}
              <kbd className="rounded border border-[#E2E6DF] bg-[#F9FAF8] px-1.5 py-0.5 text-[11px] font-medium text-[#65766F]">
                Esc
              </kbd>
            </div>

            <div className="max-h-[380px] overflow-y-auto p-2">
              {groups.length === 0 ? (
                <div className="py-10 text-center text-[13.5px] text-[#65766F]">
                  No encontramos coincidencias para “{query}”.
                </div>
              ) : (
                groups.map(([groupName, entries]) => (
                  <div key={groupName} className="mb-2 last:mb-0">
                    <div className="px-2.5 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                      {groupName}
                    </div>
                    {entries.map(({ item, globalIdx }) => {
                      const active = globalIdx === selectedIdx;
                      return (
                        <button
                          key={item.id}
                          ref={(el) => {
                            itemRefs.current[globalIdx] = el;
                          }}
                          type="button"
                          onMouseEnter={() => setSelectedIdx(globalIdx)}
                          onClick={item.onSelect}
                          className={`flex w-full items-center justify-between gap-3 rounded-xl px-3 py-2.5 text-left transition-colors ${
                            active ? 'bg-[#EBF7F3] text-[#0B5542]' : 'text-[#111A17] hover:bg-[#F9FAF8]'
                          }`}
                        >
                          <div className="flex min-w-0 items-center gap-3">
                            <span
                              className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border ${
                                active
                                  ? 'border-[#B5DFD2] bg-white'
                                  : 'border-[#E2E6DF] bg-[#F9FAF8] text-[#41514B]'
                              }`}
                            >
                              {item.icon}
                            </span>
                            <div className="min-w-0">
                              <div className="truncate text-[13.5px] font-semibold">{item.label}</div>
                              {item.sublabel && (
                                <div className="truncate text-[12px] text-[#65766F]">{item.sublabel}</div>
                              )}
                            </div>
                          </div>
                          {active && <ArrowRight className="h-4 w-4 shrink-0 text-[#0F6B54]" />}
                        </button>
                      );
                    })}
                  </div>
                ))
              )}
            </div>

            <div className="flex items-center justify-between border-t border-[#E2E6DF] bg-[#F9FAF8] px-4 py-2 text-[11.5px] text-[#65766F]">
              <span>Usá ↑↓ para moverte · Enter para abrir</span>
              <span>{IS_MAC ? '⌘K' : 'Ctrl K'}</span>
            </div>
          </motion.div>
        </div>
      )}
    </AnimatePresence>
  );
}
