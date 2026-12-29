import React, { useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { Building2, Pencil, Plus, RotateCcw, Trash2 } from 'lucide-react';
import { puntosVentaApi } from '../api/client';
import type { PuntoVenta } from '../types';
import { formatPtoVta } from '../utils/format';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { ConfirmModal, Modal } from '../components/ui/Modal';
import { EmptyState } from '../components/ui/Pagination';

const MODALIDAD_OPTIONS = [
  {
    value: 'Web Service ARCA',
    label: 'Web Service ARCA (factura electrónica)',
    sublabel: 'Habilitado para emitir automáticamente desde Facturitas',
  },
  {
    value: 'Comprobantes en línea',
    label: 'Comprobantes en línea',
    sublabel: 'Solo portal web de ARCA',
  },
  {
    value: 'Controlador fiscal',
    label: 'Controlador fiscal',
    sublabel: 'Equipo homologado físico en mostrador',
  },
];

function formatModalidad(raw: string | null | undefined): string {
  if (!raw || !raw.trim()) return 'Web Service ARCA';
  const low = raw.toLowerCase();
  if (low.includes('rece') || low.includes('web') || low.includes('electron')) return 'Web Service ARCA';
  return raw;
}

export function PuntosVentaPage() {
  const toast = useToast();
  const [rows, setRows] = useState<PuntoVenta[]>([]);
  const [incluirInactivos, setIncluirInactivos] = useState(false);
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<PuntoVenta | null>(null);
  const [numero, setNumero] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [tipoEmision, setTipoEmision] = useState('Web Service ARCA');
  const [domicilioComercial, setDomicilioComercial] = useState('');
  const [saving, setSaving] = useState(false);
  const [deleteTarget, setDeleteTarget] = useState<PuntoVenta | null>(null);
  const [deleting, setDeleting] = useState(false);

  const load = async () => {
    setLoading(true);
    try {
      setRows(await puntosVentaApi.listar(incluirInactivos));
    } catch (err) {
      toast.error('Error al cargar puntos de venta', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, [incluirInactivos]);

  const openNew = () => {
    setEditing(null);
    setNumero('');
    setDescripcion('');
    setTipoEmision('Web Service ARCA');
    setDomicilioComercial('');
    setModalOpen(true);
  };

  const openEdit = (p: PuntoVenta) => {
    setEditing(p);
    setNumero(String(p.numero));
    setDescripcion(p.descripcion);
    setTipoEmision(formatModalidad(p.tipoEmision));
    setDomicilioComercial(p.domicilioComercial ?? '');
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!descripcion.trim()) {
      toast.warning('Ingresá un nombre o sucursal para el punto de venta');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        numero: Number(numero),
        descripcion: descripcion.trim(),
        tipoEmision: tipoEmision.trim() || 'Web Service ARCA',
        domicilioComercial: domicilioComercial.trim() || null,
      };
      if (editing) {
        await puntosVentaApi.actualizar(editing.id, payload);
        toast.success('Punto de venta actualizado');
      } else {
        await puntosVentaApi.crear(payload);
        toast.success('Punto de venta creado');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error('Error al guardar', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const modalidadOptions = MODALIDAD_OPTIONS.some((o) => o.value === tipoEmision)
    ? MODALIDAD_OPTIONS
    : [...MODALIDAD_OPTIONS, { value: tipoEmision, label: tipoEmision }];

  const activeCount = rows.filter((r) => r.activo).length;

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22 }}
      className="space-y-5"
    >
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">
            Puntos de venta
          </h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Sucursales y puntos de emisión habilitados en ARCA para la numeración de comprobantes.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <label className="inline-flex cursor-pointer items-center gap-2 text-[13px] text-[#41514B]">
            <input
              type="checkbox"
              checked={incluirInactivos}
              onChange={(e) => setIncluirInactivos(e.target.checked)}
              className="h-4 w-4 rounded accent-[#0F6B54]"
            />
            Mostrar inactivos
          </label>
          <button
            type="button"
            onClick={openNew}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
          >
            <Plus className="h-4 w-4" />
            Nuevo punto de venta
          </button>
        </div>
      </div>

      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[640px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="w-28 px-5 py-3">Número</th>
                <th className="px-4 py-3">Sucursal / nombre</th>
                <th className="px-4 py-3">Domicilio comercial</th>
                <th className="px-4 py-3">Modalidad ARCA</th>
                <th className="px-5 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 3 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={5} className="px-5 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={5}>
                    <EmptyState
                      icon={<Building2 className="h-6 w-6" />}
                      title="Sin puntos de venta"
                      description="Creá tu primer punto de venta para emitir comprobantes."
                    />
                  </td>
                </tr>
              ) : (
                rows.map((p) => (
                  <tr key={p.id} className={p.activo ? 'hover:bg-[#F9FAF8]' : 'bg-[#F9FAF8]/60 opacity-65'}>
                    <td className="px-5 py-3.5">
                      <span
                        className={`mono-code rounded px-2 py-0.5 text-[13px] font-semibold ${
                          p.activo
                            ? 'bg-[#EBF7F3] text-[#0B5542]'
                            : 'bg-[#F0F2EE] text-[#65766F]'
                        }`}
                      >
                        {formatPtoVta(p.numero)}
                      </span>
                    </td>
                    <td className="px-4 py-3.5">
                      <div className="flex items-center gap-2">
                        <span className="text-[13.5px] font-semibold text-[#111A17]">{p.descripcion}</span>
                        {!p.activo && (
                          <span className="rounded-full border border-[#FECACA] bg-[#FEF2F2] px-2 py-0.5 text-[10.5px] font-semibold text-[#B91C1C]">
                            Inactivo
                          </span>
                        )}
                      </div>
                    </td>
                    <td className="px-4 py-3.5 text-[13px] text-[#41514B]">{p.domicilioComercial || '—'}</td>
                    <td className="px-4 py-3.5 text-[12.5px] text-[#65766F]">{formatModalidad(p.tipoEmision)}</td>
                    <td className="px-5 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1">
                        {p.activo ? (
                          <>
                            <button
                              type="button"
                              title="Editar"
                              onClick={() => openEdit(p)}
                              className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                            >
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              disabled={activeCount <= 1}
                              title={
                                activeCount <= 1
                                  ? 'Debe quedar al menos un punto de venta activo'
                                  : 'Desactivar'
                              }
                              onClick={() => activeCount > 1 && setDeleteTarget(p)}
                              className={`rounded-lg p-1.5 ${
                                activeCount <= 1
                                  ? 'cursor-not-allowed text-[#65766F]/40'
                                  : 'text-[#65766F] hover:bg-[#FEF2F2] hover:text-[#B91C1C]'
                              }`}
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </>
                        ) : (
                          <button
                            type="button"
                            onClick={() =>
                              puntosVentaApi
                                .restaurar(p.id)
                                .then(() => {
                                  toast.success('Punto de venta restaurado');
                                  load();
                                })
                                .catch((err) =>
                                  toast.error(
                                    'Error al restaurar',
                                    err instanceof Error ? err.message : undefined
                                  )
                                )
                            }
                            className="inline-flex items-center gap-1 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-semibold text-[#0B5542]"
                          >
                            <RotateCcw className="h-3.5 w-3.5" />
                            Restaurar
                          </button>
                        )}
                      </div>
                    </td>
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
        title={editing ? 'Editar punto de venta' : 'Nuevo punto de venta'}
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
              form="pdv-form"
              disabled={saving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
            >
              {saving ? 'Guardando...' : 'Guardar'}
            </button>
          </>
        }
      >
        <form id="pdv-form" onSubmit={handleSave} className="space-y-4">
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Número *</label>
            <input
              type="number"
              min="1"
              max="99999"
              required
              value={numero}
              onChange={(e) => setNumero(e.target.value)}
              placeholder="Ej: 1"
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Sucursal / nombre *</label>
            <input
              type="text"
              required
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
              placeholder="Ej: Casa central o tienda web"
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Domicilio comercial</label>
            <input
              type="text"
              value={domicilioComercial}
              onChange={(e) => setDomicilioComercial(e.target.value)}
              placeholder="Ej: Av. San Martín 1200, Mendoza"
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <div>
            <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Modalidad ARCA</label>
            <Select
              value={tipoEmision}
              onChange={setTipoEmision}
              options={modalidadOptions}
            />
          </div>
        </form>
      </Modal>

      <ConfirmModal
        open={deleteTarget !== null}
        onClose={() => !deleting && setDeleteTarget(null)}
        loading={deleting}
        onConfirm={async () => {
          if (!deleteTarget) return;
          setDeleting(true);
          try {
            await puntosVentaApi.eliminar(deleteTarget.id);
            toast.success('Punto de venta desactivado');
            setDeleteTarget(null);
            load();
          } catch (e) {
            toast.error('Error al desactivar', e instanceof Error ? e.message : undefined);
          } finally {
            setDeleting(false);
          }
        }}
        tone="danger"
        title="Desactivar punto de venta"
        confirmLabel="Desactivar"
        description={
          <>
            ¿Confirmás la baja de <strong>{formatPtoVta(deleteTarget?.numero)} · {deleteTarget?.descripcion}</strong>?
          </>
        }
      />
    </motion.div>
  );
}
