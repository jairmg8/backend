package pe.edu.utp.simap.service;

import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.dto.ReporteDtos.ReporteResumenDto;
import pe.edu.utp.simap.dto.SancionDtos.MultaDto;
import pe.edu.utp.simap.dto.SancionDtos.SuspensionDto;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Function;

/**
 * Exportacion a Excel (.xlsx) con Apache POI: listado de reportes (R5) y multas/suspensiones (R6).
 * <ul>
 *   <li>Los textos se escriben como celdas de texto, nunca como formulas: un "=HYPERLINK(...)" escrito por un
 *       reportante se muestra tal cual y Excel no lo ejecuta (inyeccion de formulas).</li>
 *   <li>Se usa XSSFWorkbook en memoria con un tope de filas, para no dejar archivos temporales en el disco.</li>
 *   <li>No se exporta el DNI: solo el estado de su validacion (minimizacion de datos personales).</li>
 * </ul>
 */
@Service
public class ExcelService {

    public static final String TIPO_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    /** Tope de filas por exportacion (protege la memoria del servidor). */
    public static final int MAX_FILAS = 5_000;
    /** Limite de caracteres por celda de Excel. */
    static final int MAX_CARACTERES_CELDA = 32_767;

    private final ZoneId zona;

    public ExcelService(SimapProperties props) {
        this.zona = ZoneId.of(props.zonaHoraria());
    }

    /** Columna de una hoja: titulo, ancho (caracteres) y como obtener el valor de cada fila. */
    private record Columna<T>(String titulo, int ancho, Function<T, Object> valor) {}

    public byte[] reportes(List<ReporteResumenDto> filas) {
        List<Columna<ReporteResumenDto>> cols = List.of(
                new Columna<>("Código", 14, ReporteResumenDto::codigoSeguimiento),
                new Columna<>("Fecha", 17, ReporteResumenDto::fechaReporte),
                new Columna<>("Tipo", 18, ReporteResumenDto::tipo),
                new Columna<>("Zona", 22, ReporteResumenDto::zona),
                new Columna<>("Equipo / estructura", 24, ReporteResumenDto::equipo),
                new Columna<>("Empresa", 28, ReporteResumenDto::empresa),
                new Columna<>("Estado", 14, r -> r.estado() == null ? null : r.estado().nombre()),
                new Columna<>("Reportante", 14, r -> r.estadoDni() != null ? "Con DNI" : r.esAnonimo() ? "Anónimo" : "Identificado"),
                new Columna<>("Validación DNI", 16, ReporteResumenDto::estadoDni),
                new Columna<>("Descripción", 60, ReporteResumenDto::descripcion),
                new Columna<>("Fecha de cierre", 17, ReporteResumenDto::fechaCierre));
        try (Workbook wb = new XSSFWorkbook()) {
            Estilos e = new Estilos(wb);
            hoja(wb, e, "Reportes", cols, filas);
            return bytes(wb);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el Excel de reportes", ex);
        }
    }

    public byte[] sanciones(List<MultaDto> multas, List<SuspensionDto> suspensiones) {
        List<Columna<MultaDto>> colMultas = List.of(
                new Columna<>("Fecha", 17, MultaDto::fechaEmision),
                new Columna<>("Reporte", 14, MultaDto::codigoSeguimiento),
                new Columna<>("Empresa", 30, MultaDto::empresa),
                new Columna<>("Motivo", 50, MultaDto::motivo),
                new Columna<>("Monto (S/)", 14, MultaDto::monto),
                new Columna<>("Estado", 13, MultaDto::estado));
        List<Columna<SuspensionDto>> colSusp = List.of(
                new Columna<>("Sujeto", 30, s -> s.empresa() != null ? s.empresa() : s.usuario()),
                new Columna<>("Tipo", 10, s -> s.empresa() != null ? "Empresa" : "Persona"),
                new Columna<>("Reporte", 14, SuspensionDto::codigoSeguimiento),
                new Columna<>("Motivo", 50, SuspensionDto::motivo),
                new Columna<>("Inicio", 17, SuspensionDto::fechaInicio),
                new Columna<>("Fin", 17, s -> s.fechaFin() == null ? "Indefinida" : s.fechaFin()),
                new Columna<>("Estado", 12, s -> s.activo() ? "Activa" : "Finalizada"));
        try (Workbook wb = new XSSFWorkbook()) {
            Estilos e = new Estilos(wb);
            hoja(wb, e, "Multas", colMultas, multas);
            hoja(wb, e, "Suspensiones", colSusp, suspensiones);
            return bytes(wb);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo generar el Excel de sanciones", ex);
        }
    }

