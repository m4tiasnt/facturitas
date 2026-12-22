import type { RolUsuario } from '../types';

export interface Permissions {
  rol: RolUsuario | null;
  canViewFinances: boolean;
  canViewMonotributo: boolean;
  canViewCosts: boolean;
  canEmitDocuments: boolean;
  canEmitCreditNote: boolean;
  canAnnul: boolean;
  canAnnulPayments: boolean;
  canManageClients: boolean;
  canManageCatalog: boolean;
  canManageStock: boolean;
  canBulkUpdatePrices: boolean;
  canRecordPayments: boolean;
  canViewAudit: boolean;
  canAdminSystem: boolean;
  isReadOnly: boolean;
}

export function getPermissions(rol: RolUsuario | null | undefined): Permissions {
  const r = rol ?? null;
  return {
    rol: r,
    canViewFinances: r === 'ADMIN' || r === 'CONTADOR',
    canViewMonotributo: r === 'ADMIN' || r === 'CONTADOR',
    canViewCosts: r === 'ADMIN' || r === 'ENCARGADO',
    canEmitDocuments: r === 'ADMIN' || r === 'ENCARGADO' || r === 'FACTURADOR',
    canEmitCreditNote: r === 'ADMIN' || r === 'ENCARGADO',
    canAnnul: r === 'ADMIN' || r === 'ENCARGADO',
    canAnnulPayments: r === 'ADMIN' || r === 'ENCARGADO',
    canManageClients: r === 'ADMIN' || r === 'ENCARGADO' || r === 'FACTURADOR',
    canManageCatalog: r === 'ADMIN' || r === 'ENCARGADO',
    canManageStock: r === 'ADMIN' || r === 'ENCARGADO',
    canBulkUpdatePrices: r === 'ADMIN' || r === 'ENCARGADO',
    canRecordPayments: r === 'ADMIN' || r === 'ENCARGADO' || r === 'FACTURADOR',
    canViewAudit: r === 'ADMIN' || r === 'CONTADOR',
    canAdminSystem: r === 'ADMIN',
    isReadOnly: r === 'CONTADOR',
  };
}

export function rolShortLabel(rol: RolUsuario | string | null | undefined): string {
  switch (rol) {
    case 'ADMIN':
      return 'Administrador';
    case 'ENCARGADO':
      return 'Encargado';
    case 'FACTURADOR':
      return 'Facturador';
    case 'CONTADOR':
      return 'Contador';
    case 'EXTERNO':
      return 'Cliente externo';
    default:
      return 'Usuario';
  }
}
