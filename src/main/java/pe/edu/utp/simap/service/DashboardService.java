package pe.edu.utp.simap.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.dto.DashboardDtos.*;
import pe.edu.utp.simap.entity.EstadoReporte;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.repository.MultaRepository;
import pe.edu.utp.simap.repository.ReporteRepository;
import pe.edu.utp.simap.repository.SuspensionRepository;
import pe.edu.utp.simap.util.Fechas;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;

/** RF12 - indicadores y estadisticas. RF13 - reincidencia por empresa. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ReporteRepository reporteRepo;
    private final MultaRepository multaRepo;
    private final SuspensionRepository suspensionRepo;
    private final SimapProperties props;

    @Transactional(readOnly = true)
    public DashboardDto obtener(LocalDate desde, LocalDate hasta) {
        ZoneId zona = ZoneId.of(props.zonaHoraria());
        LocalDate hoy = LocalDate.now(zona);
        if (hasta == null) hasta = hoy;
        if (desde == null) desde = hasta.minusMonths(11).withDayOfMonth(1);
        if (desde.isAfter(hasta)) throw ApiException.solicitudInvalida("El rango de fechas es invalido");

        LocalDateTime ini = Fechas.inicioDiaUtc(desde, zona);
        LocalDateTime fin = Fechas.finDiaUtcExclusivo(hasta, zona);

        List<ConteoDto> porEstado = conteos(reporteRepo.contarPorEstado(ini, fin));
        long total = porEstado.stream().mapToLong(ConteoDto::total).sum();
        long cerrados = porEstado.stream().filter(c -> EstadoReporte.CERRADO.equals(c.etiqueta()))
                .mapToLong(ConteoDto::total).sum();

        List<EmpresaReincidenteDto> empresas = reporteRepo.contarPorEmpresa(ini, fin).stream()
                .limit(10)
                .map(o -> new EmpresaReincidenteDto((Integer) o[0], (String) o[1], ((Number) o[2]).longValue()))
                .toList();

        // Tendencia mensual y tiempo promedio de cierre (calculado en Java para no depender de funciones T-SQL)
        Map<YearMonth, Long> porMes = new TreeMap<>();
        for (YearMonth m = YearMonth.from(desde); !m.isAfter(YearMonth.from(hasta)); m = m.plusMonths(1)) {
            porMes.put(m, 0L);
        }
        long sumaMinutos = 0;
        long nCerrados = 0;
        for (Object[] fila : reporteRepo.fechasEnRango(ini, fin)) {
            LocalDateTime fr = (LocalDateTime) fila[0];
            LocalDateTime fc = (LocalDateTime) fila[1];
            porMes.merge(YearMonth.from(Fechas.utcALocal(fr, zona)), 1L, Long::sum);
            if (fc != null) {
                sumaMinutos += Math.max(0, Duration.between(fr, fc).toMinutes());
                nCerrados++;
            }
        }
        Double promedioHoras = nCerrados == 0 ? null : Math.round(sumaMinutos / 60.0 / nCerrados * 10) / 10.0;
        List<ConteoDto> tendencia = porMes.entrySet().stream()
                .map(e -> new ConteoDto(e.getKey().toString(), e.getValue()))
                .toList();

        return new DashboardDto(desde, hasta, total, total - cerrados, cerrados, promedioHoras,
                multaRepo.countByEstado("PENDIENTE"), multaRepo.totalPendiente(), suspensionRepo.countByActivoTrue(),
                porEstado,
                conteos(reporteRepo.contarPorTipo(ini, fin)),
                conteos(reporteRepo.contarPorZona(ini, fin)),
                empresas, tendencia);
    }

    private static List<ConteoDto> conteos(List<Object[]> filas) {
        return filas.stream().map(o -> new ConteoDto((String) o[0], ((Number) o[1]).longValue())).toList();
    }
}