    private <T> void hoja(Workbook wb, Estilos e, String nombre, List<Columna<T>> cols, List<T> filas) {
        Sheet hoja = wb.createSheet(nombre);
        Row cab = hoja.createRow(0);
        for (int c = 0; c < cols.size(); c++) {
            Cell celda = cab.createCell(c);
            celda.setCellValue(cols.get(c).titulo());
            celda.setCellStyle(e.cabecera);
            hoja.setColumnWidth(c, cols.get(c).ancho() * 256);
        }
        int n = Math.min(filas.size(), MAX_FILAS);
        for (int i = 0; i < n; i++) {
            Row fila = hoja.createRow(i + 1);
            for (int c = 0; c < cols.size(); c++) {
                escribir(fila.createCell(c), cols.get(c).valor().apply(filas.get(i)), e);
            }
        }
        hoja.createFreezePane(0, 1);
        // Al imprimir: horizontal y todas las columnas en el ancho de la hoja
        hoja.setFitToPage(true);
        hoja.getPrintSetup().setLandscape(true);
        hoja.getPrintSetup().setFitWidth((short) 1);
        hoja.getPrintSetup().setFitHeight((short) 0);
        hoja.setRepeatingRows(CellRangeAddress.valueOf("1:1"));
        hoja.setAutoFilter(new CellRangeAddress(0, Math.max(n, 1), 0, cols.size() - 1));
    }

    private void escribir(Cell celda, Object v, Estilos e) {
        switch (v) {
            case null -> celda.setBlank();
            case OffsetDateTime f -> {
                celda.setCellValue(LocalDateTime.ofInstant(f.toInstant(), zona));
                celda.setCellStyle(e.fecha);
            }
            case BigDecimal monto -> {
                celda.setCellValue(monto.doubleValue());
                celda.setCellStyle(e.moneda);
            }
            case Number num -> celda.setCellValue(num.doubleValue());
            // Siempre como TEXTO (nunca setCellFormula): evita la inyeccion de formulas
            default -> {
                celda.setCellValue(StringUtils.abbreviate(v.toString(), MAX_CARACTERES_CELDA));
                celda.setCellStyle(e.texto);
            }
        }
    }

    private static byte[] bytes(Workbook wb) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        wb.write(out);
        return out.toByteArray();
    }

    /** Estilos compartidos del libro (POI recomienda reutilizarlos en vez de crear uno por celda). */
    private static final class Estilos {
        final CellStyle cabecera, fecha, moneda, texto;

        Estilos(Workbook wb) {
            Font negrita = wb.createFont();
            negrita.setBold(true);
            negrita.setColor(IndexedColors.WHITE.getIndex());
            cabecera = wb.createCellStyle();
            cabecera.setFont(negrita);
            cabecera.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            cabecera.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            cabecera.setVerticalAlignment(VerticalAlignment.CENTER);
            CreationHelper ayuda = wb.getCreationHelper();
            fecha = wb.createCellStyle();
            fecha.setDataFormat(ayuda.createDataFormat().getFormat("dd/mm/yyyy hh:mm"));
            moneda = wb.createCellStyle();
            moneda.setDataFormat(ayuda.createDataFormat().getFormat("\"S/\" #,##0.00"));
            texto = wb.createCellStyle();
            texto.setVerticalAlignment(VerticalAlignment.TOP);
        }
    }
}
