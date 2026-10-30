package pe.edu.utp.simap.service;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.utp.simap.TestDatos;
import pe.edu.utp.simap.dto.CatalogoDtos.EstadoDto;
import pe.edu.utp.simap.dto.ReporteDtos.ReporteResumenDto;
import pe.edu.utp.simap.dto.SancionDtos.MultaDto;
import pe.edu.utp.simap.dto.SancionDtos.SuspensionDto;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Exportación a Excel con Apache POI")
class ExcelServiceTest {

    private final ExcelService excel = new ExcelService(TestDatos.props());
    private static final OffsetDateTime FECHA = OffsetDateTime.of(2026, 10, 20, 15, 30, 0, 0, ZoneOffset.UTC); // 10:30 en Lima

    private static ReporteResumenDto reporte(String codigo, String descripcion) {
        return new ReporteResumenDto(1, codigo, "Incidente", "Muelle 1", null, "Estibas del Pacífico",
                estado(), false, descripcion, FECHA, null, "VALIDADO");
    }

    private static EstadoDto estado() {
        return new EstadoDto(3, "EN_PROCESO", 3);
    }

    private static Workbook abrir(byte[] xlsx) throws Exception {
        return new XSSFWorkbook(new ByteArrayInputStream(xlsx));
    }

    @Test
    @DisplayName("genera la hoja Reportes con cabecera, filtro automático y una fila por reporte")
    void hojaReportes() throws Exception {
        try (Workbook wb = abrir(excel.reportes(List.of(reporte("SIM-ABCD2345", "Sin arnés"), reporte("SIM-EFGH6789", "Fuga"))))) {
            Sheet h = wb.getSheet("Reportes");
            assertThat(h.getRow(0).getCell(0).getStringCellValue()).isEqualTo("Código");
            assertThat(h.getRow(0).getCell(9).getStringCellValue()).isEqualTo("Descripción");
            assertThat(h.getLastRowNum()).isEqualTo(2);
            assertThat(h.getRow(1).getCell(0).getStringCellValue()).isEqualTo("SIM-ABCD2345");
            assertThat(h.getRow(1).getCell(6).getStringCellValue()).isEqualTo("EN_PROCESO");
            assertThat(h.getRow(1).getCell(7).getStringCellValue()).isEqualTo("Con DNI");
            assertThat(h.getRow(1).getCell(4).getCellType()).isEqualTo(CellType.BLANK); // sin equipo
            assertThat(((org.apache.poi.xssf.usermodel.XSSFSheet) h).getCTWorksheet().isSetAutoFilter()).isTrue();
        }
    }

    @Test
    @DisplayName("las fechas son fechas reales de Excel en hora de Lima")
    void fechasEnHoraDeLima() throws Exception {
        try (Workbook wb = abrir(excel.reportes(List.of(reporte("SIM-ABCD2345", "x"))))) {
            Cell c = wb.getSheet("Reportes").getRow(1).getCell(1);
            assertThat(c.getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(DateUtil.isCellDateFormatted(c)).isTrue();
            assertThat(c.getLocalDateTimeCellValue().getHour()).isEqualTo(10);
        }
    }

    @Test
    @DisplayName("un texto que empieza con '=' se guarda como texto, no como fórmula (inyección de fórmulas)")
    void sinInyeccionDeFormulas() throws Exception {
        String ataque = "=HYPERLINK(\"http://malicioso\",\"Ver\")";
        try (Workbook wb = abrir(excel.reportes(List.of(reporte("SIM-ABCD2345", ataque))))) {
            Cell c = wb.getSheet("Reportes").getRow(1).getCell(9);
            assertThat(c.getCellType()).isEqualTo(CellType.STRING);
            assertThat(c.getStringCellValue()).isEqualTo(ataque);
        }
    }

    @Test
    @DisplayName("no exporta más de 5000 filas aunque se le pasen más")
    void topeDeFilas() throws Exception {
        List<ReporteResumenDto> muchos = new ArrayList<>();
        for (int i = 0; i < ExcelService.MAX_FILAS + 10; i++) muchos.add(reporte("SIM-ABCD2345", "x"));
        try (Workbook wb = abrir(excel.reportes(muchos))) {
            assertThat(wb.getSheet("Reportes").getLastRowNum()).isEqualTo(ExcelService.MAX_FILAS);
        }
    }

    @Test
    @DisplayName("sanciones: hoja Multas con monto numérico en soles y hoja Suspensiones")
    void hojaSanciones() throws Exception {
        var multa = new MultaDto(1, 10, "SIM-ABCD2345", 2, "Estibas del Pacífico", new BigDecimal("1500.50"), "Sin EPP", "PENDIENTE", FECHA);
        var susp = new SuspensionDto(1, 10, "SIM-ABCD2345", null, null, 7, "Juan Pérez", "Reincidencia", FECHA, null, true);
        try (Workbook wb = abrir(excel.sanciones(List.of(multa), List.of(susp)))) {
            Cell monto = wb.getSheet("Multas").getRow(1).getCell(4);
            assertThat(monto.getNumericCellValue()).isEqualTo(1500.50);
            assertThat(monto.getCellStyle().getDataFormatString()).contains("S/");
            Row s = wb.getSheet("Suspensiones").getRow(1);
            assertThat(s.getCell(0).getStringCellValue()).isEqualTo("Juan Pérez");
            assertThat(s.getCell(1).getStringCellValue()).isEqualTo("Persona");
            assertThat(s.getCell(5).getStringCellValue()).isEqualTo("Indefinida");
            assertThat(s.getCell(6).getStringCellValue()).isEqualTo("Activa");
        }
    }
}
