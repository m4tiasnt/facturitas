import React, { useCallback, useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { motion } from 'motion/react';
import {
  BookOpen,
  Pencil,
  Plus,
  RotateCcw,
  Search,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { catalogosApi, clientesApi } from '../api/client';
import type { ClienteDetalle, CondicionIva, ListaPrecio } from '../types';
import { formatARS, formatCuit, validateCuitCuil } from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { ConfirmModal, Modal } from '../components/ui/Modal';
import { CopyButton } from '../components/ui/CopyButton';
import { CuitValidationHint } from '../components/ui/CuitValidationHint';
import { EmptyState, Pagination } from '../components/ui/Pagination';

export function ClientesPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();
  const { perms } = useAuth();
  const toast = useToast();

  const [search, setSearch] = useState(searchParams.get('q') || '');
  const [debounced, setDebounced] = useState(search);
  const [incluirInactivos, setIncluirInactivos] = useState(false);
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<ClienteDetalle[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  const [condicionesIva, setCondicionesIva] = useState<CondicionIva[]>([]);
  const [listasPrecio, setListasPrecio] = useState<ListaPrecio[]>([]);

  // Form modal
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ClienteDetalle | null>(null);
  const [cuitCuil, setCuitCuil] = useState('');
  const [denominacion, setDenominacion] = useState('');
  const [condicionIvaId, setCondicionIvaId] = useState('');
  const [listaPrecioDefaultId, setListaPrecioDefaultId] = useState('');
  const [email, setEmail] = useState('');
  const [telefono, setTelefono] = useState('');
  const [celular, setCelular] = useState('');
  const [calle, setCalle] = useState('');
  const [numero, setNumero] = useState('');
  const [saving, setSaving] = useState(false);

  const [deleteTarget, setDeleteTarget] = useState<ClienteDetalle | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    Promise.all([catalogosApi.condicionesIva(), catalogosApi.listasPrecio()])
      .then(([ivas, listas]) => {
        setCondicionesIva(ivas);
        setListasPrecio(listas);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    const qParam = searchParams.get('q') || '';
    if (qParam) {
      setSearch(qParam);
      setDebounced(qParam.trim());
      setPage(0);
    }
  }, [searchParams]);

  useEffect(() => {
    const t = setTimeout(() => {
      setDebounced(search.trim());
      setPage(0);
    }, 220);
    return () => clearTimeout(t);
  }, [search]);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const res = await clientesApi.listar({
        busqueda: debounced || undefined,
        incluirInactivos,
        pagina: page,
        tamanio: 20,
      });
      setRows(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
    } catch (err) {
      toast.error('Error al cargar clientes', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [debounced, incluirInactivos, page, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const openNew = () => {
    setEditing(null);
    setCuitCuil('');
    setDenominacion('');
    setCondicionIvaId('');
    setListaPrecioDefaultId('');
    setEmail('');
    setTelefono('');
    setCelular('');
    setCalle('');
    setNumero('');
    setModalOpen(true);
  };

  const openEdit = (c: ClienteDetalle) => {
    setEditing(c);
    setCuitCuil(c.cuitCuil);
    setDenominacion(c.denominacion);
    setCondicionIvaId(c.condicionIvaId ? String(c.condicionIvaId) : '');
    setListaPrecioDefaultId(c.listaPrecioDefaultId ? String(c.listaPrecioDefaultId) : '');
    setEmail(c.contacto?.email ?? '');
    setTelefono(c.contacto?.telefono ?? '');
    setCelular(c.contacto?.celular ?? '');
    setCalle(c.domicilio?.nombreCalle ?? '');
    setNumero(c.domicilio?.numeroCalle ?? '');
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!denominacion.trim() || !cuitCuil.trim()) {
      toast.warning('Completá razón social y CUIT/CUIL');
      return;
    }
    const cuitCheck = validateCuitCuil(cuitCuil, { allowDni: true });
    if (cuitCheck.status === 'invalid' || cuitCheck.status === 'incomplete') {
      toast.warning(cuitCheck.message || 'CUIT/CUIL inválido o incompleto');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        cuitCuil: cuitCuil.replace(/\D/g, ''),
        denominacion: denominacion.trim(),
        condicionIvaId: condicionIvaId ? Number(condicionIvaId) : null,
        listaPrecioDefaultId: listaPrecioDefaultId ? Number(listaPrecioDefaultId) : null,
        contacto:
          email || telefono || celular
            ? {
                email: email.trim() || null,
                telefono: telefono.trim() || null,
                celular: celular.trim() || null,
              }
            : null,
        domicilio:
          calle || numero
            ? {
                nombreCalle: calle.trim() || null,
                numeroCalle: numero.trim() || null,
              }
            : null,
      };
      if (editing) {
        await clientesApi.actualizar(editing.id, payload);
        toast.success('Cliente actualizado');
      } else {
        await clientesApi.crear(payload);
        toast.success('Cliente creado');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error('No se pudo guardar el cliente', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setBusy(true);
    try {
      await clientesApi.eliminar(deleteTarget.id);
      toast.success('Cliente dado de baja');
      setDeleteTarget(null);
      load();
    } catch (err) {
      toast.error('No se pudo dar de baja', err instanceof Error ? err.message : undefined);
    } finally {
      setBusy(false);
    }
  };

  const handleRestore = async (id: number) => {
    try {
      await clientesApi.restaurar(id);
      toast.success('Cliente restaurado');
      load();
    } catch (err) {
      toast.error('No se pudo restaurar', err instanceof Error ? err.message : undefined);
    }
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
      className="space-y-5"
    >
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">Clientes</h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Directorio completo con condición fiscal, lista de precios habitual y saldo de cuenta corriente.
          </p>
        </div>
        {perms.canManageClients && (
          <button
            type="button"
            onClick={openNew}
            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542]"
          >
            <Plus className="h-4 w-4" />
            Nuevo cliente
          </button>
        )}
      </div>

      {/* Filters */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="relative w-full sm:w-[340px]">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Razón social, CUIT o email..."
            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white pl-9 pr-8 text-[13px] focus:border-[#0F6B54] focus:outline-none"
          />
          {search && (
            <button
              type="button"
              onClick={() => setSearch('')}
              aria-label="Limpiar búsqueda"
              className="absolute right-2 top-1/2 -translate-y-1/2 text-[#65766F] hover:text-[#111A17]"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
        </div>

        <label className="inline-flex cursor-pointer items-center gap-2 text-[13px] text-[#41514B]">
          <input
            type="checkbox"
            checked={incluirInactivos}
            onChange={(e) => {
              setIncluirInactivos(e.target.checked);
              setPage(0);
            }}
            className="h-4 w-4 rounded accent-[#0F6B54]"
          />
          Mostrar dados de baja
        </label>
      </div>

      {/* Table */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[780px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="px-4 py-3">Cliente</th>
                <th className="px-3 py-3">CUIT / CUIL</th>
                <th className="px-3 py-3">Condición IVA</th>
                <th className="px-3 py-3">Lista habitual</th>
                <th className="px-3 py-3 text-right">Saldo cta. cte.</th>
                <th className="table-sticky-right bg-[#F9FAF8] px-4 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 6 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={6} className="px-4 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={6}>
                    <EmptyState
                      icon={<Users className="h-6 w-6" />}
                      title="No encontramos clientes"
                      description={
                        perms.canManageClients
                          ? 'Creá tu primer cliente o ajustá el término de búsqueda.'
                          : 'No hay clientes que coincidan con la búsqueda.'
                      }
                      action={
                        perms.canManageClients ? (
                          <button
                            type="button"
                            onClick={openNew}
                            className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white"
                          >
                            <Plus className="h-4 w-4" />
                            Nuevo cliente
                          </button>
                        ) : undefined
                      }
                    />
                  </td>
                </tr>
              ) : (
                rows.map((c) => (
                  <tr key={c.id} className={c.activo ? 'bg-white hover:bg-[#F9FAF8]' : 'bg-[#F9FAF8]/60 opacity-65'}>
                    <td className="px-4 py-3.5">
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-[#111A17] text-[13.5px]">{c.denominacion}</span>
                        {!c.activo && (
                          <span className="rounded-full border border-[#FECACA] bg-[#FEF2F2] px-2 py-0.5 text-[10.5px] font-semibold text-[#B91C1C]">
                            Inactivo
                          </span>
                        )}
                      </div>
                      {c.contacto?.email && (
                        <div className="text-[11.5px] text-[#65766F]">{c.contacto.email}</div>
                      )}
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5">
                      <div className="inline-flex items-center gap-1 text-[13px] text-[#41514B] tabular">
                        <span>{formatCuit(c.cuitCuil)}</span>
                        <CopyButton value={c.cuitCuil} />
                      </div>
                    </td>
                    <td className="px-3 py-3.5 text-[13px] text-[#41514B]">
                      {c.condicionIvaDenominacion ?? '—'}
                    </td>
                    <td className="px-3 py-3.5 text-[13px] text-[#65766F]">
                      {c.listaPrecioDefaultDenominacion ?? 'General'}
                    </td>
                    <td className="whitespace-nowrap px-3 py-3.5 text-right">
                      <button
                        type="button"
                        onClick={() => navigate(`/cobros?clienteId=${c.id}`)}
                        className={`text-[13.5px] font-semibold tabular hover:underline ${
                          Number(c.saldoCuentaCorriente) > 0 ? 'text-[#B45309]' : 'text-[#65766F]'
                        }`}
                      >
                        {formatARS(c.saldoCuentaCorriente)}
                      </button>
                    </td>
                    <td className="table-sticky-right bg-inherit px-4 py-3.5 text-right">
                      <div className="inline-flex items-center gap-1">
                        <button
                          type="button"
                          title="Ver cuenta corriente"
                          onClick={() => navigate(`/cobros?clienteId=${c.id}`)}
                          className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#0F6B54]"
                        >
                          <BookOpen className="h-4 w-4" />
                        </button>
                        {perms.canManageClients && (c.activo ? (
                          <>
                            <button
                              type="button"
                              title="Editar"
                              onClick={() => openEdit(c)}
                              className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                            >
                              <Pencil className="h-4 w-4" />
                            </button>
                            <button
                              type="button"
                              title="Dar de baja"
                              onClick={() => setDeleteTarget(c)}
                              className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#FEF2F2] hover:text-[#B91C1C]"
                            >
                              <Trash2 className="h-4 w-4" />
                            </button>
                          </>
                        ) : (
                          <button
                            type="button"
                            title="Restaurar"
                            onClick={() => handleRestore(c.id)}
                            className="inline-flex items-center gap-1 rounded-lg border border-[#B5DFD2] bg-[#EBF7F3] px-2.5 py-1 text-[12px] font-semibold text-[#0B5542]"
                          >
                            <RotateCcw className="h-3.5 w-3.5" />
                            Restaurar
                          </button>
                        ))}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <Pagination
          page={page}
          totalPages={totalPages}
          totalElements={totalElements}
          pageSize={20}
          onPageChange={setPage}
        />
      </div>

      {/* Create / Edit Modal */}
      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? 'Editar cliente' : 'Nuevo cliente'}
        size="md"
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
              form="cliente-form"
              disabled={saving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
            >
              {saving ? 'Guardando...' : 'Guardar cliente'}
            </button>
          </>
        }
      >
        <form id="cliente-form" onSubmit={handleSave} className="space-y-4">
          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Razón social / nombre *
              </label>
              <input
                type="text"
                required
                value={denominacion}
                onChange={(e) => setDenominacion(e.target.value)}
                placeholder="Ej: Distribuidora Norte S.R.L."
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                CUIT / CUIL / DNI *
              </label>
              <input
                type="text"
                required
                value={cuitCuil}
                onChange={(e) => setCuitCuil(e.target.value)}
                placeholder="30-71589234-9"
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
              />
              <CuitValidationHint value={cuitCuil} allowDni />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Condición frente al IVA
              </label>
              <Select
                value={condicionIvaId}
                onChange={setCondicionIvaId}
                placeholder="Sin especificar"
                options={[
                  { value: '', label: 'Sin especificar' },
                  ...condicionesIva.map((c) => ({ value: String(c.id), label: c.denominacion })),
                ]}
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                Lista de precios habitual
              </label>
              <Select
                value={listaPrecioDefaultId}
                onChange={setListaPrecioDefaultId}
                placeholder="Usar lista por defecto"
                options={[
                  { value: '', label: 'Usar lista por defecto' },
                  ...listasPrecio.map((l) => ({ value: String(l.id), label: l.denominacion })),
                ]}
              />
            </div>
          </div>

          <div className="border-t border-[#E2E6DF] pt-4">
            <div className="mb-2.5 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
              Contacto y domicilio (opcional)
            </div>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <div>
                <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Email</label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="contacto@empresa.com"
                  className="h-10 w-full rounded-lg border border-[#E2E6DF] px-3 text-[13px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Celular / WhatsApp</label>
                <input
                  type="text"
                  value={celular}
                  onChange={(e) => setCelular(e.target.value)}
                  placeholder="11 6666-5678"
                  className="h-10 w-full rounded-lg border border-[#E2E6DF] px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Teléfono fijo</label>
                <input
                  type="text"
                  value={telefono}
                  onChange={(e) => setTelefono(e.target.value)}
                  placeholder="11 5555-1234"
                  className="h-10 w-full rounded-lg border border-[#E2E6DF] px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
            </div>
            <div className="mt-3 grid grid-cols-3 gap-3">
              <div className="col-span-2">
                <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Calle</label>
                <input
                  type="text"
                  value={calle}
                  onChange={(e) => setCalle(e.target.value)}
                  placeholder="Ej: Av. Santa Fe"
                  className="h-10 w-full rounded-lg border border-[#E2E6DF] px-3 text-[13px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1 block text-[12px] font-medium text-[#41514B]">Altura</label>
                <input
                  type="text"
                  value={numero}
                  onChange={(e) => setNumero(e.target.value)}
                  placeholder="1420"
                  className="h-10 w-full rounded-lg border border-[#E2E6DF] px-3 text-[13px] tabular focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
            </div>
          </div>
        </form>
      </Modal>

      <ConfirmModal
        open={deleteTarget !== null}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        loading={busy}
        tone="danger"
        title="Dar de baja cliente"
        confirmLabel="Dar de baja"
        description={
          <>
            ¿Confirmás la baja de <strong>{deleteTarget?.denominacion}</strong>? Sus comprobantes históricos se
            conservan y podés restaurarlo en cualquier momento.
          </>
        }
      />
    </motion.div>
  );
}
