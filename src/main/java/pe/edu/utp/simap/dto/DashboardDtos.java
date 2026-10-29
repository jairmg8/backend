package pe.edu.utp.simap.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record ConteoDto(String etiqueta, long total) {}

    public record EmpresaReincidenteDto(Integer idEmpresa, String empresa, long reportes) {}

    public record DashboardDto(LocalDate desde,
                               LocalDate hasta,
                               long totalReportes,
                               long abiertos,
                               long cerrados,
                               /** Horas promedio entre el reporte y su cierre (null si no hay cerrados) */
                               Double tiempoPromedioCierreHoras,
                               long multasPendientes,
                               BigDecimal montoMultasPendiente,
                               long suspensionesActivas,
                               List<ConteoDto> porEstado,
                               List<ConteoDto> porTipo,
                               List<ConteoDto> porZona,
                               List<EmpresaReincidenteDto> empresasReincidentes,
                               List<ConteoDto> tendenciaMensual) {}
}
