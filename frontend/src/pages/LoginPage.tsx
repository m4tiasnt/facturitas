import React, { useRef, useState } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { motion } from 'motion/react';
import { AlertCircle, ArrowRight, Eye, EyeOff, Lock, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { ApiError } from '../api/client';
import { BrandLogo } from '../components/ui/BrandLogo';
import { DemoAccountStrip, DemoTopBar } from '../features/demo/DemoLoginPanel';
import { isDemoEnvironment, type DemoAccount } from '../features/demo/demoAccounts';
import type { RolUsuario } from '../types';

export function LoginPage() {
  const { user, configSistema, login, isLoading, isWakingServer } = useAuth();
  const navigate = useNavigate();

  const [usuario, setUsuario] = useState('');
  const [clave, setClave] = useState('');
  const [selectedDemoRole, setSelectedDemoRole] = useState<RolUsuario | null>(null);
  const [showPass, setShowPass] = useState(false);
  const [showForgotHint, setShowForgotHint] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const submitBtnRef = useRef<HTMLButtonElement>(null);

  const demoMode = isDemoEnvironment(configSistema);

  if (!isLoading && user) {
    return <Navigate to="/" replace />;
  }

  const handleSelectDemoAccount = (account: DemoAccount) => {
    setUsuario(account.usuario);
    setClave(account.clave);
    setSelectedDemoRole(account.id);
    setErrorMsg(null);
    submitBtnRef.current?.focus();
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!usuario.trim() || !clave) {
      setErrorMsg('Ingresá tu usuario y contraseña para continuar.');
      return;
    }
    setErrorMsg(null);
    setSubmitting(true);
    try {
      await login(usuario.trim(), clave);
      navigate('/', { replace: true });
    } catch (err) {
      if (err instanceof ApiError) {
        setErrorMsg(err.message);
      } else {
        setErrorMsg('No pudimos conectar con el servidor. Verificá tu conexión.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-dvh flex-col bg-white lg:h-dvh lg:overflow-hidden">
      {demoMode && <DemoTopBar />}

      <div className="grid flex-1 grid-cols-1 lg:min-h-0 lg:grid-cols-12">
        {/* Left Calm Brand Field — Estudio Verde, zero taxpayer PII */}
        <aside className="relative hidden flex-col justify-between overflow-hidden bg-[#132520] px-11 py-10 text-[#F2F5F3] lg:col-span-5 lg:flex xl:px-14">
          {/* Subtle brand medialuna geometry anchored bottom-right */}
          <svg
            aria-hidden="true"
            viewBox="0 0 256 256"
            className="pointer-events-none absolute -bottom-24 -right-20 h-[420px] w-[420px] text-[#5FD1A8] opacity-[0.045]"
            fill="currentColor"
          >
            <path d="M 39.05 109.43 A 106.5 106.5 0 0 0 23.24 187.17 A 14.8 14.8 0 0 0 51.95 188.82 A 79.5 79.5 0 0 1 67.81 160.07 Q 73.69 153.94 69.44 146.58 L 48.26 109.88 Q 44.01 102.52 39.05 109.43 Z" />
            <path d="M 60.38 78.09 A 112.5 112.5 0 0 1 195.62 78.09 Q 202.22 83.45 197.97 90.81 L 172 135.79 Q 167.75 143.15 160.18 139.3 A 79.5 79.5 0 0 0 95.82 139.3 Q 88.25 143.15 84 135.79 L 58.03 90.81 Q 53.78 83.45 60.38 78.09 Z" />
            <path d="M 216.95 109.43 A 106.5 106.5 0 0 1 232.76 187.17 A 14.8 14.8 0 0 1 204.05 188.82 A 79.5 79.5 0 0 0 188.19 160.07 Q 182.31 153.94 186.56 146.58 L 207.74 109.88 Q 211.99 102.52 216.95 109.43 Z" />
          </svg>

          <div className="relative z-10">
            <BrandLogo variant="light" size="md" />
          </div>

          <motion.div
            initial={{ opacity: 0, y: 10 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.3, ease: [0.16, 1, 0.3, 1] }}
            className="relative z-10 my-auto max-w-[400px]"
          >
            <h1 className="text-[32px] font-semibold leading-[1.14] tracking-[-0.025em] text-[#F2F5F3] xl:text-[36px]">
              Facturá, cobrá y llevá tu negocio al día.
            </h1>
            <p className="mt-4 text-[15px] leading-relaxed text-[#93ABA2]">
              Comprobantes, presupuestos, cobranzas y stock en un mismo espacio.
            </p>
          </motion.div>

          <div className="relative z-10 h-4" aria-hidden="true" />
        </aside>

        {/* Right Crisp Sign-In Workspace */}
        <main className="flex flex-col justify-between overflow-y-auto bg-white px-6 py-6 sm:px-12 lg:col-span-7 lg:px-16">
          <div className="lg:hidden">
            <BrandLogo variant="dark" size="md" />
          </div>

          <motion.div
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.24, ease: [0.16, 1, 0.3, 1] }}
            className="mx-auto my-auto w-full max-w-[392px] py-6"
          >
            <div>
              <h2 className="text-[26px] font-semibold tracking-[-0.02em] text-[#111A17]">
                Iniciar sesión
              </h2>
              <p className="mt-1.5 text-[14px] text-[#65766F]">
                Ingresá con tu cuenta para operar en el sistema.
              </p>
            </div>

            <form onSubmit={handleSubmit} className="mt-6 space-y-4" noValidate>
              {isWakingServer && (
                <motion.div
                  initial={{ opacity: 0, y: -4 }}
                  animate={{ opacity: 1, y: 0 }}
                  role="status"
                  className="flex items-start gap-2.5 rounded-xl border border-[#CBE7DB] bg-[#F1F9F5] px-3.5 py-3 text-[13px] text-[#0F513E]"
                >
                  <span className="mt-0.5 h-4 w-4 shrink-0 animate-spin rounded-full border-2 border-[#0F6B54]/25 border-t-[#0F6B54]" />
                  <div className="leading-snug">
                    <p className="font-medium text-[#0F513E]">
                      Por favor esperá un momento…
                    </p>
                    <p className="mt-0.5 text-[12.5px] text-[#2F6A57]">
                      Estamos despertando el servidor; puede tardar unos segundos la primera vez.
                    </p>
                  </div>
                </motion.div>
              )}

              {errorMsg && (
                <motion.div
                  initial={{ opacity: 0, y: -4 }}
                  animate={{ opacity: 1, y: 0 }}
                  role="alert"
                  className="flex items-start gap-2.5 rounded-xl border border-[#FECACA] bg-[#FEF2F2] px-3.5 py-3 text-[13px] text-[#B91C1C]"
                >
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                  <span>{errorMsg}</span>
                </motion.div>
              )}

              <div>
                <label htmlFor="login-usuario" className="mb-1.5 block text-[13px] font-medium text-[#111A17]">
                  Usuario
                </label>
                <div className="relative">
                  <User className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
                  <input
                    id="login-usuario"
                    type="text"
                    autoComplete="username"
                    autoFocus
                    value={usuario}
                    onChange={(e) => {
                      setUsuario(e.target.value);
                      if (selectedDemoRole) setSelectedDemoRole(null);
                    }}
                    placeholder="Tu nombre de usuario"
                    className="h-11 w-full rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] pl-10 pr-3.5 text-[14px] text-[#111A17] placeholder:text-[#65766F] transition focus:border-[#0F6B54] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#0F6B54]/15"
                  />
                </div>
              </div>

              <div>
                <div className="mb-1.5 flex items-center justify-between">
                  <label htmlFor="login-clave" className="text-[13px] font-medium text-[#111A17]">
                    Contraseña
                  </label>
                  <button
                    type="button"
                    onClick={() => setShowForgotHint((v) => !v)}
                    className="text-[12px] font-medium text-[#0F6B54] hover:underline"
                  >
                    ¿Olvidaste tu contraseña?
                  </button>
                </div>
                <div className="relative">
                  <Lock className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#65766F]" />
                  <input
                    id="login-clave"
                    type={showPass ? 'text' : 'password'}
                    autoComplete="current-password"
                    value={clave}
                    onChange={(e) => {
                      setClave(e.target.value);
                      if (selectedDemoRole) setSelectedDemoRole(null);
                    }}
                    placeholder="••••••••"
                    className="h-11 w-full rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] pl-10 pr-11 text-[14px] text-[#111A17] placeholder:text-[#65766F] transition focus:border-[#0F6B54] focus:bg-white focus:outline-none focus:ring-2 focus:ring-[#0F6B54]/15"
                  />
                  <button
                    type="button"
                    onClick={() => setShowPass((v) => !v)}
                    aria-label={showPass ? 'Ocultar contraseña' : 'Mostrar contraseña'}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded-lg p-1.5 text-[#65766F] transition hover:bg-[#F5F6F3] hover:text-[#111A17]"
                  >
                    {showPass ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
                {showForgotHint && (
                  <div className="mt-2 rounded-lg border border-[#E2E6DF] bg-[#F9FAF8] px-3 py-2 text-[12px] leading-relaxed text-[#41514B]">
                    {demoMode
                      ? 'En esta demo podés ingresar eligiendo cualquiera de las cuentas de prueba de abajo.'
                      : 'Contactá a un administrador de tu empresa para restablecer tu contraseña.'}
                  </div>
                )}
              </div>

              <button
                ref={submitBtnRef}
                type="submit"
                disabled={submitting}
                className="mt-1 flex h-11 w-full items-center justify-center gap-2 rounded-xl bg-[#0F6B54] px-4 text-[14px] font-semibold text-white transition hover:bg-[#0B5542] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#0F6B54]/35 focus-visible:ring-offset-2 active:scale-[0.99] disabled:opacity-60"
              >
                {submitting ? (
                  <>
                    <span className="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white" />
                    <span>{isWakingServer ? 'Despertando servidor...' : 'Ingresando...'}</span>
                  </>
                ) : (
                  <>
                    <span>Ingresar</span>
                    <ArrowRight className="h-4 w-4" />
                  </>
                )}
              </button>
            </form>

            {demoMode && (
              <DemoAccountStrip
                selectedRole={selectedDemoRole}
                onSelect={handleSelectDemoAccount}
              />
            )}
          </motion.div>

          <div className="text-center text-[12px] text-[#65766F] lg:text-left">
            {!demoMode && '¿Problemas para acceder? Contactá al administrador de tu empresa.'}
          </div>
        </main>
      </div>
    </div>
  );
}
