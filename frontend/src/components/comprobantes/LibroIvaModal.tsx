import { useEffect, useState } from 'react';
import { FileSpreadsheet, FileText } from 'lucide-react';
import { reportesApi } from '../../api/client';
import type { LibroIvaVentas } from '../../types';
import { formatARS } from '../../utils/format';
import { useToast } from '../../context/ToastContext';
import { Modal } from '../ui/Modal';
import { Select } from '../ui/Select';

const MESES = [
  { value: '1', label: 'Enero' },
  { value: '2', label: 'Febrero' },
  { value: '3', label: 'Marzo' },
  { value: '4', label: 'Abril' },
  { value: '5', label: 'Mayo' },
  { value: '6', label: 'Junio' },
  { value: '7', label: 'Julio' },
  { value: '8', label: 'Agosto' },
  { value: '9', label: 'Septiembre' },
  { value: '10', label: 'Octubre' },
  { value: '11', label: 'Noviembre' },
  { value: '12', label: 'Diciembre' },
];

export function LibroIvaModal({ open, onClose }: { open: boolean; onClose: () => void }) {
  const toast = useToast();
  const now = new Date();
  const [anio, setAnio] = useState(String(now.getFullYear()));
  const [mes, setMes] = useState(String(now.getMonth() + 1));
  const [data, setData] = useState<LibroIvaVentas | null>(null);
  const [loading, setLoading] = useState(false);
  const [downloading, setDownloading] = useState<'excel' | 'txt' | null>(null);

  const yearOptions = Array.from({ length: 5 }, (_, i) => {
    const y = now.getFullYear() - i;
    return { value: String(y), label: String(y) };
  });

  useEffect(() => {
    if (!open) return;
    let active = true;
    setLoading(true);
    reportesApi
      .libroIvaVentas(Number(anio), Number(mes))
      .then((res) => {
        if (active) setData(res);
      })
      .catch((err) => {
        if (active) {
          toast.error('No pudimos calcular el Libro IVA Ventas', err instanceof Error ? err.message : undefined);
          setData(null);
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [open, anio, mes, toast]);

  const handleDownload = async (format: 'excel' | 'txt') => {
    setDownloading(format);
    try {
      if (format === 'excel') {
        await reportesApi.descargarLibroIvaExcel(Number(anio), Number(mes));
        toast.success('Libro IVA Ventas descargado en Excel');
      } else {
        await reportesApi.descargarLibroIvaTxt(Number(anio), Number(mes));
        toast.success('TXT de Libro IVA Digital descargado');
      }
    } catch (err) {
      toast.error('No se pudo exportar', err instanceof Error ? err.message : undefined);
    } finally {
      setDownloading(null);
    }
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title="Libro IVA Ventas"
      subtitle="Subdiario mensual de comprobantes autorizados con notas de crédito neteadas."
      size="lg"
      footer={
        <div className="flex w-full flex-wrap items-center justify-between gap-2">
          <button
            type="button"
            onClick={onClose}
            className="h-9 rounded-lg border border-[#E2E6DF] bg-white px-4 text-[13px] font-medium text-[#41514B]"
          >
            Cerrar
          </button>
          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              disabled={!data || data.cantidadComprobantes === 0 || downloading !== null}
              onClick={() => handleDownload('txt')}
              className="inline-flex h-9 items-center gap-1.5 rounded-lg border border-[#E2E6DF] bg-white px-3.5 text-[13px] font-medium text-[#111A17] hover:bg-[#F9FAF8] disabled:opacity-50"
            >
              <FileText className="h-4 w-4 text-[#41514B]" />
              {downloading === 'txt' ? 'Generando...' : 'TXT Libro IVA Digital'}
            </button>
            <button
              type="button"
              disabled={!data || data.cantidadComprobantes === 0 || downloading !== null}
              onClick={() => handleDownload('excel')}
              className="inline-flex h-9 items-center gap-1.5 rounded-lg bg-[#0F6B54] px-4 text-[13px] font-semibold text-white hover:bg-[#0B5542] disabled:opacity-50"
            >
              <FileSpreadsheet className="h-4 w-4" />
              {downloading === 'excel' ? 'Generando...' : 'Descargar Excel (.xlsx)'}
            </button>
          </div>
        </div>
      }
    >
      <div className="space-y-4">
        <div className="grid grid-cols-2 gap-3 sm:max-w-sm">
          <div>
            <label className="mb-1 block text-[12px] font-semibold text-[#111A17]">Mes</label>
            <Select size="sm" value={mes} onChange={setMes} options={MESES} />
          </div>
          <div>
            <label className="mb-1 block text-[12px] font-semibold text-[#111A17]">Año</label>
            <Select size="sm" value={anio} onChange={setAnio} options={yearOptions} />
          </div>
        </div>

        {loading ? (
          <div className="space-y-3">
            <div className="grid grid-cols-3 gap-3">
              {[0, 1, 2].map((i) => (
                <div key={i} className="h-20 animate-pulse rounded-xl bg-[#F0F2EE]" />
              ))}
            </div>
            <div className="h-36 animate-pulse rounded-xl bg-[#F0F2EE]" />
          </div>
        ) : !data ? null : (
          <>
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3.5">
                <div className="text-[11.5px] text-[#65766F]">Total facturado ({data.periodoLabel})</div>
                <div className="mt-1 text-[20px] font-semibold text-[#111A17] tabular">
                  {formatARS(data.totalVentasNeto)}
                </div>
              </div>
              <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3.5">
                <div className="text-[11.5px] text-[#65766F]">Total débito fiscal IVA</div>
                <div className="mt-1 text-[20px] font-semibold text-[#0F6B54] tabular">
                  {formatARS(data.totalIva)}
                </div>
              </div>
              <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] p-3.5">
                <div className="text-[11.5px] text-[#65766F]">Comprobantes autorizados</div>
                <div className="mt-1 text-[20px] font-semibold text-[#111A17] tabular">
                  {data.cantidadComprobantes}
                  {data.cantidadNotasCredito > 0 && (
                    <span className="ml-1.5 text-[12px] font-medium text-[#B45309]">
                      ({data.cantidadNotasCredito} NC)
                    </span>
                  )}
                </div>
              </div>
            </div>

            {data.cantidadComprobantes === 0 ? (
              <div className="rounded-xl border border-[#E2E6DF] bg-[#F9FAF8] py-8 text-center text-[13px] text-[#65766F]">
                No hay comprobantes autorizados en {data.periodoLabel}.
              </div>
            ) : (
              <div className="overflow-hidden rounded-xl border border-[#E2E6DF]">
                <table className="w-full border-collapse text-left text-[13px]">
                  <thead>
                    <tr className="border-b border-[#E2E6DF] bg-[#F9FAF8] text-[11px] font-semibold uppercase tracking-wider text-[#65766F]">
                      <th className="px-4 py-2.5">Alícuota / Concepto</th>
                      <th className="px-3 py-2.5 text-right">Base imponible</th>
                      <th className="px-4 py-2.5 text-right">Débito fiscal</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-[#E2E6DF]/70">
                    <tr>
                      <td className="px-4 py-2.5 font-medium text-[#111A17]">IVA 21%</td>
                      <td className="px-3 py-2.5 text-right tabular text-[#41514B]">{formatARS(data.netoGravado21)}</td>
                      <td className="px-4 py-2.5 text-right font-semibold tabular text-[#111A17]">{formatARS(data.iva21)}</td>
                    </tr>
                    <tr>
                      <td className="px-4 py-2.5 font-medium text-[#111A17]">IVA 10,5%</td>
                      <td className="px-3 py-2.5 text-right tabular text-[#41514B]">{formatARS(data.netoGravado105)}</td>
                      <td className="px-4 py-2.5 text-right font-semibold tabular text-[#111A17]">{formatARS(data.iva105)}</td>
                    </tr>
                    <tr>
                      <td className="px-4 py-2.5 font-medium text-[#111A17]">IVA 27%</td>
                      <td className="px-3 py-2.5 text-right tabular text-[#41514B]">{formatARS(data.netoGravado27)}</td>
                      <td className="px-4 py-2.5 text-right font-semibold tabular text-[#111A17]">{formatARS(data.iva27)}</td>
                    </tr>
                    <tr>
                      <td className="px-4 py-2.5 font-medium text-[#111A17]">Exento / No gravado / Monotributo</td>
                      <td className="px-3 py-2.5 text-right tabular text-[#41514B]">{formatARS(data.exentoNoGravado)}</td>
                      <td className="px-4 py-2.5 text-right tabular text-[#65766F]">—</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}
      </div>
    </Modal>
  );
}
