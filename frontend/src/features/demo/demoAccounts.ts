import type { ConfigSistema, RolUsuario } from '../../types';

export interface DemoAccount {
  id: RolUsuario;
  label: string;
  usuario: string;
  clave: string;
  resumen: string;
}

export const DEMO_ACCOUNTS: readonly DemoAccount[] = [
  {
    id: 'ADMIN',
    label: 'Administrador',
    usuario: 'admin',
    clave: 'admin123',
    resumen: 'Acceso total: ventas, usuarios, puntos de venta y configuración fiscal.',
  },
  {
    id: 'ENCARGADO',
    label: 'Encargado',
    usuario: 'encargado',
    clave: 'facturador123',
    resumen: 'Operación comercial, catálogo, stock, precios masivos y notas de crédito.',
  },
  {
    id: 'FACTURADOR',
    label: 'Facturador',
    usuario: 'facturador',
    clave: 'facturador123',
    resumen: 'Emisión de comprobantes, presupuestos, abonos, cobranzas y clientes.',
  },
  {
    id: 'CONTADOR',
    label: 'Contador',
    usuario: 'contador',
    clave: 'facturador123',
    resumen: 'Solo lectura: resumen financiero, Monotributo, Libro IVA Ventas y auditoría.',
  },
] as const;

export function isDemoEnvironment(configSistema: ConfigSistema | null): boolean {
  const modo = (configSistema?.modoArca ?? '').toUpperCase();
  if (modo === 'HOMOLOGACION' || modo === 'PRODUCCION') return false;
  const envFlag = String(import.meta.env.VITE_DEMO_MODE ?? '').toLowerCase() === 'true';
  return Boolean(configSistema?.modoDemo) || envFlag;
}

const DEMO_USERNAMES = new Set(DEMO_ACCOUNTS.map((a) => a.usuario.toLowerCase()));

export function isDemoProtectedUser(username: string | null | undefined): boolean {
  if (!username) return false;
  return DEMO_USERNAMES.has(username.trim().toLowerCase());
}
