import React, { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { Pencil, Plus, SlidersHorizontal, Tag, Tags } from 'lucide-react';
import { catalogosApi } from '../api/client';
import type { ListaPrecio, Marca, Rubro } from '../types';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Modal } from '../components/ui/Modal';
import { EmptyState } from '../components/ui/Pagination';

type CatTab = 'LISTAS' | 'RUBROS' | 'MARCAS';

const TAB_COPY: Record<CatTab, { createBtn: string; createTitle: string; editTitle: string; placeholder: string }> = {
  LISTAS: {
    createBtn: 'Nueva lista de precios',
    createTitle: 'Nueva lista de precios',
    editTitle: 'Editar lista de precios',
    placeholder: 'Ej: Lista mayorista',
  },
  RUBROS: {
    createBtn: 'Nuevo rubro',
    createTitle: 'Nuevo rubro',
    editTitle: 'Editar rubro',
    placeholder: 'Ej: Insumos de oficina',
  },
  MARCAS: {
    createBtn: 'Nueva marca',
    createTitle: 'Nueva marca',
    editTitle: 'Editar marca',
    placeholder: 'Ej: Logitech',
  },
};

function generateListCode(name: string, existingCodes: string[]): string {
  const base = name
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[^a-zA-Z0-9]/g, '')
    .toUpperCase()
    .slice(0, 6) || 'LP';
  let candidate = base;
  let suffix = 2;
  const set = new Set(existingCodes.map((c) => c.toUpperCase()));
  while (set.has(candidate)) {
    candidate = `${base.slice(0, 4)}${suffix++}`;
  }
  return candidate;
}

