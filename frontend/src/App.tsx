import React, { Suspense, lazy } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { MotionConfig } from 'motion/react';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { UnsavedChangesProvider } from './context/UnsavedChangesContext';
import { AppShell } from './components/layout/AppShell';

const LoginPage = lazy(() => import('./pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const DocumentoPublicoPage = lazy(() =>
  import('./pages/DocumentoPublicoPage').then((m) => ({ default: m.DocumentoPublicoPage }))
);
const DashboardPage = lazy(() => import('./pages/DashboardPage').then((m) => ({ default: m.DashboardPage })));
const ComprobantesPage = lazy(() => import('./pages/ComprobantesPage').then((m) => ({ default: m.ComprobantesPage })));
const NuevoComprobantePage = lazy(() =>
  import('./pages/NuevoComprobantePage').then((m) => ({ default: m.NuevoComprobantePage }))
);
const PresupuestosPage = lazy(() => import('./pages/PresupuestosPage').then((m) => ({ default: m.PresupuestosPage })));
const CobrosPage = lazy(() => import('./pages/CobrosPage').then((m) => ({ default: m.CobrosPage })));
const ClientesPage = lazy(() => import('./pages/ClientesPage').then((m) => ({ default: m.ClientesPage })));
const ArticulosPage = lazy(() => import('./pages/ArticulosPage').then((m) => ({ default: m.ArticulosPage })));
const CatalogosPage = lazy(() => import('./pages/CatalogosPage').then((m) => ({ default: m.CatalogosPage })));
const AuditoriaPage = lazy(() => import('./pages/AuditoriaPage').then((m) => ({ default: m.AuditoriaPage })));
const PuntosVentaPage = lazy(() => import('./pages/PuntosVentaPage').then((m) => ({ default: m.PuntosVentaPage })));
const UsuariosPage = lazy(() => import('./pages/UsuariosPage').then((m) => ({ default: m.UsuariosPage })));
const ConfiguracionPage = lazy(() =>
  import('./pages/ConfiguracionPage').then((m) => ({ default: m.ConfiguracionPage }))
);

function RouteFallback() {
  return (
    <div className="space-y-4 py-2">
      <div className="h-8 w-48 animate-pulse rounded-lg bg-[#E7EBE4]" />
      <div className="h-64 animate-pulse rounded-2xl border border-[#E2E6DF] bg-white" />
    </div>
  );
}

function FullscreenFallback({ waking = false }: { waking?: boolean }) {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center gap-3 bg-[#F5F6F3] px-6 text-center">
      <div className="h-7 w-7 animate-spin rounded-full border-2 border-[#E2E6DF] border-t-[#0F6B54]" />
      {waking && (
        <p className="max-w-xs text-[13px] leading-relaxed text-[#41514B]">
          Iniciando el servidor… En entornos demo puede demorar unos segundos la primera vez.
        </p>
      )}
    </div>
  );
}

function ProtectedRoute({ children }: { children: React.ReactNode }) {
  const { user, isLoading, isWakingServer } = useAuth();
  if (isLoading) return <FullscreenFallback waking={isWakingServer} />;
  if (!user) return <Navigate to="/login" replace />;
  return <>{children}</>;
}

function EmitRoute({ children }: { children: React.ReactNode }) {
  const { perms } = useAuth();
  if (!perms.canEmitDocuments) return <Navigate to="/comprobantes" replace />;
  return <>{children}</>;
}

function AuditRoute({ children }: { children: React.ReactNode }) {
  const { perms } = useAuth();
  if (!perms.canViewAudit) return <Navigate to="/" replace />;
  return <>{children}</>;
}

function AdminRoute({ children }: { children: React.ReactNode }) {
  const { isAdmin } = useAuth();
  if (!isAdmin) return <Navigate to="/" replace />;
  return <>{children}</>;
}

function LazyPage({ children }: { children: React.ReactNode }) {
  return <Suspense fallback={<RouteFallback />}>{children}</Suspense>;
}

export function App() {
  return (
    <MotionConfig reducedMotion="user">
      <AuthProvider>
        <ToastProvider>
          <UnsavedChangesProvider>
            <BrowserRouter>
              <Routes>
                <Route
                  path="/login"
                  element={
                    <Suspense fallback={<FullscreenFallback />}>
                      <LoginPage />
                    </Suspense>
                  }
                />
                <Route
                  path="/p/:token"
                  element={
                    <Suspense fallback={<FullscreenFallback />}>
                      <DocumentoPublicoPage kind="presupuesto" />
                    </Suspense>
                  }
                />
                <Route
                  path="/c/:token"
                  element={
                    <Suspense fallback={<FullscreenFallback />}>
                      <DocumentoPublicoPage kind="comprobante" />
                    </Suspense>
                  }
                />
                <Route
                  element={
                    <ProtectedRoute>
                      <AppShell />
                    </ProtectedRoute>
                  }
                >
                  <Route path="/" element={<LazyPage><DashboardPage /></LazyPage>} />
                  <Route path="/comprobantes" element={<LazyPage><ComprobantesPage /></LazyPage>} />
                  <Route
                    path="/comprobantes/nuevo"
                    element={
                      <EmitRoute>
                        <LazyPage><NuevoComprobantePage /></LazyPage>
                      </EmitRoute>
                    }
                  />
                  <Route
                    path="/comprobantes/:id/editar"
                    element={
                      <EmitRoute>
                        <LazyPage><NuevoComprobantePage /></LazyPage>
                      </EmitRoute>
                    }
                  />
                  <Route path="/facturas" element={<Navigate to="/comprobantes" replace />} />
                  <Route path="/presupuestos" element={<LazyPage><PresupuestosPage /></LazyPage>} />
                  <Route path="/cobros" element={<LazyPage><CobrosPage /></LazyPage>} />
                  <Route path="/clientes" element={<LazyPage><ClientesPage /></LazyPage>} />
                  <Route path="/articulos" element={<LazyPage><ArticulosPage /></LazyPage>} />
                  <Route path="/catalogos" element={<LazyPage><CatalogosPage /></LazyPage>} />
                  <Route
                    path="/auditoria"
                    element={
                      <AuditRoute>
                        <LazyPage><AuditoriaPage /></LazyPage>
                      </AuditRoute>
                    }
                  />

                  <Route
                    path="/puntos-venta"
                    element={
                      <AdminRoute>
                        <LazyPage><PuntosVentaPage /></LazyPage>
                      </AdminRoute>
                    }
                  />
                  <Route
                    path="/usuarios"
                    element={
                      <AdminRoute>
                        <LazyPage><UsuariosPage /></LazyPage>
                      </AdminRoute>
                    }
                  />
                  <Route
                    path="/configuracion"
                    element={
                      <AdminRoute>
                        <LazyPage><ConfiguracionPage /></LazyPage>
                      </AdminRoute>
                    }
                  />
                </Route>
                <Route path="*" element={<Navigate to="/" replace />} />
              </Routes>
            </BrowserRouter>
          </UnsavedChangesProvider>
        </ToastProvider>
      </AuthProvider>
    </MotionConfig>
  );
}

export default App;
