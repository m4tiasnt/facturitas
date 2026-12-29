import React, { useCallback, useEffect, useState } from 'react';
import { motion } from 'motion/react';
import {
  Check,
  Copy,
  Eye,
  KeyRound,
  Pencil,
  Plus,
  Search,
  Shield,
  ShieldCheck,
  Sparkles,
  UserCheck,
  X,
} from 'lucide-react';
import { catalogosApi, puntosVentaApi, usuariosApi } from '../api/client';
import type { ListaPrecio, PuntoVenta, RolUsuario, Usuario } from '../types';
import { formatPtoVta } from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { Select } from '../components/ui/Select';
import { Modal } from '../components/ui/Modal';
import { EmptyState, Pagination } from '../components/ui/Pagination';
import { isDemoEnvironment, isDemoProtectedUser } from '../features/demo/demoAccounts';

type RolFilter = 'TODOS' | RolUsuario;

const ROL_TABS: { key: RolFilter; label: string }[] = [
  { key: 'TODOS', label: 'Todos' },
  { key: 'ADMIN', label: 'Administradores' },
  { key: 'ENCARGADO', label: 'Encargados' },
  { key: 'FACTURADOR', label: 'Facturadores' },
  { key: 'CONTADOR', label: 'Contadores' },
];

const ROL_META: Record<RolUsuario, { label: string; scope: string; icon: React.ComponentType<{ className?: string }> }> = {
  ADMIN: {
    label: 'Administrador',
    scope: 'Acceso total, usuarios y configuración fiscal',
    icon: Shield,
  },
  ENCARGADO: {
    label: 'Encargado',
    scope: 'Operación, catálogo, stock, precios y notas de crédito',
    icon: ShieldCheck,
  },
  FACTURADOR: {
    label: 'Facturador',
    scope: 'Emite comprobantes, cobranzas y alta de clientes',
    icon: UserCheck,
  },
  CONTADOR: {
    label: 'Contador',
    scope: 'Solo lectura: finanzas, reportes y auditoría',
    icon: Eye,
  },
};

function generateTempPassword(): string {
  const words = ['Verde', 'Norte', 'Clave', 'Punto', 'Sol', 'Pino'];
  const word = words[Math.floor(Math.random() * words.length)];
  const num = 1000 + Math.floor(Math.random() * 8999);
  return `${word}${num}!`;
}

