import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom';
import { AnimatePresence, motion } from 'motion/react';
import {
  Building2,
  ChevronsUpDown,
  ClipboardList,
  Eye,
  FilePlus2,
  FileText,
  FlaskConical,
  KeyRound,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  Search,
  Settings,
  ShieldAlert,
  SlidersHorizontal,
  UserCog,
  Users,
  Wallet,
  X,
} from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { useUnsavedChanges } from '../../context/UnsavedChangesContext';
import { authApi } from '../../api/client';
import { rolShortLabel } from '../../utils/permissions';
import { formatCuit, isMacPlatform } from '../../utils/format';
import { hasOpenOverlay, registerEscapeHandler } from '../../utils/overlayStack';
import { BrandLogo } from '../ui/BrandLogo';
import { ConfirmModal, Modal } from '../ui/Modal';
import { CommandPalette } from './CommandPalette';
import { isDemoEnvironment, isDemoProtectedUser } from '../../features/demo/demoAccounts';

const IS_MAC = isMacPlatform();

interface NavItem {
  to: string;
  label: string;
  icon: React.ReactNode;
  end?: boolean;
}

export function AppShell() {
  const { user, perms, configSistema, configEmisor, logout } = useAuth();
  const toast = useToast();
  const { hasUnsaved, sourceLabel, setUnsaved } = useUnsavedChanges();
  const navigate = useNavigate();
  const location = useLocation();

  const [paletteOpen, setPaletteOpen] = useState(false);
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const [logoutConfirmOpen, setLogoutConfirmOpen] = useState(false);
  const [changePassOpen, setChangePassOpen] = useState(false);
  const [claveActual, setClaveActual] = useState('');
  const [claveNueva, setClaveNueva] = useState('');
  const [claveConfirm, setClaveConfirm] = useState('');
  const [changingPass, setChangingPass] = useState(false);
  const [pendingNavPath, setPendingNavPath] = useState<string | null>(null);
  const desktopUserMenuRef = useRef<HTMLDivElement>(null);
  const mobileUserMenuRef = useRef<HTMLDivElement>(null);

  const requestNavigate = useCallback(
    (to: string, e?: React.MouseEvent) => {
      const targetUrl = to.startsWith('/') ? to : `/${to}`;
      const currentFull = `${location.pathname}${location.search}`;
      if (targetUrl === currentFull || (targetUrl === location.pathname && !location.search)) return;
      if (hasUnsaved) {
        e?.preventDefault();
        setPendingNavPath(to);
        return;
      }
      if (!e) navigate(to);
    },
    [hasUnsaved, location.pathname, location.search, navigate]
  );

  useEffect(() => {
    setMobileMenuOpen(false);
    setUserMenuOpen(false);
  }, [location.pathname]);

  useEffect(() => {
    if (!mobileMenuOpen) return;
    return registerEscapeHandler(() => setMobileMenuOpen(false));
  }, [mobileMenuOpen]);

  useEffect(() => {
    const onDown = (e: MouseEvent) => {
      const target = e.target as Node;
      const insideDesktop = desktopUserMenuRef.current?.contains(target) ?? false;
      const insideMobile = mobileUserMenuRef.current?.contains(target) ?? false;
      if (!insideDesktop && !insideMobile) {
        setUserMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', onDown);
    return () => document.removeEventListener('mousedown', onDown);
  }, []);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault();
        setPaletteOpen((v) => !v);
        return;
      }
      if (!perms.canEmitDocuments || hasOpenOverlay()) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      const editable = (e.target as HTMLElement | null)?.isContentEditable;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT' || editable) return;
      if (!e.metaKey && !e.ctrlKey && !e.altKey && !e.shiftKey && e.key.toLowerCase() === 'n') {
        e.preventDefault();
        requestNavigate('/comprobantes/nuevo');
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [requestNavigate, perms.canEmitDocuments]);

  const operacionItems: NavItem[] = [
    { to: '/', label: 'Inicio', icon: <LayoutDashboard className="h-[17px] w-[17px]" />, end: true },
    { to: '/comprobantes', label: 'Comprobantes', icon: <FileText className="h-[17px] w-[17px]" /> },
    { to: '/presupuestos', label: 'Presupuestos', icon: <ClipboardList className="h-[17px] w-[17px]" /> },
    { to: '/cobros', label: 'Cobranzas', icon: <Wallet className="h-[17px] w-[17px]" /> },
  ];

  const catalogoItems: NavItem[] = [
    { to: '/clientes', label: 'Clientes', icon: <Users className="h-[17px] w-[17px]" /> },
    { to: '/articulos', label: 'Artículos y stock', icon: <Package className="h-[17px] w-[17px]" /> },
    { to: '/catalogos', label: 'Listas y catálogos', icon: <SlidersHorizontal className="h-[17px] w-[17px]" /> },
  ];

  const adminItems: NavItem[] = [
    ...(perms.canViewAudit
      ? [{ to: '/auditoria', label: 'Auditoría', icon: <ShieldAlert className="h-[17px] w-[17px]" /> }]
      : []),
    ...(perms.canAdminSystem
      ? [
          { to: '/puntos-venta', label: 'Puntos de venta', icon: <Building2 className="h-[17px] w-[17px]" /> },
          { to: '/usuarios', label: 'Usuarios', icon: <UserCog className="h-[17px] w-[17px]" /> },
          { to: '/configuracion', label: 'Configuración fiscal', icon: <Settings className="h-[17px] w-[17px]" /> },
        ]
      : []),
  ];

  const modoArca = (configEmisor?.modoArca ?? configSistema?.modoArca ?? '').toUpperCase();
  const showEnvBadge = modoArca === 'SIMULACION' || modoArca === 'HOMOLOGACION';
  const isDemo = isDemoEnvironment(configSistema);
  const isProtectedDemoUser = isDemo && isDemoProtectedUser(user?.usuario);

  const initials =
    `${user?.nombre?.[0] ?? ''}${user?.apellido?.[0] ?? ''}`.toUpperCase() ||
    user?.usuario?.slice(0, 2).toUpperCase() ||
    'US';

  const hasStoredDraft = (() => {
    if (!user?.id) return false;
    try {
      return Boolean(localStorage.getItem(`facturitas_draft_nuevo_${user.id}`));
    } catch {
      return false;
    }
  })();

  const confirmPendingNav = () => {
    const dest = pendingNavPath;
    setPendingNavPath(null);
    setUnsaved(false);
    if (dest) navigate(dest);
  };

  const handleChangeOwnPassword = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!claveActual || claveNueva.length < 6) {
      toast.warning('La nueva contraseña debe tener al menos 6 caracteres');
      return;
    }
    if (claveNueva !== claveConfirm) {
      toast.warning('Las contraseñas nuevas no coinciden');
      return;
    }
    setChangingPass(true);
    try {
      await authApi.cambiarClave(claveActual, claveNueva);
      toast.success('Contraseña actualizada');
      setChangePassOpen(false);
      setClaveActual('');
      setClaveNueva('');
      setClaveConfirm('');
    } catch (err) {
      toast.error('No se pudo cambiar la contraseña', err instanceof Error ? err.message : undefined);
    } finally {
      setChangingPass(false);
    }
  };

  const confirmLogout = () => {
    setLogoutConfirmOpen(false);
    setUserMenuOpen(false);
    setUnsaved(false);
    if (user?.id) {
      try {
        localStorage.removeItem(`facturitas_draft_nuevo_${user.id}`);
      } catch {
        // ignore
      }
    }
    logout();
    toast.info('Sesión cerrada', 'Podés volver a ingresar cuando quieras.');
    navigate('/login', { replace: true });
  };

  const renderNavGroup = (title: string, items: NavItem[], layoutPrefix: string) => (
    <div className="mb-5">
      <div className="mb-1.5 px-3 text-[11px] font-semibold uppercase tracking-[0.08em] text-[#93ABA2]">
        {title}
      </div>
      <div className="space-y-0.5">
        {items.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.end}
            onClick={(e) => requestNavigate(item.to, e)}
            className="relative block rounded-xl"
          >
            {({ isActive }) => (
              <div
                className={`relative flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13.5px] font-medium transition-colors ${
                  isActive
                    ? 'text-[#FFFFFF]'
                    : 'text-[#C6D5CF] hover:bg-[#1B332C]/70 hover:text-[#F2F5F3]'
                }`}
              >
                {isActive && (
                  <motion.div
                    layoutId={`${layoutPrefix}-active-pill`}
                    transition={{ type: 'spring', stiffness: 420, damping: 34 }}
                    className="absolute inset-0 rounded-xl bg-[#1B332C] ring-1 ring-[#2B4F43]"
                  />
                )}
                <span className={`relative z-10 ${isActive ? 'text-[#5FD1A8]' : 'text-[#93ABA2]'}`}>
                  {item.icon}
                </span>
                <span className="relative z-10 truncate">{item.label}</span>
              </div>
            )}
          </NavLink>
        ))}
      </div>
    </div>
  );

  const sidebarContent = (layoutPrefix: string) => (
    <div className="flex h-full flex-col bg-[#132520] text-[#F2F5F3]">
      <div className="flex items-center justify-between px-4 pb-4 pt-5">
        <Link
          to="/"
          onClick={(e) => requestNavigate('/', e)}
          className="flex items-center gap-2 rounded-lg focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#5FD1A8]"
        >
          <BrandLogo variant="light" size="md" />
        </Link>
        <button
          type="button"
          onClick={() => setMobileMenuOpen(false)}
          aria-label="Cerrar menú"
          className="rounded-lg p-1.5 text-[#93ABA2] hover:bg-[#1B332C] hover:text-white lg:hidden"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      {perms.canEmitDocuments && (
        <div className="px-3 pb-4">
          <Link
            to="/comprobantes/nuevo"
            onClick={(e) => requestNavigate('/comprobantes/nuevo', e)}
            className="flex h-10 w-full items-center justify-center gap-2 rounded-xl bg-[#0F6B54] px-3.5 text-[13.5px] font-semibold text-white shadow-sm transition hover:bg-[#138266] active:scale-[0.99]"
          >
            <FilePlus2 className="h-4 w-4" />
            <span>Nuevo comprobante</span>
          </Link>
        </div>
      )}

      <nav className="rail-scroll flex-1 overflow-y-auto px-3 pb-4" aria-label="Navegación principal">
        {renderNavGroup('Operación', operacionItems, layoutPrefix)}
        {renderNavGroup('Catálogo', catalogoItems, layoutPrefix)}
        {adminItems.length > 0 && renderNavGroup(perms.canAdminSystem ? 'Administración' : 'Control', adminItems, layoutPrefix)}
      </nav>

      <div ref={layoutPrefix === 'desktop-rail' ? desktopUserMenuRef : mobileUserMenuRef} className="relative border-t border-[#244037] p-3">
        {showEnvBadge && (
          <div className="mb-2.5 flex items-center gap-2 rounded-lg border border-[#3E3A24] bg-[#24261B] px-2.5 py-2 text-[11.5px] text-[#FCD34D]">
            <FlaskConical className="h-3.5 w-3.5 shrink-0 text-[#FBBF24]" />
            <span className="truncate font-medium">
              {modoArca === 'SIMULACION' ? 'Simulación · Sin CAE real' : 'Homologación · Pruebas ARCA'}
            </span>
          </div>
        )}

        <AnimatePresence>
          {userMenuOpen && (
            <motion.div
              initial={{ opacity: 0, y: 6, scale: 0.97 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 6, scale: 0.97 }}
              transition={{ duration: 0.14, ease: [0.16, 1, 0.3, 1] }}
              className="absolute bottom-[68px] left-3 right-3 z-50 overflow-hidden rounded-xl border border-[#2B4F43] bg-[#182F28] p-2 text-[#F2F5F3] shadow-2xl shadow-black/40"
            >
              {configEmisor?.razonSocial && (
                <div className="border-b border-[#244037] px-2.5 pb-2.5 pt-1.5">
                  <div className="text-[10.5px] font-semibold uppercase tracking-wider text-[#93ABA2]">
                    Emisor fiscal
                  </div>
                  <div className="mt-0.5 truncate text-[12.5px] font-semibold text-white">
                    {configEmisor.razonSocial}
                  </div>
                  <div className="text-[11.5px] text-[#93ABA2] tabular">
                    CUIT {formatCuit(configEmisor.cuit)}
                  </div>
                </div>
              )}

              <div className="mt-1 space-y-0.5">
                {perms.canAdminSystem && (
                  <button
                    type="button"
                    onClick={() => {
                      setUserMenuOpen(false);
                      requestNavigate('/configuracion');
                    }}
                    className="flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-left text-[12.5px] text-[#DCE6E1] transition hover:bg-[#244037] hover:text-white"
                  >
                    <Settings className="h-3.5 w-3.5 text-[#93ABA2]" />
                    Configuración fiscal
                  </button>
                )}
                <button
                  type="button"
                  disabled={isProtectedDemoUser}
                  title={
                    isProtectedDemoUser
                      ? 'Las contraseñas de las cuentas de prueba están protegidas en modo demostración'
                      : undefined
                  }
                  onClick={() => {
                    if (isProtectedDemoUser) return;
                    setUserMenuOpen(false);
                    setClaveActual('');
                    setClaveNueva('');
                    setClaveConfirm('');
                    setChangePassOpen(true);
                  }}
                  className={`flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-left text-[12.5px] transition ${
                    isProtectedDemoUser
                      ? 'cursor-not-allowed text-[#93ABA2]/60'
                      : 'text-[#DCE6E1] hover:bg-[#244037] hover:text-white'
                  }`}
                >
                  <KeyRound className="h-3.5 w-3.5 text-[#93ABA2]" />
                  <span>Cambiar contraseña</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setUserMenuOpen(false);
                    setLogoutConfirmOpen(true);
                  }}
                  className="flex w-full items-center gap-2 rounded-lg px-2.5 py-2 text-left text-[12.5px] font-medium text-[#FCA5A5] transition hover:bg-[#3A2022]"
                >
                  <LogOut className="h-3.5 w-3.5" />
                  Cerrar sesión
                </button>
              </div>
            </motion.div>
          )}
        </AnimatePresence>

        <button
          type="button"
          onClick={() => setUserMenuOpen((v) => !v)}
          className="flex w-full items-center justify-between gap-2 rounded-xl bg-[#1B332C]/85 px-2.5 py-2 text-left transition hover:bg-[#224037]"
        >
          <div className="flex min-w-0 items-center gap-2.5">
            <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-[#0F6B54] text-[12px] font-bold text-white">
              {initials}
            </div>
            <div className="min-w-0">
              <div className="truncate text-[12.5px] font-semibold text-[#F2F5F3]">
                {user?.nombre} {user?.apellido}
              </div>
              <div className="truncate text-[11px] text-[#93ABA2]">{rolShortLabel(user?.rol)}</div>
            </div>
          </div>
          <ChevronsUpDown className="h-4 w-4 shrink-0 text-[#93ABA2]" />
        </button>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-[#F5F6F3] text-[#111A17]">
      <aside className="fixed inset-y-0 left-0 z-30 hidden w-[244px] shrink-0 lg:block">
        {sidebarContent('desktop-rail')}
      </aside>

      <AnimatePresence>
        {mobileMenuOpen && (
          <div className="fixed inset-0 z-50 flex lg:hidden">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              onClick={() => setMobileMenuOpen(false)}
              className="fixed inset-0 bg-[#111A17]/50 backdrop-blur-[1.5px]"
            />
            <motion.aside
              role="dialog"
              aria-modal="true"
              aria-label="Menú de navegación"
              initial={{ x: '-100%' }}
              animate={{ x: 0 }}
              exit={{ x: '-100%' }}
              transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
              className="relative z-10 w-[264px] max-w-[82vw] shadow-2xl"
            >
              {sidebarContent('mobile-rail')}
            </motion.aside>
          </div>
        )}
      </AnimatePresence>

      <div className="flex min-w-0 flex-1 flex-col lg:pl-[244px]">
        <header className="sticky top-0 z-20 flex h-14 items-center justify-between gap-3 border-b border-[#E2E6DF] bg-white/92 px-4 backdrop-blur-md sm:px-6 lg:px-8">
          <div className="flex min-w-0 items-center gap-3">
            <button
              type="button"
              onClick={() => setMobileMenuOpen(true)}
              aria-label="Abrir menú"
              className="rounded-lg p-1.5 text-[#41514B] hover:bg-[#F5F6F3] lg:hidden"
            >
              <Menu className="h-5 w-5" />
            </button>

            <button
              type="button"
              onClick={() => setPaletteOpen(true)}
              className="group flex h-9 w-full min-w-[200px] items-center justify-between gap-3 rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3 text-[13px] text-[#65766F] transition hover:border-[#C5CCC0] hover:bg-white sm:w-[300px]"
            >
              <span className="flex items-center gap-2 whitespace-nowrap">
                <Search className="h-3.5 w-3.5 shrink-0 text-[#65766F] group-hover:text-[#0F6B54]" />
                <span>Buscar o ir a...</span>
              </span>
              <kbd className="hidden rounded border border-[#E2E6DF] bg-white px-1.5 py-0.5 text-[10.5px] font-medium text-[#65766F] sm:inline-block">
                {IS_MAC ? '⌘K' : 'Ctrl K'}
              </kbd>
            </button>
          </div>

          {perms.isReadOnly && (
            <span className="inline-flex items-center gap-1.5 rounded-full border border-[#BFDBFE] bg-[#EFF6FF] px-3 py-1 text-[11.5px] font-semibold text-[#1D4ED8]">
              <Eye className="h-3.5 w-3.5" />
              Modo solo lectura
            </span>
          )}
        </header>

        <main className="mx-auto w-full max-w-[1360px] flex-1 px-4 py-6 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>

      <CommandPalette
        open={paletteOpen}
        onClose={() => setPaletteOpen(false)}
        perms={perms}
        onNavigate={(path) => requestNavigate(path)}
      />

      <ConfirmModal
        open={pendingNavPath !== null}
        onClose={() => setPendingNavPath(null)}
        onConfirm={confirmPendingNav}
        tone="warning"
        title="¿Salir sin guardar?"
        confirmLabel="Salir sin guardar"
        cancelLabel="Seguir editando"
        description={
          sourceLabel === 'Nuevo comprobante' ? (
            <>
              Tenés cambios sin guardar en Nuevo comprobante. Tu borrador local queda guardado en este
              navegador para recuperarlo cuando vuelvas.
            </>
          ) : (
            <>
              Tenés cambios sin guardar{sourceLabel ? ` en ${sourceLabel}` : ''}. Si salís ahora, perderás
              las modificaciones no guardadas.
            </>
          )
        }
      />

      <Modal
        open={changePassOpen}
        onClose={() => !changingPass && setChangePassOpen(false)}
        title="Cambiar contraseña"
        subtitle={`Cuenta actual: @${user?.usuario ?? ''}`}
        size="sm"
        footer={
          <>
            <button
              type="button"
              disabled={changingPass}
              onClick={() => setChangePassOpen(false)}
              className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
            >
              Cancelar
            </button>
            <button
              type="submit"
              form="change-own-pass-form"
              disabled={changingPass}
              className="h-9 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-60"
            >
              {changingPass ? 'Guardando...' : 'Actualizar contraseña'}
            </button>
          </>
        }
      >
        <form id="change-own-pass-form" onSubmit={handleChangeOwnPassword} className="space-y-3.5">
          <div>
            <label htmlFor="own-pass-current" className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Contraseña actual</label>
            <input
              id="own-pass-current"
              type="password"
              autoComplete="current-password"
              required
              autoFocus
              value={claveActual}
              onChange={(e) => setClaveActual(e.target.value)}
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <div>
            <label htmlFor="own-pass-new" className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
              Nueva contraseña (mínimo 6 caracteres)
            </label>
            <input
              id="own-pass-new"
              type="password"
              autoComplete="new-password"
              required
              minLength={6}
              value={claveNueva}
              onChange={(e) => setClaveNueva(e.target.value)}
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
          <div>
            <label htmlFor="own-pass-confirm" className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Confirmar nueva contraseña</label>
            <input
              id="own-pass-confirm"
              type="password"
              autoComplete="new-password"
              required
              minLength={6}
              value={claveConfirm}
              onChange={(e) => setClaveConfirm(e.target.value)}
              className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
            />
          </div>
        </form>
      </Modal>

      <ConfirmModal
        open={logoutConfirmOpen}
        onClose={() => setLogoutConfirmOpen(false)}
        onConfirm={confirmLogout}
        tone={hasUnsaved || hasStoredDraft ? 'warning' : 'brand'}
        title={hasUnsaved ? 'Tenés cambios sin guardar' : hasStoredDraft ? 'Hay un borrador local pendiente' : '¿Cerrar sesión?'}
        confirmLabel={hasUnsaved || hasStoredDraft ? 'Descartar y salir' : 'Cerrar sesión'}
        cancelLabel={hasUnsaved ? 'Seguir editando' : 'Cancelar'}
        description={
          hasUnsaved ? (
            <>
              Tenés cambios sin guardar{sourceLabel ? ` en ${sourceLabel}` : ''}. Si cerrás sesión ahora, se
              perderán.
            </>
          ) : hasStoredDraft ? (
            'Tenés un borrador guardado localmente en Nuevo comprobante. Si cerrás sesión ahora, se limpiará de este navegador.'
          ) : (
            'Vas a salir de tu cuenta actual en Facturitas.'
          )
        }
      />
    </div>
  );
}
