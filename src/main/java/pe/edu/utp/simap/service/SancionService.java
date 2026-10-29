package pe.edu.utp.simap.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.dto.SancionDtos.*;
import pe.edu.utp.simap.entity.*;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.repository.*;
import pe.edu.utp.simap.security.UsuarioActual;
import pe.edu.utp.simap.util.Fechas;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** RF14 multas y RF15 suspensiones de acceso. */
@Slf4j
@Service
@RequiredArgsConstructor
public class SancionService {

    private final MultaRepository multaRepo;
    private final SuspensionRepository suspensionRepo;
    private final ReporteRepository reporteRepo;
    private final EmpresaRepository empresaRepo;
    private final UsuarioRepository usuarioRepo;
    private final AuditoriaService auditoria;
    private final SimapProperties props;

    /* ------------------------------ Multas ------------------------------ */

    @Transactional(readOnly = true)
    public List<MultaDto> multas(String estado, Integer idEmpresa) {
        List<Multa> lista;
        if (idEmpresa != null) lista = multaRepo.findByEmpresaIdOrderByFechaEmisionDesc(idEmpresa);
        else if (estado != null && !estado.isBlank()) lista = multaRepo.findByEstadoOrderByFechaEmisionDesc(estado);
        else lista = multaRepo.findAllByOrderByFechaEmisionDesc();
        return lista.stream()
                .filter(m -> estado == null || estado.isBlank() || estado.equals(m.getEstado()))
                .map(Mapper::multa).toList();
    }

    @Transactional
    public MultaDto crearMulta(NuevaMultaRequest req) {
        UsuarioActual u = UsuarioActual.requerido();
        Reporte r = reporteRepo.findById(req.idReporte()).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        Empresa e = empresaRepo.findById(req.idEmpresa()).orElseThrow(() -> ApiException.noEncontrado("Empresa"));
        Multa m = new Multa();
        m.setReporte(r);
        m.setEmpresa(e);
        m.setMonto(req.monto());
        m.setMotivo(req.motivo().trim());
        m.setEstado("PENDIENTE");
        multaRepo.save(m);
        auditoria.registrar("Multa", m.getId(), AuditoriaService.INSERT, u.id(),
                Map.of("idReporte", r.getId(), "empresa", e.getRazonSocial(), "monto", req.monto()));
        return Mapper.multa(m);
    }

    @Transactional
    public MultaDto cambiarEstadoMulta(Integer id, CambioEstadoMultaRequest req) {
        UsuarioActual u = UsuarioActual.requerido();
        Multa m = multaRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Multa"));
        if (!"PENDIENTE".equals(m.getEstado())) {
            throw ApiException.solicitudInvalida("Solo se puede cambiar una multa PENDIENTE");
        }
        String anterior = m.getEstado();
        m.setEstado(req.estado());
        auditoria.registrar("Multa", m.getId(), AuditoriaService.UPDATE, u.id(),
                Map.of("estadoAnterior", anterior, "estadoNuevo", req.estado()));
        return Mapper.multa(m);
    }

    /* --------------------------- Suspensiones --------------------------- */

    @Transactional(readOnly = true)
    public List<SuspensionDto> suspensiones(boolean soloActivas) {
        return (soloActivas ? suspensionRepo.findByActivoTrueOrderByFechaInicioDesc()
                : suspensionRepo.findAllByOrderByFechaInicioDesc())
                .stream().map(Mapper::suspension).toList();
    }

    @Transactional
    public SuspensionDto crearSuspension(NuevaSuspensionRequest req) {
        UsuarioActual u = UsuarioActual.requerido();
        if ((req.idEmpresa() == null) == (req.idUsuario() == null)) {
            throw ApiException.solicitudInvalida("Indique una empresa o un usuario (solo uno)");
        }
        ZoneId zona = ZoneId.of(props.zonaHoraria());
        if (req.fechaFin() != null && !req.fechaFin().isAfter(LocalDate.now(zona))) {
            throw ApiException.solicitudInvalida("La fecha fin debe ser posterior a hoy");
        }
        Reporte r = reporteRepo.findById(req.idReporte()).orElseThrow(() -> ApiException.noEncontrado("Reporte"));

        Suspension s = new Suspension();
        s.setReporte(r);
        if (req.idEmpresa() != null) {
            s.setEmpresa(empresaRepo.findById(req.idEmpresa()).orElseThrow(() -> ApiException.noEncontrado("Empresa")));
        } else {
            if (req.idUsuario().equals(u.id())) throw ApiException.solicitudInvalida("No puede suspenderse a si mismo");
            s.setUsuario(usuarioRepo.findById(req.idUsuario()).orElseThrow(() -> ApiException.noEncontrado("Usuario")));
        }
        s.setMotivo(req.motivo().trim());
        // La suspension dura hasta el final del dia indicado (hora local)
        s.setFechaFin(req.fechaFin() == null ? null : Fechas.finDiaUtcExclusivo(req.fechaFin(), zona));
        s.setActivo(true);
        suspensionRepo.save(s);

        Map<String, Object> det = new LinkedHashMap<>();
        det.put("idReporte", r.getId());
        det.put("sujeto", s.getEmpresa() != null ? "EMPRESA:" + s.getEmpresa().getRazonSocial()
                : "USUARIO:" + s.getUsuario().getEmail());
        det.put("fechaFin", req.fechaFin() == null ? "indefinida" : req.fechaFin().toString());
        auditoria.registrar("Suspension", s.getId(), AuditoriaService.INSERT, u.id(), det);
        return Mapper.suspension(s);
    }

    @Transactional
    public SuspensionDto finalizarSuspension(Integer id) {
        UsuarioActual u = UsuarioActual.requerido();
        Suspension s = suspensionRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Suspension"));
        if (!Boolean.TRUE.equals(s.getActivo())) throw ApiException.solicitudInvalida("La suspension ya no esta activa");
        s.setActivo(false);
        if (s.getFechaFin() == null || s.getFechaFin().isAfter(Fechas.ahoraUtc())) {
            s.setFechaFin(Fechas.ahoraUtc());
        }
        auditoria.registrar("Suspension", s.getId(), AuditoriaService.UPDATE, u.id(), Map.of("activo", false));
        return Mapper.suspension(s);
    }

    /** Un usuario con suspension vigente no puede iniciar sesion. */
    @Transactional(readOnly = true)
    public boolean usuarioSuspendido(Integer idUsuario) {
        LocalDateTime ahora = Fechas.ahoraUtc();
        return suspensionRepo.findByActivoTrueOrderByFechaInicioDesc().stream()
                .anyMatch(s -> s.getUsuario() != null && s.getUsuario().getId().equals(idUsuario)
                        && (s.getFechaFin() == null || s.getFechaFin().isAfter(ahora)));
    }

    /** Desactiva cada hora las suspensiones vencidas. */
    @Scheduled(fixedDelayString = "PT1H", initialDelayString = "PT1M")
    @Transactional
    public void desactivarVencidas() {
        LocalDateTime ahora = Fechas.ahoraUtc();
        suspensionRepo.findByActivoTrueOrderByFechaInicioDesc().stream()
                .filter(s -> s.getFechaFin() != null && !s.getFechaFin().isAfter(ahora))
                .forEach(s -> {
                    s.setActivo(false);
                    log.info("Suspension {} vencida, se desactiva", s.getId());
                });
    }
}
