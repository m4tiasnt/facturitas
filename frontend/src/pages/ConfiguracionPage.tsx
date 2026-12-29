import React, { useCallback, useEffect, useState } from 'react';
import { motion } from 'motion/react';
import { AlertCircle, FlaskConical, Info, RefreshCw, Save } from 'lucide-react';
import { catalogosApi, configApi, puntosVentaApi } from '../api/client';
import type { ListaPrecio, PuntoVenta } from '../types';
import { formatARS, formatPtoVta, validateCuitCuil } from '../utils/format';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { useUnsavedChanges } from '../context/UnsavedChangesContext';
import { Select } from '../components/ui/Select';
import { CuitValidationHint } from '../components/ui/CuitValidationHint';
import { isDemoEnvironment } from '../features/demo/demoAccounts';

/** Escala referencial de topes anuales de Monotributo ARCA (editable ante actualizaciones por IPC) */
const MONOTRIBUTO_ESCALAS: Record<string, number> = {
  A: 8_992_597,
  B: 13_175_201,
  C: 18_473_166,
  D: 22_934_610,
  E: 26_977_793,
  F: 33_809_379,
  G: 40_431_835,
  H: 61_344_853,
  I: 68_664_410,
  J: 78_632_948,
  K: 94_805_682,
};

export function ConfiguracionPage() {
  const { configSistema, refreshEmisor } = useAuth();
  const toast = useToast();
  const { setUnsaved } = useUnsavedChanges();
  const isDemo = isDemoEnvironment(configSistema);

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [dirty, setDirty] = useState(false);

  useEffect(() => {
    setUnsaved(dirty, 'Configuración fiscal');
    return () => setUnsaved(false);
  }, [dirty, setUnsaved]);

  const [pdvs, setPdvs] = useState<PuntoVenta[]>([]);
  const [listas, setListas] = useState<ListaPrecio[]>([]);

  const [nombreFantasia, setNombreFantasia] = useState('');
  const [razonSocial, setRazonSocial] = useState('');
  const [cuit, setCuit] = useState('');
  const [condicionIva, setCondicionIva] = useState('MONOTRIBUTO');
  const [ingresosBrutos, setIngresosBrutos] = useState('');
  const [inicioActividades, setInicioActividades] = useState('');
  const [domicilioFiscal, setDomicilioFiscal] = useState('');
  const [categoriaMonotributo, setCategoriaMonotributo] = useState('E');
  const [topeAnualMonotributo, setTopeAnualMonotributo] = useState('');
  const [aliasCbu, setAliasCbu] = useState('');
  const [titularCuenta, setTitularCuenta] = useState('');
  const [puntoVentaDefaultId, setPuntoVentaDefaultId] = useState('');
  const [listaPrecioDefaultId, setListaPrecioDefaultId] = useState('');

  const loadConfig = useCallback(() => {
    setLoading(true);
    setLoadError(null);
    Promise.all([configApi.emisor(), puntosVentaApi.listar(false), catalogosApi.listasPrecio()])
      .then(([em, p, l]) => {
        setPdvs(p);
        setListas(l);
        setNombreFantasia(em.nombreFantasia || '');
        setRazonSocial(em.razonSocial || '');
        setCuit(em.cuit || '');
        setCondicionIva(em.condicionIva || 'MONOTRIBUTO');
        setIngresosBrutos(em.ingresosBrutos || '');
        setInicioActividades(em.inicioActividades || '');
        setDomicilioFiscal(em.domicilioFiscal || '');
        setCategoriaMonotributo(em.categoriaMonotributo || 'E');
        setTopeAnualMonotributo(em.topeAnualMonotributo ? String(em.topeAnualMonotributo) : '');
        setAliasCbu(em.aliasCbu || '');
        setTitularCuenta(em.titularCuenta || '');
        setPuntoVentaDefaultId(em.puntoVentaDefaultId ? String(em.puntoVentaDefaultId) : '');
        setListaPrecioDefaultId(em.listaPrecioDefaultId ? String(em.listaPrecioDefaultId) : '');
        setDirty(false);
      })
      .catch((err) => {
        const msg = err instanceof Error ? err.message : 'No pudimos cargar la configuración';
        setLoadError(msg);
        toast.error('No pudimos cargar la configuración', msg);
      })
      .finally(() => setLoading(false));
  }, [toast]);

  useEffect(() => {
    loadConfig();
  }, [loadConfig]);

  const handleCategoriaChange = (cat: string) => {
    setCategoriaMonotributo(cat);
    setDirty(true);
    const suggested = MONOTRIBUTO_ESCALAS[cat];
    if (suggested) {
      setTopeAnualMonotributo(String(suggested));
    }
  };

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    if (isDemo) return;
    const cuitCheck = validateCuitCuil(cuit);
    if (cuitCheck.status === 'invalid' || cuitCheck.status === 'incomplete') {
      toast.warning(cuitCheck.message || 'El CUIT del emisor debe tener 11 dígitos válidos');
      return;
    }
    setSaving(true);
    try {
      await configApi.actualizarEmisor({
        nombreFantasia: nombreFantasia.trim(),
        razonSocial: razonSocial.trim(),
        cuit: cuit.trim(),
        condicionIva,
        ingresosBrutos: ingresosBrutos.trim() || null,
        inicioActividades: inicioActividades.trim() || null,
        domicilioFiscal: domicilioFiscal.trim() || null,
        categoriaMonotributo: condicionIva === 'MONOTRIBUTO' ? categoriaMonotributo.trim() || null : null,
        topeAnualMonotributo:
          condicionIva === 'MONOTRIBUTO' && topeAnualMonotributo ? Number(topeAnualMonotributo) : null,
        aliasCbu: aliasCbu.trim() || null,
        titularCuenta: titularCuenta.trim() || null,
        puntoVentaDefaultId: puntoVentaDefaultId ? Number(puntoVentaDefaultId) : null,
        listaPrecioDefaultId: listaPrecioDefaultId ? Number(listaPrecioDefaultId) : null,
      });
      await refreshEmisor();
      setDirty(false);
      toast.success('Configuración fiscal actualizada');
    } catch (err) {
      toast.error('No se pudo guardar', err instanceof Error ? err.message : undefined);
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return <div className="h-96 animate-pulse rounded-2xl border border-[#E2E6DF] bg-white" />;
  }

  if (loadError) {
    return (
      <div className="max-w-3xl rounded-2xl border border-[#FECACA] bg-white p-8 text-center">
        <AlertCircle className="mx-auto h-8 w-8 text-[#B91C1C]" />
        <h2 className="mt-3 text-[16px] font-semibold text-[#111A17]">No pudimos cargar la configuración fiscal</h2>
        <p className="mt-1 text-[13.5px] text-[#65766F]">{loadError}</p>
        <button
          type="button"
          onClick={loadConfig}
          className="mt-4 inline-flex h-9 items-center gap-2 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542]"
        >
          <RefreshCw className="h-3.5 w-3.5" />
          Reintentar
        </button>
      </div>
    );
  }

  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.22 }}
      className="max-w-3xl space-y-5 pb-12"
    >
      <div>
        <h1 className="text-[24px] font-semibold tracking-[-0.02em] text-[#111A17]">
          Configuración fiscal
        </h1>
        <p className="mt-0.5 text-[13.5px] text-[#65766F]">
          Datos del emisor que figuran en los PDFs, regla de letra de comprobante (A/B/C) y control de Monotributo.
        </p>
      </div>

      {isDemo && (
        <div
          role="status"
          className="flex items-start gap-2.5 rounded-xl border border-[#B5DFD2] bg-[#EBF7F3] px-4 py-3 text-[13px] text-[#0B5542]"
        >
          <FlaskConical className="mt-0.5 h-4 w-4 shrink-0 text-[#0F6B54]" aria-hidden="true" />
          <span>
            <strong className="font-semibold">Solo lectura en entorno de demostración.</strong> Podés revisar los
            parámetros fiscales del emisor, pero no guardar cambios para mantener consistente la demo compartida.
          </span>
        </div>
      )}

      <form
        onSubmit={handleSave}
        onInput={() => {
          if (!isDemo) setDirty(true);
        }}
        className="overflow-hidden rounded-2xl border border-[#E2E6DF] bg-white"
      >
        <fieldset disabled={isDemo} className="space-y-6 p-6 disabled:opacity-90">
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Razón social *</label>
              <input
                type="text"
                required
                value={razonSocial}
                onChange={(e) => setRazonSocial(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Nombre de fantasía *</label>
              <input
                type="text"
                required
                value={nombreFantasia}
                onChange={(e) => setNombreFantasia(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">CUIT del emisor *</label>
              <input
                type="text"
                required
                value={cuit}
                onChange={(e) => setCuit(e.target.value)}
                placeholder="20-30456781-4"
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
              />
              <CuitValidationHint value={cuit} />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Condición frente al IVA *</label>
              <Select
                value={condicionIva}
                disabled={isDemo}
                onChange={(v) => {
                  setCondicionIva(v);
                  setDirty(true);
                  if (v === 'MONOTRIBUTO' && !topeAnualMonotributo) {
                    const cat = categoriaMonotributo || 'E';
                    setCategoriaMonotributo(cat);
                    setTopeAnualMonotributo(String(MONOTRIBUTO_ESCALAS[cat] ?? MONOTRIBUTO_ESCALAS.E));
                  }
                }}
                options={[
                  { value: 'MONOTRIBUTO', label: 'Responsable Monotributo', sublabel: 'Emite Factura / NC / ND tipo C' },
                  { value: 'RESPONSABLE_INSCRIPTO', label: 'IVA Responsable Inscripto', sublabel: 'Emite Factura A o B según receptor' },
                ]}
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div className="sm:col-span-2">
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Domicilio fiscal</label>
              <input
                type="text"
                value={domicilioFiscal}
                onChange={(e) => setDomicilioFiscal(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Ingresos Brutos</label>
              <input
                type="text"
                value={ingresosBrutos}
                onChange={(e) => setIngresosBrutos(e.target.value)}
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <div>
              <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">Inicio de actividades</label>
              <input
                type="text"
                value={inicioActividades}
                onChange={(e) => setInicioActividades(e.target.value)}
                placeholder="01/03/2021"
                className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
              />
            </div>
            {condicionIva === 'MONOTRIBUTO' && (
              <>
                <div>
                  <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                    Categoría Monotributo
                  </label>
                  <Select
                    value={categoriaMonotributo}
                    disabled={isDemo}
                    onChange={handleCategoriaChange}
                    options={Object.entries(MONOTRIBUTO_ESCALAS).map(([cat, cap]) => ({
                      value: cat,
                      label: `Categoría ${cat}`,
                      sublabel: `Tope ref. ${formatARS(cap)}`,
                    }))}
                  />
                </div>
                <div>
                  <label className="mb-1.5 block text-[12.5px] font-semibold text-[#111A17]">
                    Tope anual ($)
                  </label>
                  <input
                    type="number"
                    min="0"
                    step="1000"
                    value={topeAnualMonotributo}
                    onChange={(e) => setTopeAnualMonotributo(e.target.value)}
                    placeholder="26977793"
                    className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-right text-[13.5px] tabular focus:border-[#0F6B54] focus:outline-none"
                  />
                </div>
              </>
            )}
          </div>

          {condicionIva === 'MONOTRIBUTO' && (
            <div className="flex items-start gap-2.5 rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] px-3.5 py-2.5 text-[12px] text-[#65766F]">
              <Info className="mt-0.5 h-4 w-4 shrink-0 text-[#0F6B54]" />
              <span>
                Al elegir tu categoría se precarga el tope anual de referencia. Podés ajustarlo manualmente cuando
                ARCA actualice las escalas semestrales por IPC.
              </span>
            </div>
          )}

          <div className="border-t border-[#E2E6DF] pt-5">
            <div className="mb-1 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
              Datos para transferencias (opcional)
            </div>
            <p className="mb-3 text-[12px] text-[#65766F]">
              Se imprimen al pie de los PDFs y se incluyen automáticamente en los recordatorios de cobro por WhatsApp.
            </p>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-[12.5px] font-medium text-[#41514B]">Alias o CBU / CVU</label>
                <input
                  type="text"
                  value={aliasCbu}
                  onChange={(e) => setAliasCbu(e.target.value)}
                  placeholder="Ej: mi.estudio.mp o 00000031000..."
                  className="mono-code h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
              <div>
                <label className="mb-1.5 block text-[12.5px] font-medium text-[#41514B]">Titular de cuenta</label>
                <input
                  type="text"
                  value={titularCuenta}
                  onChange={(e) => setTitularCuenta(e.target.value)}
                  placeholder="Ej: Martín Alejandro Gómez"
                  className="h-[42px] w-full rounded-lg border border-[#E2E6DF] px-3.5 text-[13.5px] focus:border-[#0F6B54] focus:outline-none"
                />
              </div>
            </div>
          </div>

          <div className="border-t border-[#E2E6DF] pt-5">
            <div className="mb-3 text-[12px] font-semibold uppercase tracking-wider text-[#65766F]">
              Valores predeterminados al facturar
            </div>
            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label className="mb-1.5 block text-[12.5px] font-medium text-[#41514B]">
                  Punto de venta por defecto
                </label>
                <Select
                  value={puntoVentaDefaultId}
                  disabled={isDemo}
                  onChange={(v) => {
                    setPuntoVentaDefaultId(v);
                    setDirty(true);
                  }}
                  options={[
                    { value: '', label: 'Primero disponible' },
                    ...pdvs.map((p) => ({
                      value: String(p.id),
                      label: `${formatPtoVta(p.numero)} · ${p.descripcion}`,
                    })),
                  ]}
                />
              </div>
              <div>
                <label className="mb-1.5 block text-[12.5px] font-medium text-[#41514B]">
                  Lista de precios por defecto
                </label>
                <Select
                  value={listaPrecioDefaultId}
                  disabled={isDemo}
                  onChange={(v) => {
                    setListaPrecioDefaultId(v);
                    setDirty(true);
                  }}
                  options={[
                    { value: '', label: 'Primera disponible' },
                    ...listas.map((l) => ({ value: String(l.id), label: l.denominacion })),
                  ]}
                />
              </div>
            </div>
          </div>
        </fieldset>

        <div className="flex items-center justify-end gap-2 border-t border-[#E2E6DF] bg-[#F9FAF8] px-6 py-4">
          <button
            type="submit"
            disabled={saving || isDemo}
            className="inline-flex h-10 items-center gap-2 rounded-xl bg-[#0F6B54] px-5 text-[13.5px] font-semibold text-white shadow-sm transition hover:bg-[#0B5542] disabled:cursor-not-allowed disabled:opacity-50"
          >
            {saving ? (
              <>
                <span className="h-4 w-4 animate-spin rounded-full border-2 border-white/40 border-t-white" />
                Guardando...
              </>
            ) : (
              <>
                <Save className="h-4 w-4" />
                Guardar configuración
              </>
            )}
          </button>
        </div>
      </form>
    </motion.div>
  );
}
