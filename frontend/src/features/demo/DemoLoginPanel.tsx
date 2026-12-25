import { FlaskConical } from 'lucide-react';
import { DEMO_ACCOUNTS, type DemoAccount } from './demoAccounts';
import type { RolUsuario } from '../../types';

const SHORT_LABELS: Record<RolUsuario, string> = {
  ADMIN: 'Admin',
  ENCARGADO: 'Encargado',
  FACTURADOR: 'Facturador',
  CONTADOR: 'Contador',
};

/** Full-width top environment bar — unmistakable, zero impact on form centering */
export function DemoTopBar() {
  return (
    <div
      role="status"
      className="flex shrink-0 items-center justify-center gap-2 border-b border-[#B5DFD2] bg-[#EBF7F3] px-4 py-2 text-center text-[12.5px] text-[#0B5542]"
    >
      <FlaskConical className="h-3.5 w-3.5 shrink-0 text-[#0F6B54]" aria-hidden="true" />
      <span>
        <strong className="font-semibold">Entorno de demostración</strong>
        <span className="text-[#41514B]"> · Datos ficticios sin validez fiscal</span>
      </span>
    </div>
  );
}

/** Single-row compact role autofill strip directly below the login button */
export function DemoAccountStrip({
  selectedRole,
  onSelect,
}: {
  selectedRole: RolUsuario | null;
  onSelect: (account: DemoAccount) => void;
}) {
  const activeAccount = DEMO_ACCOUNTS.find((a) => a.id === selectedRole) ?? null;

  return (
    <div className="mt-6 border-t border-[#E2E6DF] pt-4">
      <div className="flex items-baseline justify-between gap-2">
        <span className="text-[12.5px] font-semibold text-[#111A17]">
          Cuentas de prueba
        </span>
        <span className="text-[11.5px] text-[#65766F]">
          Clic para autocompletar
        </span>
      </div>

      <div className="mt-2.5 grid grid-cols-2 gap-1.5 sm:grid-cols-4">
        {DEMO_ACCOUNTS.map((account) => {
          const isSelected = selectedRole === account.id;
          return (
            <button
              key={account.id}
              type="button"
              aria-pressed={isSelected}
              onClick={() => onSelect(account)}
              className={`h-9 rounded-lg border px-2 text-[12.5px] font-medium transition focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#0F6B54]/30 ${
                isSelected
                  ? 'border-[#0F6B54] bg-[#EBF7F3] font-semibold text-[#0B5542]'
                  : 'border-[#E2E6DF] bg-[#F9FAF8] text-[#41514B] hover:border-[#C5CCC0] hover:bg-white hover:text-[#111A17]'
              }`}
            >
              {SHORT_LABELS[account.id]}
            </button>
          );
        })}
      </div>

      <p className="mt-2.5 min-h-[36px] text-[12px] leading-[18px] text-[#65766F]">
        {activeAccount ? (
          <>
            <strong className="font-semibold text-[#111A17]">{activeAccount.label}:</strong>{' '}
            <span className="text-[#41514B]">{activeAccount.resumen}</span>
          </>
        ) : (
          'Elegí un rol para cargar usuario y contraseña de prueba.'
        )}
      </p>
    </div>
  );
}
