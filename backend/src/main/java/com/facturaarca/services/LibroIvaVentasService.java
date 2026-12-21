package com.facturaarca.services;

import com.facturaarca.dto.LibroIvaVentasDTO;
import com.facturaarca.entities.FacturaVenta;
import com.facturaarca.entities.FacturaVentaDetalle;
import com.facturaarca.enums.TipoComprobante;
import com.facturaarca.repository.FacturaVentaRepository;
import com.facturaarca.util.FormatoComprobante;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LibroIvaVentasService {

    private final FacturaVentaRepository facturaVentaRepository;

    public LibroIvaVentasDTO calcular(int anio, int mes) {
        if (anio < 2000 || anio > 2100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El año debe estar entre 2000 y 2100");
        }
        if (mes < 1 || mes > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El mes debe estar entre 1 y 12");
        }
        YearMonth ym = YearMonth.of(anio, mes);
        Date desde = Date.from(ym.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant());
        Date hasta = Date.from(ym.plusMonths(1).atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant());

        List<FacturaVenta> comprobantes = facturaVentaRepository.findAutorizadasEnPeriodo(desde, hasta);

        BigDecimal sumNeto21 = BigDecimal.ZERO;
        BigDecimal sumIva21 = BigDecimal.ZERO;
        BigDecimal sumNeto105 = BigDecimal.ZERO;
        BigDecimal sumIva105 = BigDecimal.ZERO;
        BigDecimal sumNeto27 = BigDecimal.ZERO;
        BigDecimal sumIva27 = BigDecimal.ZERO;
        BigDecimal sumExento = BigDecimal.ZERO;
        BigDecimal sumTotalIva = BigDecimal.ZERO;
        BigDecimal sumTotalVentas = BigDecimal.ZERO;
        int cantNc = 0;

        List<LibroIvaVentasDTO.FilaDTO> filas = new ArrayList<>(comprobantes.size());

        for (FacturaVenta f : comprobantes) {
            TipoComprobante tc = f.getTipoComprobante() != null ? f.getTipoComprobante() : TipoComprobante.FACTURA_C;
            boolean esNc = tc.isNotaCredito();
            if (esNc) cantNc++;
            BigDecimal sign = esNc ? BigDecimal.ONE.negate() : BigDecimal.ONE;

            BigDecimal fNeto21 = BigDecimal.ZERO;
            BigDecimal fIva21 = BigDecimal.ZERO;
            BigDecimal fNeto105 = BigDecimal.ZERO;
            BigDecimal fIva105 = BigDecimal.ZERO;
            BigDecimal fNeto27 = BigDecimal.ZERO;
            BigDecimal fIva27 = BigDecimal.ZERO;
            BigDecimal fNetoOtros = BigDecimal.ZERO;
            BigDecimal fIvaOtros = BigDecimal.ZERO;
            BigDecimal fExento = BigDecimal.ZERO;

            boolean discrimina = tc.calculaIvaInterno();
            if (!discrimina) {
                BigDecimal tot = f.getImporteTotal() != null ? f.getImporteTotal() : BigDecimal.ZERO;
                fExento = tot.multiply(sign);
            } else {
                for (FacturaVentaDetalle d : f.getDetalles()) {
                    BigDecimal neto = (d.getImporteNeto() != null ? d.getImporteNeto() : BigDecimal.ZERO).multiply(sign);
                    BigDecimal iva = (d.getImporteIva() != null ? d.getImporteIva() : BigDecimal.ZERO).multiply(sign);
                    double aliq = d.getAlicuotaIva() != null ? d.getAlicuotaIva().doubleValue() : 21.0;

                    if (Math.abs(aliq - 21.0) < 0.05) {
                        fNeto21 = fNeto21.add(neto);
                        fIva21 = fIva21.add(iva);
                    } else if (Math.abs(aliq - 10.5) < 0.05) {
                        fNeto105 = fNeto105.add(neto);
                        fIva105 = fIva105.add(iva);
                    } else if (Math.abs(aliq - 27.0) < 0.05) {
                        fNeto27 = fNeto27.add(neto);
                        fIva27 = fIva27.add(iva);
                    } else if (aliq > 0.01) {
                        // Alícuotas especiales ARCA (ej. 5% / 2,5%) preservando base e IVA
                        fNetoOtros = fNetoOtros.add(neto);
                        fIvaOtros = fIvaOtros.add(iva);
                    } else {
                        fExento = fExento.add(neto);
                    }
                }
            }

            BigDecimal fNetoGrav = fNeto21.add(fNeto105).add(fNeto27).add(fNetoOtros).setScale(2, RoundingMode.HALF_UP);
            BigDecimal fIvaTot = fIva21.add(fIva105).add(fIva27).add(fIvaOtros).setScale(2, RoundingMode.HALF_UP);
            BigDecimal fTotal = (f.getImporteTotal() != null ? f.getImporteTotal() : BigDecimal.ZERO)
                    .multiply(sign).setScale(2, RoundingMode.HALF_UP);

            sumNeto21 = sumNeto21.add(fNeto21);
            sumIva21 = sumIva21.add(fIva21);
            sumNeto105 = sumNeto105.add(fNeto105);
            sumIva105 = sumIva105.add(fIva105);
            sumNeto27 = sumNeto27.add(fNeto27);
            sumIva27 = sumIva27.add(fIva27);
            sumExento = sumExento.add(fExento);
            sumTotalIva = sumTotalIva.add(fIvaTot);
            sumTotalVentas = sumTotalVentas.add(fTotal);

            int ptoVta = f.getPuntoVenta() != null ? f.getPuntoVenta().getNumero() : 1;
            String nroFmt = f.getNumero() != null
                    ? FormatoComprobante.formatearNumeroComprobante(ptoVta, f.getNumero())
                    : "#" + f.getId();

            filas.add(LibroIvaVentasDTO.FilaDTO.builder()
                    .facturaId(f.getId())
                    .fechaEmision(f.getFechaEmision())
                    .tipoComprobanteCodigoCorto(tc.getCodigoCorto())
                    .codigoAfip(tc.getCodigoAfip())
                    .puntoVentaNumero(ptoVta)
                    .numero(f.getNumero())
                    .numeroComprobante(nroFmt)
                    .clienteDenominacion(f.getCliente() != null ? f.getCliente().getDenominacion() : "Consumidor Final")
                    .clienteCuitCuil(f.getCliente() != null ? f.getCliente().getCuitCuil() : null)
                    .condicionIva(f.getCondicionIva() != null ? f.getCondicionIva().getDenominacion() : "—")
                    .cae(f.getCae())
                    .esNotaCredito(esNc)
                    .netoGravado(fNetoGrav)
                    .exentoNoGravado(fExento.setScale(2, RoundingMode.HALF_UP))
                    .iva21(fIva21.setScale(2, RoundingMode.HALF_UP))
                    .iva105(fIva105.setScale(2, RoundingMode.HALF_UP))
                    .iva27(fIva27.setScale(2, RoundingMode.HALF_UP))
                    .totalIva(fIvaTot)
                    .importeTotal(fTotal)
                    .build());
        }

        String mesNombre = ym.getMonth().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("es-AR"));
        String periodoLabel = Character.toUpperCase(mesNombre.charAt(0)) + mesNombre.substring(1) + " " + anio;

        return LibroIvaVentasDTO.builder()
                .anio(anio)
                .mes(mes)
                .periodoLabel(periodoLabel)
                .cantidadComprobantes(filas.size())
                .cantidadNotasCredito(cantNc)
                .netoGravado21(sumNeto21.setScale(2, RoundingMode.HALF_UP))
                .iva21(sumIva21.setScale(2, RoundingMode.HALF_UP))
                .netoGravado105(sumNeto105.setScale(2, RoundingMode.HALF_UP))
                .iva105(sumIva105.setScale(2, RoundingMode.HALF_UP))
                .netoGravado27(sumNeto27.setScale(2, RoundingMode.HALF_UP))
                .iva27(sumIva27.setScale(2, RoundingMode.HALF_UP))
                .exentoNoGravado(sumExento.setScale(2, RoundingMode.HALF_UP))
                .totalIva(sumTotalIva.setScale(2, RoundingMode.HALF_UP))
                .totalVentasNeto(sumTotalVentas.setScale(2, RoundingMode.HALF_UP))
                .filas(filas)
                .build();
    }

    public byte[] generarExcel(int anio, int mes) throws IOException {
        LibroIvaVentasDTO data = calcular(anio, mes);

        try (Workbook wb = new XSSFWorkbook()) {
            CellStyle headerStyle = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            DataFormat fmt = wb.createDataFormat();
            CellStyle moneyStyle = wb.createCellStyle();
            moneyStyle.setDataFormat(fmt.getFormat("$#,##0.00;-$#,##0.00"));

            CellStyle moneyBoldStyle = wb.createCellStyle();
            moneyBoldStyle.setFont(bold);
            moneyBoldStyle.setDataFormat(fmt.getFormat("$#,##0.00;-$#,##0.00"));

            CellStyle dateStyle = wb.createCellStyle();
            dateStyle.setDataFormat(fmt.getFormat("dd/MM/yyyy"));

            // Hoja 1: Subdiario detallado
            Sheet s1 = wb.createSheet("Libro IVA Ventas");
            String[] cols = {
                    "Fecha", "Tipo", "Cód. ARCA", "Número", "Cliente", "CUIT", "Cond. IVA",
                    "Neto gravado", "Exento / Mono.", "IVA 21%", "IVA 10,5%", "IVA 27%", "Total IVA", "Total", "CAE"
            };
            Row h = s1.createRow(0);
            for (int i = 0; i < cols.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(cols[i]);
                c.setCellStyle(headerStyle);
            }

            int r = 1;
            for (LibroIvaVentasDTO.FilaDTO f : data.getFilas()) {
                Row row = s1.createRow(r++);
                Cell c0 = row.createCell(0);
                if (f.getFechaEmision() != null) {
                    c0.setCellValue(f.getFechaEmision());
                    c0.setCellStyle(dateStyle);
                }
                row.createCell(1).setCellValue(f.getTipoComprobanteCodigoCorto());
                row.createCell(2).setCellValue(f.getCodigoAfip());
                row.createCell(3).setCellValue(f.getNumeroComprobante());
                row.createCell(4).setCellValue(f.getClienteDenominacion());
                row.createCell(5).setCellValue(f.getClienteCuitCuil() != null ? f.getClienteCuitCuil() : "");
                row.createCell(6).setCellValue(f.getCondicionIva());
                setMoney(row, 7, f.getNetoGravado(), moneyStyle);
                setMoney(row, 8, f.getExentoNoGravado(), moneyStyle);
                setMoney(row, 9, f.getIva21(), moneyStyle);
                setMoney(row, 10, f.getIva105(), moneyStyle);
                setMoney(row, 11, f.getIva27(), moneyStyle);
                setMoney(row, 12, f.getTotalIva(), moneyStyle);
                setMoney(row, 13, f.getImporteTotal(), moneyBoldStyle);
                row.createCell(14).setCellValue(f.getCae() != null ? f.getCae() : "");
            }

            // Fila de totales
            Row totRow = s1.createRow(r + 1);
            Cell lbl = totRow.createCell(6);
            lbl.setCellValue("TOTALES " + data.getPeriodoLabel().toUpperCase());
            lbl.setCellStyle(headerStyle);
            setMoney(totRow, 7, data.getNetoGravado21().add(data.getNetoGravado105()).add(data.getNetoGravado27()), moneyBoldStyle);
            setMoney(totRow, 8, data.getExentoNoGravado(), moneyBoldStyle);
            setMoney(totRow, 9, data.getIva21(), moneyBoldStyle);
            setMoney(totRow, 10, data.getIva105(), moneyBoldStyle);
            setMoney(totRow, 11, data.getIva27(), moneyBoldStyle);
            setMoney(totRow, 12, data.getTotalIva(), moneyBoldStyle);
            setMoney(totRow, 13, data.getTotalVentasNeto(), moneyBoldStyle);

            for (int i = 0; i < cols.length; i++) s1.autoSizeColumn(i);

            // Hoja 2: Resumen por Alícuota
            Sheet s2 = wb.createSheet("Resumen por Alícuota");
            Row h2 = s2.createRow(0);
            String[] cols2 = {"Concepto / Alícuota", "Base imponible", "Débito fiscal IVA"};
            for (int i = 0; i < cols2.length; i++) {
                Cell c = h2.createCell(i);
                c.setCellValue(cols2[i]);
                c.setCellStyle(headerStyle);
            }
            addSummaryRow(s2, 1, "IVA 21%", data.getNetoGravado21(), data.getIva21(), moneyStyle);
            addSummaryRow(s2, 2, "IVA 10,5%", data.getNetoGravado105(), data.getIva105(), moneyStyle);
            addSummaryRow(s2, 3, "IVA 27%", data.getNetoGravado27(), data.getIva27(), moneyStyle);
            addSummaryRow(s2, 4, "Exento / No gravado / Monotributo", data.getExentoNoGravado(), BigDecimal.ZERO, moneyStyle);
            addSummaryRow(s2, 6, "TOTAL PERÍODO (" + data.getCantidadComprobantes() + " cbtes.)",
                    data.getTotalVentasNeto().subtract(data.getTotalIva()), data.getTotalIva(), moneyBoldStyle);
            for (int i = 0; i < cols2.length; i++) s2.autoSizeColumn(i);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            wb.write(baos);
            return baos.toByteArray();
        }
    }

    /**
     * Genera TXT de comprobantes de ventas en formato fijo compatible con Libro IVA Digital (ARCA RG 4597).
     */
    public byte[] generarTxtLibroIvaDigital(int anio, int mes) {
        LibroIvaVentasDTO data = calcular(anio, mes);
        StringBuilder sb = new StringBuilder();
        SimpleDateFormat ymd = new SimpleDateFormat("yyyyMMdd");

        for (LibroIvaVentasDTO.FilaDTO f : data.getFilas()) {
            String fecha = f.getFechaEmision() != null ? ymd.format(f.getFechaEmision()) : String.format("%04d%02d01", anio, mes);
            String tipo = String.format("%03d", f.getCodigoAfip());
            String pv = String.format("%05d", f.getPuntoVentaNumero());
            String nro = String.format("%020d", f.getNumero() != null ? f.getNumero() : 0L);

            String docDigits = f.getClienteCuitCuil() != null ? f.getClienteCuitCuil().replaceAll("\\D", "") : "";
            if (docDigits.length() > 20) docDigits = docDigits.substring(0, 20);
            String codDoc = docDigits.length() == 11 ? "80" : (docDigits.length() >= 7 ? "96" : "99");
            String nroDoc = String.format("%20s", docDigits.isEmpty() ? "0" : docDigits).replace(' ', '0');
            String denom = padRight(sinAcentos(f.getClienteDenominacion()), 30);

            String impTotal = fmtImporte15(f.getImporteTotal().abs());
            String impNoGrav = fmtImporte15(BigDecimal.ZERO);
            String impPercNoCat = fmtImporte15(BigDecimal.ZERO);
            String impExento = fmtImporte15(f.getExentoNoGravado().abs());
            String impPercNac = fmtImporte15(BigDecimal.ZERO);
            String impPercIibb = fmtImporte15(BigDecimal.ZERO);
            String impPercMun = fmtImporte15(BigDecimal.ZERO);
            String impInt = fmtImporte15(BigDecimal.ZERO);
            String moneda = "PES";
            String tipoCambio = "0001000000";
            int cantAliq = (f.getIva21().signum() != 0 ? 1 : 0)
                    + (f.getIva105().signum() != 0 ? 1 : 0)
                    + (f.getIva27().signum() != 0 ? 1 : 0);
            String codOp = cantAliq == 0 ? "E" : " ";
            String otrosTrib = fmtImporte15(BigDecimal.ZERO);
            String fechaVto = fecha;

            sb.append(fecha).append(tipo).append(pv).append(nro).append(nro)
                    .append(codDoc).append(nroDoc).append(denom)
                    .append(impTotal).append(impNoGrav).append(impPercNoCat).append(impExento)
                    .append(impPercNac).append(impPercIibb).append(impPercMun).append(impInt)
                    .append(moneda).append(tipoCambio).append(cantAliq).append(codOp)
                    .append(otrosTrib).append(fechaVto)
                    .append("\r\n");
        }
        return sb.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void setMoney(Row row, int col, BigDecimal val, CellStyle style) {
        Cell c = row.createCell(col);
        c.setCellValue(val != null ? val.doubleValue() : 0.0);
        c.setCellStyle(style);
    }

    private static void addSummaryRow(Sheet s, int rowIdx, String label, BigDecimal base, BigDecimal iva, CellStyle style) {
        Row r = s.createRow(rowIdx);
        r.createCell(0).setCellValue(label);
        setMoney(r, 1, base, style);
        setMoney(r, 2, iva, style);
    }

    private static String fmtImporte15(BigDecimal val) {
        long centavos = val.setScale(2, RoundingMode.HALF_UP).movePointRight(2).abs().longValue();
        return String.format("%015d", centavos);
    }

    private static String padRight(String s, int len) {
        if (s == null) s = "";
        if (s.length() >= len) return s.substring(0, len);
        return String.format("%-" + len + "s", s);
    }

    private static String sinAcentos(String s) {
        if (s == null) return "";
        return java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replaceAll("[^\\x20-\\x7E]", " ")
                .trim();
    }
}