export function CatalogosPage() {
  const { perms } = useAuth();
  const toast = useToast();
  const [tab, setTab] = useState<CatTab>('LISTAS');
  const [listas, setListas] = useState<ListaPrecio[]>([]);
  const [rubros, setRubros] = useState<Rubro[]>([]);
  const [marcas, setMarcas] = useState<Marca[]>([]);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editingCodigo, setEditingCodigo] = useState<string | number | null>(null);
  const [denominacion, setDenominacion] = useState('');
  const [saving, setSaving] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [l, r, m] = await Promise.all([
        catalogosApi.listasPrecio(),
        catalogosApi.rubros(),
        catalogosApi.marcas(),
      ]);
      setListas(l);
      setRubros(r);
      setMarcas(m);
    } catch (err) {
      toast.error('Error al cargar catálogos', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const openNew = () => {
    setEditingId(null);
    setEditingCodigo(null);
    setDenominacion('');
    setModalOpen(true);
  };

  const openEdit = (id: number, cod: string | number, den: string) => {
    setEditingId(id);
    setEditingCodigo(cod);
    setDenominacion(den);
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    const cleanName = denominacion.trim();
    if (!cleanName) {
      toast.warning('Ingresá un nombre');
      return;
    }
    setSaving(true);
    try {
      if (tab === 'LISTAS') {
        const codigo =
          editingId && editingCodigo
            ? String(editingCodigo)
            : generateListCode(cleanName, listas.map((x) => x.codigo));
        if (editingId) {
          await catalogosApi.actualizarListaPrecio(editingId, { codigo, denominacion: cleanName });
        } else {
          await catalogosApi.crearListaPrecio({ codigo, denominacion: cleanName });
        }
      } else if (tab === 'RUBROS') {
        const nextCode =
          editingId && editingCodigo !== null
            ? Number(editingCodigo)
            : rubros.reduce((max, r) => Math.max(max, Number(r.codigo || 0)), 0) + 1;
        if (editingId) await catalogosApi.actualizarRubro(editingId, { codigo: nextCode, denominacion: cleanName });
        else await catalogosApi.crearRubro({ codigo: nextCode, denominacion: cleanName });
      } else {
        const nextCode =
          editingId && editingCodigo !== null
            ? Number(editingCodigo)
            : marcas.reduce((max, m) => Math.max(max, Number(m.codigo || 0)), 0) + 1;
        if (editingId) await catalogosApi.actualizarMarca(editingId, { codigo: nextCode, denominacion: cleanName });
        else await catalogosApi.crearMarca({ codigo: nextCode, denominacion: cleanName });
      }
      toast.success(editingId ? 'Registro actualizado' : 'Registro creado');
      setModalOpen(false);
      loadAll();
    } catch (err) {
      toast.error('No se pudo guardar', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const currentItems =
    tab === 'LISTAS'
      ? listas.map((x) => ({ id: x.id, codigo: x.codigo, denominacion: x.denominacion }))
      : tab === 'RUBROS'
        ? rubros.map((x) => ({ id: x.id, codigo: x.codigo, denominacion: x.denominacion }))
        : marcas.map((x) => ({ id: x.id, codigo: x.codigo, denominacion: x.denominacion }));

  const copy = TAB_COPY[tab];
  const colSpan = 1 + (tab === 'LISTAS' ? 1 : 0) + (perms.canManageCatalog ? 1 : 0);

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5"
    >
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">
            Listas y catálogos
          </h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Organizá listas de precios, rubros y marcas para estructurar tu catálogo.
          </p>
        </div>
        {perms.canManageCatalog && (
          <button
            type="button"
            onClick={openNew}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm hover:bg-[#0B5542]"
          >
            <Plus className="h-4 w-4" />
            {copy.createBtn}
          </button>
        )}
      </div>

      <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
        {[
          { key: 'LISTAS' as const, label: `Listas de precios (${listas.length})`, icon: SlidersHorizontal },
          { key: 'RUBROS' as const, label: `Rubros (${rubros.length})`, icon: Tags },
          { key: 'MARCAS' as const, label: `Marcas (${marcas.length})`, icon: Tag },
        ].map((t) => {
          const active = tab === t.key;
          const Icon = t.icon;
          return (
            <button
              key={t.key}
              type="button"
              onClick={() => setTab(t.key)}
              className={`relative inline-flex items-center gap-1.5 rounded-lg px-3.5 py-1.5 text-[13px] font-medium transition-colors ${
                active ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
              }`}
            >
              {active && (
                <motion.span
                  layoutId="catalogos-tab-pill"
                  transition={{ type: 'spring', stiffness: 450, damping: 35 }}
                  className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
                />
              )}
              <Icon className="relative z-10 h-3.5 w-3.5" />
              <span className="relative z-10 tabular">{t.label}</span>
            </button>
          );
        })}
      </div>

      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[480px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="px-5 py-3">Nombre</th>
                {tab === 'LISTAS' && <th className="w-36 px-4 py-3">Referencia</th>}
                {perms.canManageCatalog && <th className="w-24 px-5 py-3 text-right">Acciones</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 4 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={colSpan} className="px-5 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : currentItems.length === 0 ? (
                <tr>
                  <td colSpan={colSpan}>
                    <EmptyState
                      icon={<Tags className="h-6 w-6" />}
                      title="Sin registros todavía"
                      description={
                        perms.canManageCatalog
                          ? 'Creá el primer elemento para organizar tu catálogo.'
                          : 'Todavía no hay registros cargados en esta pestaña.'
                      }
                    />
                  </td>
                </tr>
              ) : (
              currentItems.map((item) => (
                <tr key={item.id} className="hover:bg-[#F9FAF8]">
                  <td className="px-5 py-3.5 text-[13.5px] font-medium text-[#111A17]">
                    {item.denominacion}
                  </td>
                  {tab === 'LISTAS' && (
                    <td className="px-4 py-3.5">
                      <span className="mono-code text-[12px] text-[#65766F]">{item.codigo}</span>
                    </td>
                  )}
                  {perms.canManageCatalog && (
                    <td className="px-5 py-3.5 text-right">
                      <button
                        type="button"
                        onClick={() => openEdit(item.id, item.codigo, item.denominacion)}
                        className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                        title="Editar"
                      >
                        <Pencil className="h-4 w-4" />
                      </button>
                    </td>
                  )}
                </tr>
              ))
            )}
            </tbody>
          </table>
        </div>
      </div>

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editingId ? copy.editTitle : copy.createTitle}
        size="sm"
        footer={
          <>
            <button
              type="button"
              onClick={() => setModalOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="cat-form"
              disabled={saving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
            >
              {saving ? 'Guardando...' : 'Guardar'}
            </button>
          </>
        }
      >
        <form id="cat-form" onSubmit={handleSave}>
          <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Nombre *</label>
          <input
            type="text"
            required
            autoFocus
            value={denominacion}
            onChange={(e) => setDenominacion(e.target.value)}
            placeholder={copy.placeholder}
            className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
          />
        </form>
      </Modal>
    </motion.div>
  );
}