export function UsuariosPage() {
  const { user: currentUser, configSistema } = useAuth();
  const toast = useToast();
  const isDemo = isDemoEnvironment(configSistema);
  const [rolFilter, setRolFilter] = useState<RolFilter>('TODOS');
  const [search, setSearch] = useState('');
  const [debounced, setDebounced] = useState('');
  const [page, setPage] = useState(0);
  const [rows, setRows] = useState<Usuario[]>([]);
  const [totalElements, setTotalElements] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [loading, setLoading] = useState(true);

  const [pdvs, setPdvs] = useState<PuntoVenta[]>([]);
  const [listas, setListas] = useState<ListaPrecio[]>([]);

  // Create / Edit modal
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Usuario | null>(null);
  const editingProtectedDemo = Boolean(editing && isDemo && isDemoProtectedUser(editing.usuario));
  const [usuario, setUsuario] = useState('');
  const [clave, setClave] = useState('');
  const [nombre, setNombre] = useState('');
  const [apellido, setApellido] = useState('');
  const [email, setEmail] = useState('');
  const [rol, setRol] = useState<RolUsuario>('FACTURADOR');
  const [activo, setActivo] = useState(true);
  const [pdvDefId, setPdvDefId] = useState('');
  const [listaDefId, setListaDefId] = useState('');
  const [saving, setSaving] = useState(false);

  // Reset password modal
  const [resetTarget, setResetTarget] = useState<Usuario | null>(null);
  const [newPass, setNewPass] = useState('');
  const [copiedPass, setCopiedPass] = useState(false);
  const [resetting, setResetting] = useState(false);

  useEffect(() => {
    Promise.all([puntosVentaApi.listar(true), catalogosApi.listasPrecio()])
      .then(([p, l]) => {
        setPdvs(p);
        setListas(l);
      })
      .catch(() => {});
  }, []);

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
      const res = await usuariosApi.listar({
        busqueda: debounced || undefined,
        rol: rolFilter === 'TODOS' ? undefined : rolFilter,
        pagina: page,
        tamanio: 20,
      });
      setRows(res.contenido);
      setTotalElements(res.totalElementos);
      setTotalPages(res.totalPaginas);
    } catch (err) {
      toast.error('Error al cargar usuarios', err instanceof Error ? err.message : undefined);
    } finally {
      setLoading(false);
    }
  }, [debounced, rolFilter, page, toast]);

  useEffect(() => {
    load();
  }, [load]);

  const openNew = () => {
    setEditing(null);
    setUsuario('');
    setClave('');
    setNombre('');
    setApellido('');
    setEmail('');
    setRol('FACTURADOR');
    setActivo(true);
    setPdvDefId('');
    setListaDefId('');
    setModalOpen(true);
  };

  const openEdit = (u: Usuario) => {
    setEditing(u);
    setUsuario(u.usuario);
    setNombre(u.nombre);
    setApellido(u.apellido);
    setEmail(u.email ?? '');
    setRol(u.rol);
    setActivo(u.activo);
    setPdvDefId(u.puntoVentaDefaultId ? String(u.puntoVentaDefaultId) : '');
    setListaDefId(u.listaPrecioDefaultId ? String(u.listaPrecioDefaultId) : '');
    setModalOpen(true);
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editing) {
        await usuariosApi.actualizar(editing.id, {
          nombre: nombre.trim(),
          apellido: apellido.trim(),
          email: email.trim() || null,
          rol,
          activo,
          puntoVentaDefaultId: pdvDefId ? Number(pdvDefId) : null,
          listaPrecioDefaultId: listaDefId ? Number(listaDefId) : null,
        });
        toast.success('Usuario actualizado');
      } else {
        await usuariosApi.crear({
          usuario: usuario.trim(),
          clave,
          nombre: nombre.trim(),
          apellido: apellido.trim(),
          email: email.trim() || null,
          rol,
          activo: true,
          puntoVentaDefaultId: pdvDefId ? Number(pdvDefId) : null,
          listaPrecioDefaultId: listaDefId ? Number(listaDefId) : null,
        });
        toast.success('Usuario creado');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      toast.error('No se pudo guardar el usuario', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  const handleResetPass = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!resetTarget || newPass.length < 6) {
      toast.warning('La contraseña debe tener al menos 6 caracteres');
      return;
    }
    setResetting(true);
    try {
      await usuariosApi.resetearClave(resetTarget.id, newPass);
      toast.success('Contraseña actualizada', `Ya podés compartir la nueva clave con @${resetTarget.usuario}.`);
      setResetTarget(null);
      setNewPass('');
    } catch (err) {
      toast.error('Error al cambiar la contraseña', err instanceof Error ? err.message : undefined);
    } finally {
      setResetting(false);
    }
  };

  const copyNewPass = async () => {
    if (!newPass) return;
    try {
      await navigator.clipboard.writeText(newPass);
      setCopiedPass(true);
      setTimeout(() => setCopiedPass(false), 1800);
    } catch {
      // ignore
    }
  };

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22 }}
      className="space-y-5"
    >
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">Usuarios</h1>
          <p className="mt-0.5 text-[13.5px] text-[#65766F]">
            Cuentas del equipo, nivel de acceso y configuración predeterminada por operador.
          </p>
        </div>
        <button
          type="button"
          onClick={openNew}
          className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
        >
          <Plus className="h-4 w-4" />
          Nuevo usuario
        </button>
      </div>

      {/* Unified Role Filter Tabs + Search */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-[#E2E6DF] bg-white p-1">
          {ROL_TABS.map((t) => {
            const active = rolFilter === t.key;
            return (
              <button
                key={t.key}
                type="button"
                onClick={() => {
                  setRolFilter(t.key);
                  setPage(0);
                }}
                className={`relative rounded-lg px-3 py-1.5 text-[13px] font-medium transition-colors ${
                  active ? 'text-[#0B5542]' : 'text-[#65766F] hover:text-[#111A17]'
                }`}
              >
                {active && (
                  <motion.span
                    layoutId="usuarios-rol-pill"
                    transition={{ type: 'spring', stiffness: 450, damping: 35 }}
                    className="absolute inset-0 rounded-lg bg-[#EBF7F3] ring-1 ring-[#B5DFD2]"
                  />
                )}
                <span className="relative z-10">{t.label}</span>
              </button>
            );
          })}
        </div>

        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Nombre o usuario..."
            className="h-9 w-full rounded-lg border border-[#E2E6DF] bg-white pl-9 pr-8 text-[13px] focus:border-[#0F6B54] focus:outline-none"
          />
          {search && (
            <button
              type="button"
              onClick={() => setSearch('')}
              aria-label="Limpiar búsqueda"
              className="absolute right-2 top-1/2 -translate-y-1/2 text-[#65766F]"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
        </div>
      </div>

      {/* Tight, Scannable 4-Column Table */}
      <div className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white">
        <div className="table-scroll-container">
          <table className="w-full min-w-[740px] border-collapse text-left">
            <thead>
              <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                <th className="px-5 py-3">Usuario</th>
                <th className="px-3 py-3">Rol y alcance</th>
                <th className="px-3 py-3">Al facturar</th>
                <th className="px-5 py-3 text-right">Acciones</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#E2E6DF]/70">
              {loading ? (
                Array.from({ length: 4 }).map((_, i) => (
                  <tr key={i}>
                    <td colSpan={4} className="px-5 py-4">
                      <div className="h-4 animate-pulse rounded bg-[#F0F2EE]" />
                    </td>
                  </tr>
                ))
              ) : rows.length === 0 ? (
                <tr>
                  <td colSpan={4}>
                    <EmptyState
                      icon={<UserCheck className="h-6 w-6" />}
                      title="No encontramos usuarios"
                      description="Probá con otro filtro de rol o término de búsqueda."
                    />
                  </td>
                </tr>
              ) : (
                rows.map((u) => {
                  const pdv = pdvs.find((p) => p.id === u.puntoVentaDefaultId);
                  const lista = listas.find((l) => l.id === u.listaPrecioDefaultId);
                  const meta = ROL_META[u.rol] ?? ROL_META.FACTURADOR;
                  const RoleIcon = meta.icon;
                  const initials =
                    `${u.nombre?.[0] ?? ''}${u.apellido?.[0] ?? ''}`.toUpperCase() ||
                    u.usuario.slice(0, 2).toUpperCase();
                  const isProtectedDemo = isDemo && isDemoProtectedUser(u.usuario);

                  return (
                    <tr key={u.id} className={u.activo ? 'hover:bg-[#F9FAF8]' : 'bg-[#F9FAF8]/60 opacity-65'}>
                      <td className="px-5 py-3.5">
                        <div className="flex items-center gap-3">
                          <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-[#EDF2EE] text-[11.5px] font-bold text-[#132520]">
                            {initials}
                          </div>
                          <div className="min-w-0">
                            <div className="flex items-center gap-2">
                              <span className="truncate text-[13.5px] font-semibold text-[#111A17]">
                                {u.nombre} {u.apellido}
                              </span>
                              {!u.activo && (
                                <span className="rounded-full border border-[#FECACA] bg-[#FEF2F2] px-2 py-0.5 text-[10.5px] font-semibold text-[#B91C1C]">
                                  Inactivo
                                </span>
                              )}
                            </div>
                            <div className="truncate text-[12px] text-[#65766F]">
                              @{u.usuario}
                              {u.email ? ` · ${u.email}` : ''}
                            </div>
                          </div>
                        </div>
                      </td>
                      <td className="px-3 py-3.5">
                        <div className="inline-flex items-center gap-1.5 text-[13px] font-semibold text-[#111A17]">
                          <RoleIcon className="h-3.5 w-3.5 text-[#65766F]" />
                          {meta.label}
                        </div>
                        <div className="mt-0.5 text-[12px] text-[#65766F]">{meta.scope}</div>
                      </td>
                      <td className="px-3 py-3.5 text-[12.5px] text-[#41514B]">
                        {pdv || lista ? (
                          <div className="space-y-0.5">
                            {pdv && (
                              <div className="font-medium tabular">
                                PdV {formatPtoVta(pdv.numero)} · {pdv.descripcion}
                                {!pdv.activo && ' (inactivo)'}
                              </div>
                            )}
                            {lista && <div className="text-[#65766F]">{lista.denominacion}</div>}
                          </div>
                        ) : (
                          <span className="text-[#65766F]">Predeterminado</span>
                        )}
                      </td>
                      <td className="whitespace-nowrap px-5 py-3.5 text-right">
                        <div className="inline-flex items-center gap-1.5">
                          <button
                            type="button"
                            disabled={isProtectedDemo}
                            title={
                              isProtectedDemo
                                ? 'Las contraseñas de las cuentas de prueba están protegidas en modo demostración'
                                : 'Restablecer contraseña'
                            }
                            onClick={() => {
                              if (isProtectedDemo) return;
                              setResetTarget(u);
                              setNewPass('');
                              setCopiedPass(false);
                            }}
                            className={`inline-flex h-8 items-center gap-1 rounded-lg border border-[#E2E6DF] bg-white px-2.5 text-[12px] font-medium transition ${
                              isProtectedDemo
                                ? 'cursor-not-allowed text-[#65766F]/60 opacity-50'
                                : 'text-[#41514B] hover:border-[#C5CCC0] hover:bg-[#F9FAF8]'
                            }`}
                          >
                            <KeyRound className="h-3.5 w-3.5 text-[#65766F]" />
                            Clave
                          </button>
                          <button
                            type="button"
                            title="Editar usuario"
                            onClick={() => openEdit(u)}
                            className="rounded-lg p-1.5 text-[#65766F] hover:bg-[#F0F2EE] hover:text-[#111A17]"
                          >
                            <Pencil className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })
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

      <Modal
        open={modalOpen}
        onClose={() => !saving && setModalOpen(false)}
        title={editing ? `Editar usuario @${editing.usuario}` : 'Nuevo usuario'}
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
              form="user-form"
              disabled={saving}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
            >
              {saving ? 'Guardando...' : 'Guardar'}
            </button>
          </>
        }
      >
        <form id="user-form" onSubmit={handleSave} className="space-y-4">
          {!editing && (
            <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Usuario *</label>
                <input
                  type="text"
                  required
                  value={usuario}
                  onChange={(e) => setUsuario(e.target.value)}
                  className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Contraseña inicial *</label>
                <input
                  type="password"
                  required
                  minLength={6}
                  value={clave}
                  onChange={(e) => setClave(e.target.value)}
                  className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
            </div>
          )}

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Nombre *</label>
              <input
                type="text"
                required
                value={nombre}
                onChange={(e) => setNombre(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Apellido *</label>
              <input
                type="text"
                required
                value={apellido}
                onChange={(e) => setApellido(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Email</label>
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Rol</label>
              <Select
                value={rol}
                disabled={editing?.id === currentUser?.id || editingProtectedDemo}
                onChange={(v) => setRol(v as RolUsuario)}
                options={[
                  { value: 'FACTURADOR', label: 'Facturador', sublabel: 'Emite comprobantes, cobranzas y alta de clientes' },
                  { value: 'ENCARGADO', label: 'Encargado', sublabel: 'Operación, catálogo, stock, precios y notas de crédito' },
                  { value: 'CONTADOR', label: 'Contador (solo lectura)', sublabel: 'Resumen financiero, reportes y auditoría sin edición' },
                  { value: 'ADMIN', label: 'Administrador', sublabel: 'Acceso total, usuarios y configuración fiscal' },
                ]}
              />
            </div>
          </div>

          <div className="border-t border-[#E2E6DF] pt-4">
            <div className="mb-2.5 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
              Valores por defecto al facturar (opcional)
            </div>
            <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-[12.5px] font-medium text-[#41514B]">Punto de venta habitual</label>
                <Select
                  value={pdvDefId}
                  onChange={setPdvDefId}
                  options={[
                    { value: '', label: 'Usar predeterminado global' },
                    ...pdvs
                      .filter((p) => p.activo || String(p.id) === pdvDefId)
                      .map((p) => ({
                        value: String(p.id),
                        label: `${formatPtoVta(p.numero)} · ${p.descripcion}${p.activo ? '' : ' (inactivo)'}`,
                      })),
                  ]}
                />
              </div>
              <div>
                <label className="mb-1.5 block text-[12.5px] font-medium text-[#41514B]">Lista de precios habitual</label>
                <Select
                  value={listaDefId}
                  onChange={setListaDefId}
                  options={[
                    { value: '', label: 'Usar predeterminada global' },
                    ...listas.map((l) => ({ value: String(l.id), label: l.denominacion })),
                  ]}
                />
              </div>
            </div>
          </div>

          {editing && (
            <div>
              <label
                className={`inline-flex items-center gap-2 text-[13px] font-medium ${
                  editing.id === currentUser?.id || editingProtectedDemo
                    ? 'cursor-not-allowed text-[#65766F]'
                    : 'cursor-pointer text-[#111A17]'
                }`}
              >
                <input
                  type="checkbox"
                  checked={activo}
                  disabled={editing.id === currentUser?.id || editingProtectedDemo}
                  onChange={(e) => setActivo(e.target.checked)}
                  className="h-4 w-4 rounded accent-[#0F6B54]"
                />
                Usuario activo
              </label>
              {editing.id === currentUser?.id ? (
                <p className="mt-1 text-[11.5px] text-[#65766F]">
                  No podés cambiar tu propio rol ni desactivar tu cuenta activa.
                </p>
              ) : editingProtectedDemo ? (
                <p className="mt-1 text-[11.5px] text-[#65766F]">
                  En modo demostración no se puede cambiar el rol ni desactivar las cuentas de prueba.
                </p>
              ) : null}
            </div>
          )}
        </form>
      </Modal>

      <Modal
        open={resetTarget !== null}
        onClose={() => !resetting && setResetTarget(null)}
        title={`Restablecer contraseña de @${resetTarget?.usuario}`}
        subtitle="Asigná una clave temporal y compartila con el usuario; luego podrá cambiarla desde su perfil."
        size="sm"
        footer={
          <>
            <button
              type="button"
              onClick={() => setResetTarget(null)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="reset-pass-form"
              disabled={resetting}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
            >
              {resetting ? 'Actualizando...' : 'Guardar nueva clave'}
            </button>
          </>
        }
      >
        <form id="reset-pass-form" onSubmit={handleResetPass} className="space-y-3">
          <div className="flex items-center justify-between">
            <label className="text-[12.5px] font-semibold text-[#111A17]">
              Nueva contraseña (mínimo 6 caracteres)
            </label>
            <button
              type="button"
              onClick={() => {
                setNewPass(generateTempPassword());
                setCopiedPass(false);
              }}
              className="inline-flex items-center gap-1 text-[12px] font-medium text-[#0F6B54] hover:underline"
            >
              <Sparkles className="h-3 w-3" />
              Generar temporal
            </button>
          </div>
          <div className="flex items-center gap-2">
            <input
              type="text"
              required
              minLength={6}
              value={newPass}
              onChange={(e) => setNewPass(e.target.value)}
              placeholder="Ej: Norte4821!"
              className="mono-code h-[42px] flex-1 rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
            {newPass && (
              <button
                type="button"
                onClick={copyNewPass}
                title="Copiar clave"
                className="inline-flex h-[42px] items-center gap-1 rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3 text-[12px] font-medium text-[#41514B] hover:bg-white"
              >
                {copiedPass ? <Check className="h-4 w-4 text-[#047857]" /> : <Copy className="h-4 w-4" />}
              </button>
            )}
          </div>
        </form>
      </Modal>
    </motion.div>
  );
}
