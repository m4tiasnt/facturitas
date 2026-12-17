package com.facturaarca.enums;

/**
 * Roles de usuario del sistema para control de acceso (RBAC).
 * <ul>
 *   <li>ADMIN: acceso total, incluyendo finanzas, configuración fiscal, puntos de venta y usuarios.</li>
 *   <li>ENCARGADO: gestión operativa, catálogo, stock, listas/actualización de precios y notas de crédito.</li>
 *   <li>FACTURADOR: emisión de comprobantes y presupuestos, registro de cobros y alta de clientes.</li>
 *   <li>CONTADOR: acceso de solo lectura a dashboard financiero, comprobantes, cuenta corriente y reportes.</li>
 * </ul>
 */
public enum RolUsuario {
    ADMIN,
    ENCARGADO,
    FACTURADOR,
    CONTADOR
}
