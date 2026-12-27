import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  ApiError,
  authApi,
  configApi,
  getStoredToken,
  registerUnauthorizedHandler,
  setStoredToken,
  subscribeServerWakeup,
} from '../api/client';
import type { ConfigSistema, ConfiguracionEmisor, UsuarioPerfil } from '../types';
import { getPermissions, type Permissions } from '../utils/permissions';

interface AuthContextValue {
  user: UsuarioPerfil | null;
  configSistema: ConfigSistema | null;
  configEmisor: ConfiguracionEmisor | null;
  isLoading: boolean;
  isWakingServer: boolean;
  isAdmin: boolean;
  perms: Permissions;
  login: (usuario: string, clave: string) => Promise<UsuarioPerfil>;
  logout: () => void;
  refreshEmisor: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const [user, setUser] = useState<UsuarioPerfil | null>(null);
  const [configSistema, setConfigSistema] = useState<ConfigSistema | null>(null);
  const [configEmisor, setConfigEmisor] = useState<ConfiguracionEmisor | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isWakingServer, setIsWakingServer] = useState(false);

  useEffect(() => subscribeServerWakeup(setIsWakingServer), []);

  const logout = useCallback(() => {
    setStoredToken(null);
    setUser(null);
    setConfigEmisor(null);
  }, []);

  const refreshEmisor = useCallback(async () => {
    try {
      const emisor = await configApi.emisor();
      setConfigEmisor(emisor);
    } catch {
      // ignore if unauthenticated
    }
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      setUser(null);
      setConfigEmisor(null);
    });
  }, []);

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const sys = await configApi.sistema().catch(() => null);
        if (active && sys) setConfigSistema(sys);

        const token = getStoredToken();
        if (token) {
          const [me, emisor] = await Promise.all([
            authApi.me(),
            configApi.emisor().catch(() => null),
          ]);
          if (active) {
            setUser(me);
            if (emisor) setConfigEmisor(emisor);
          }
        }
      } catch (err) {
        if (err instanceof ApiError && (err.status === 401 || err.status === 403)) {
          setStoredToken(null);
          if (active) setUser(null);
        }
      } finally {
        if (active) setIsLoading(false);
      }
    })();

    return () => {
      active = false;
    };
  }, []);

  const login = useCallback(async (usuario: string, clave: string) => {
    const res = await authApi.login(usuario, clave);
    setStoredToken(res.token);
    setUser(res.usuario);
    const [sys, emisor] = await Promise.all([
      configApi.sistema().catch(() => null),
      configApi.emisor().catch(() => null),
    ]);
    if (sys) setConfigSistema(sys);
    if (emisor) setConfigEmisor(emisor);
    return res.usuario;
  }, []);

  const perms = useMemo(() => getPermissions(user?.rol), [user?.rol]);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      configSistema,
      configEmisor,
      isLoading,
      isWakingServer,
      isAdmin: user?.rol === 'ADMIN',
      perms,
      login,
      logout,
      refreshEmisor,
    }),
    [user, configSistema, configEmisor, isLoading, isWakingServer, perms, login, logout, refreshEmisor]
  );

  return (
    <AuthContext.Provider value={value}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth debe usarse dentro de AuthProvider');
  return ctx;
}
