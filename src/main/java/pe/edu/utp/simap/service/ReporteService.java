package pe.edu.utp.simap.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.dto.CatalogoDtos.EstadoDto;
import pe.edu.utp.simap.dto.PaginaDto;
import pe.edu.utp.simap.dto.ReporteDtos.*;
import pe.edu.utp.simap.entity.*;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.logging.EventosSeguridad;
import pe.edu.utp.simap.repository.*;
import pe.edu.utp.simap.security.CifradoDatos;
import pe.edu.utp.simap.security.Roles;
import pe.edu.utp.simap.security.UsuarioActual;
import pe.edu.utp.simap.service.AlmacenamientoService.ArchivoValidado;
import pe.edu.utp.simap.util.CodigoSeguimiento;
import pe.edu.utp.simap.util.Fechas;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

import static pe.edu.utp.simap.entity.EstadoReporte.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReporteService {

    private static final SecureRandom RANDOM = new SecureRandom();
    public static final String DNI_PENDIENTE = "PENDIENTE";

    private final ReporteRepository reporteRepo;
    private final TipoReporteRepository tipoRepo;
    private final ZonaRepository zonaRepo;
    private final EquipoEstructuraRepository equipoRepo;
    private final EmpresaRepository empresaRepo;
    private final UsuarioRepository usuarioRepo;
    private final EstadoReporteRepository estadoRepo;
    private final EvidenciaReporteRepository evidenciaRepo;
    private final HistorialEstadoReporteRepository historialRepo;
    private final MultaRepository multaRepo;
    private final SuspensionRepository suspensionRepo;
    private final AlmacenamientoService almacenamiento;
    private final AntiAbusoService antiAbuso;
    private final AuditoriaService auditoria;
    private final SimapProperties props;

    /* =====================================================================
       RF01-RF06: registro de reporte (publico: anonimo o identificado)
       ===================================================================== */

    @Transactional
    public ReporteCreadoDto crear(NuevoReporteRequest req, List<MultipartFile> archivos, String origen) {
        antiAbuso.validar(origen, req.descripcion(), req.website(), req.tiempoLlenadoMs());

        // RF02 / Ley 29733: el DNI es opcional y solo se acepta con consentimiento expreso.
        String dni = req.dni() == null || req.dni().isBlank() ? null : req.dni().trim();
        if (dni != null && !req.aceptaPolitica()) {
            throw ApiException.solicitudInvalida("Debe aceptar la politica de tratamiento de datos personales para registrar su DNI");
        }

        TipoReporte tipo = tipoRepo.findById(req.idTipoReporte())
                .orElseThrow(() -> ApiException.solicitudInvalida("Tipo de reporte invalido"));
        Zona zona = zonaRepo.findById(req.idZona())
                .filter(z -> Boolean.TRUE.equals(z.getActivo()))
                .orElseThrow(() -> ApiException.solicitudInvalida("Zona invalida"));

        EquipoEstructura equipo = null;
        if (req.idEquipo() != null) {
            equipo = equipoRepo.findById(req.idEquipo())
                    .orElseThrow(() -> ApiException.solicitudInvalida("Equipo/estructura invalido"));
            if (!equipo.getZona().getId().equals(zona.getId())) {
                throw ApiException.solicitudInvalida("El equipo no pertenece a la zona seleccionada");
            }
        }
        Empresa empresa = null;
        if (req.idEmpresaInvolucrada() != null) {
            empresa = empresaRepo.findById(req.idEmpresaInvolucrada())
                    .filter(e -> Boolean.TRUE.equals(e.getActivo()))
                    .orElseThrow(() -> ApiException.solicitudInvalida("Empresa invalida"));
        }

        List<ArchivoValidado> validados = almacenamiento.validar(archivos, 0, 0);

        // RNF01: el formulario publico nunca vincula la cuenta ni la IP; solo el DNI si el reportante lo decide.
        boolean anonimo = dni == null;

        Reporte r = new Reporte();
        r.setTipo(tipo);
        r.setZona(zona);
        r.setEquipo(equipo);
        r.setEmpresaInvolucrada(empresa);
        r.setEsAnonimo(anonimo);
        r.setUsuarioReporta(null);
        if (dni != null) {
            r.setDniReportante(dni);
            r.setAceptaPolitica(true);
            r.setFechaAceptaPolitica(Fechas.ahoraUtc());
            r.setVersionPolitica(props.seguridad().versionPolitica());
            r.setEstadoDni(DNI_PENDIENTE);
        }
        r.setDescripcion(req.descripcion().trim());
        r.setLatitud(req.latitud());
        r.setLongitud(req.longitud());
        r.setEstadoActual(estado(NUEVO));
        r.setCodigoSeguimiento(generarCodigo());
        reporteRepo.save(r);

        guardarEvidencias(r, validados);

        // Nunca se audita el valor del DNI, solo si fue proporcionado.
        auditoria.registrar("Reporte", r.getId(), AuditoriaService.INSERT, null,
                Map.of("tipo", tipo.getNombre(), "zona", zona.getNombre(), "conDni", !anonimo,
                        "evidencias", validados.size()));

        antiAbuso.confirmar(origen, req.descripcion());
        return new ReporteCreadoDto(r.getId(), r.getCodigoSeguimiento(), Fechas.aJson(r.getFechaReporte()));
    }

    private void guardarEvidencias(Reporte r, List<ArchivoValidado> validados) {
        List<String> guardados = new ArrayList<>();
        try {
            for (ArchivoValidado v : validados) {
                String ruta = almacenamiento.guardar(r.getId(), v);
                guardados.add(ruta);
                EvidenciaReporte e = new EvidenciaReporte();
                e.setReporte(r);
                e.setTipoArchivo(v.tipo());
                e.setRutaArchivo(ruta);
                evidenciaRepo.save(e);
            }
        } catch (RuntimeException ex) {
            // La transaccion se revierte; limpiamos los archivos ya escritos en disco.
            guardados.forEach(almacenamiento::eliminarSilencioso);
            throw ex;
        }
    }

    private String generarCodigo() {
        for (int intento = 0; intento < 10; intento++) {
            String codigo = CodigoSeguimiento.generar(RANDOM);
            if (!reporteRepo.existsByCodigoSeguimiento(codigo)) return codigo;
        }
        throw new IllegalStateException("No se pudo generar un codigo de seguimiento unico");
    }

    /* =====================================================================
       Seguimiento publico por codigo (sin datos personales)
       ===================================================================== */

    @Transactional(readOnly = true)
    public SeguimientoPublicoDto seguimiento(String codigo) {
        // Un codigo con formato invalido responde igual que uno inexistente y no llega a la BD.
        String valido = CodigoSeguimiento.normalizar(codigo).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        Reporte r = reporteRepo.findByCodigoSeguimiento(valido)
                .orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        List<SeguimientoHistorialDto> hist = historialRepo.findByReporteIdOrderByFechaCambioAsc(r.getId()).stream()
                .map(h -> new SeguimientoHistorialDto(h.getEstadoNuevo().getNombre(), h.getComentario(),
                        Fechas.aJson(h.getFechaCambio())))
                .toList();
        return new SeguimientoPublicoDto(r.getCodigoSeguimiento(), r.getTipo().getNombre(), r.getZona().getNombre(),
                r.getEstadoActual().getNombre(), Fechas.aJson(r.getFechaReporte()), Fechas.aJson(r.getFechaCierre()), hist);
    }

    /* =====================================================================
       RF07: panel SSOMA - listado con filtros
       ===================================================================== */

    public record Filtros(Integer idEstado, Integer idTipo, Integer idZona, Integer idEmpresa,
                          LocalDate desde, LocalDate hasta, String texto, Boolean anonimo, String estadoDni) {}

    @Transactional(readOnly = true)
    public PaginaDto<ReporteResumenDto> listar(Filtros f, int pagina, int tamanio) {
        var pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanio, 1), 100),
                Sort.by(Sort.Direction.DESC, "fechaReporte"));
        return PaginaDto.de(reporteRepo.findAll(especificacion(f), pageable), Mapper::resumen);
    }

    /** R5 exportable: los mismos filtros del panel, hasta ExcelService.MAX_FILAS filas (las mas recientes). */
    @Transactional(readOnly = true)
    public List<ReporteResumenDto> paraExportar(Filtros f) {
        var pageable = PageRequest.of(0, ExcelService.MAX_FILAS, Sort.by(Sort.Direction.DESC, "fechaReporte"));
        return reporteRepo.findAll(especificacion(f), pageable).map(Mapper::resumen).getContent();
    }

    private Specification<Reporte> especificacion(Filtros f) {
        ZoneId zona = ZoneId.of(props.zonaHoraria());
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.idEstado() != null) p.add(cb.equal(root.get("estadoActual").get("id"), f.idEstado()));
            if (f.idTipo() != null) p.add(cb.equal(root.get("tipo").get("id"), f.idTipo()));
            if (f.idZona() != null) p.add(cb.equal(root.get("zona").get("id"), f.idZona()));
            if (f.idEmpresa() != null) p.add(cb.equal(root.get("empresaInvolucrada").get("id"), f.idEmpresa()));
            if (f.anonimo() != null) p.add(cb.equal(root.get("esAnonimo"), f.anonimo()));
            if (f.estadoDni() != null && !f.estadoDni().isBlank()) p.add(cb.equal(root.get("estadoDni"), f.estadoDni()));
            if (f.desde() != null) p.add(cb.greaterThanOrEqualTo(root.<LocalDateTime>get("fechaReporte"), Fechas.inicioDiaUtc(f.desde(), zona)));
            if (f.hasta() != null) p.add(cb.lessThan(root.<LocalDateTime>get("fechaReporte"), Fechas.finDiaUtcExclusivo(f.hasta(), zona)));
            if (f.texto() != null && !f.texto().isBlank()) {
                String like = "%" + f.texto().trim().toLowerCase() + "%";
                p.add(cb.or(cb.like(cb.lower(root.<String>get("descripcion")), like),
                        cb.like(cb.lower(root.<String>get("codigoSeguimiento")), like)));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    /* =====================================================================
       Detalle + RF11 historial y trazabilidad
       ===================================================================== */

    @Transactional(readOnly = true)
    public ReporteDetalleDto detalle(Integer id) {
        UsuarioActual u = UsuarioActual.requerido();
        Reporte r = obtenerVisible(id, u);

        String reportante = null;
        if (!Boolean.TRUE.equals(r.getEsAnonimo()) && r.getUsuarioReporta() != null) {
            reportante = r.getUsuarioReporta().getNombreCompleto();
        }

        return new ReporteDetalleDto(
                r.getId(), r.getCodigoSeguimiento(),
                Mapper.item(r.getTipo().getId(), r.getTipo().getNombre()),
                Mapper.item(r.getZona().getId(), r.getZona().getNombre()),
                r.getEquipo() == null ? null : Mapper.item(r.getEquipo().getId(), r.getEquipo().getNombre()),
                r.getEmpresaInvolucrada() == null ? null
                        : Mapper.item(r.getEmpresaInvolucrada().getId(), r.getEmpresaInvolucrada().getRazonSocial()),
                Boolean.TRUE.equals(r.getEsAnonimo()), reportante, datosReportante(r, u), r.getDescripcion(),
                r.getLatitud(), r.getLongitud(), Mapper.estado(r.getEstadoActual()),
                Fechas.aJson(r.getFechaReporte()), Fechas.aJson(r.getFechaCierre()),
                evidenciaRepo.findByReporteIdOrderByFechaCargaAsc(id).stream().map(Mapper::evidencia).toList(),
                historialRepo.findByReporteIdOrderByFechaCambioAsc(id).stream().map(Mapper::historial).toList(),
                multaRepo.findByReporteIdOrderByFechaEmisionDesc(id).stream().map(Mapper::multa).toList(),
                suspensionRepo.findByReporteIdOrderByFechaInicioDesc(id).stream().map(Mapper::suspension).toList(),
                transiciones(r, u).stream().map(Mapper::estado).toList());
    }

    private DatosReportanteDto datosReportante(Reporte r, UsuarioActual u) {
        if (r.getDniReportante() == null) return null;
        boolean admin = u.esAlguno(Roles.ADMINISTRADOR);
        if (admin) EventosSeguridad.datoPersonal(u.id(), r.getId(), "DNI_VISUALIZADO");
        return new DatosReportanteDto(
                admin ? r.getDniReportante() : CifradoDatos.enmascarar(r.getDniReportante()), admin,
                r.getEstadoDni(), Boolean.TRUE.equals(r.getAceptaPolitica()), r.getVersionPolitica(),
                Fechas.aJson(r.getFechaAceptaPolitica()),
                r.getUsuarioValidaDni() == null ? null : r.getUsuarioValidaDni().getNombreCompleto(),
                Fechas.aJson(r.getFechaValidacionDni()), r.getObservacionDni(), admin);
    }

    /* =====================================================================
       Validacion interna del DNI (panel del Administrador)
       ===================================================================== */

    @Transactional
    public ReporteDetalleDto validarDni(Integer id, ValidarDniRequest req) {
        UsuarioActual u = UsuarioActual.requerido();
        if (!u.esAlguno(Roles.ADMINISTRADOR)) throw ApiException.prohibido("Solo el administrador valida el DNI");
        Reporte r = reporteRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        if (r.getDniReportante() == null) throw ApiException.solicitudInvalida("El reporte no tiene DNI registrado");
        String anterior = r.getEstadoDni();
        r.setEstadoDni(req.estado());
        r.setUsuarioValidaDni(usuarioRepo.getReferenceById(u.id()));
        r.setFechaValidacionDni(Fechas.ahoraUtc());
        String obs = req.observacion() == null || req.observacion().isBlank() ? null : req.observacion().trim();
        r.setObservacionDni(obs);
        Map<String, Object> det = new LinkedHashMap<>();
        det.put("estadoDniAnterior", anterior);
        det.put("estadoDni", req.estado());
        if (obs != null) det.put("observacion", obs);
        auditoria.registrar("Reporte", r.getId(), AuditoriaService.UPDATE, u.id(), det);
        EventosSeguridad.datoPersonal(u.id(), r.getId(), "DNI_" + req.estado());
        reporteRepo.flush();
        return detalle(id);
    }

    @Transactional(readOnly = true)
    public PaginaDto<DniReporteDto> bandejaDni(String estado, int pagina, int tamanio) {
        EventosSeguridad.datoPersonal(UsuarioActual.obtener().map(UsuarioActual::id).orElse(null), null, "BANDEJA_DNI_CONSULTADA");
        Specification<Reporte> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            p.add(cb.isNotNull(root.get("dniReportante")));
            if (estado != null && !estado.isBlank()) p.add(cb.equal(root.get("estadoDni"), estado));
            return cb.and(p.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanio, 1), 100),
                Sort.by(Sort.Direction.DESC, "fechaReporte"));
        return PaginaDto.de(reporteRepo.findAll(spec, pageable), r -> new DniReporteDto(
                r.getId(), r.getCodigoSeguimiento(), Fechas.aJson(r.getFechaReporte()),
                r.getTipo().getNombre(), r.getZona().getNombre(), r.getDniReportante(), r.getEstadoDni(),
                r.getVersionPolitica(), Fechas.aJson(r.getFechaAceptaPolitica()),
                r.getUsuarioValidaDni() == null ? null : r.getUsuarioValidaDni().getNombreCompleto(),
                Fechas.aJson(r.getFechaValidacionDni()), r.getObservacionDni()));
    }

    /* =====================================================================
       RF08-RF10: cambio de estado, subsanacion y cierre
       ===================================================================== */

    @Transactional
    public ReporteDetalleDto cambiarEstado(Integer id, CambioEstadoRequest req) {
        UsuarioActual u = UsuarioActual.requerido();
        Reporte r = reporteRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        EstadoReporte nuevo = estadoRepo.findById(req.idEstadoNuevo())
                .orElseThrow(() -> ApiException.solicitudInvalida("Estado invalido"));
        EstadoReporte anterior = r.getEstadoActual();

        boolean permitido = transiciones(r, u).stream().anyMatch(e -> e.getId().equals(nuevo.getId()));
        if (!permitido) {
            throw ApiException.prohibido("No puede cambiar el reporte de " + anterior.getNombre() + " a " + nuevo.getNombre());
        }

        String comentario = req.comentario() == null ? null : req.comentario().trim();
        boolean requiereComentario = SUBSANADO.equals(nuevo.getNombre()) || CERRADO.equals(nuevo.getNombre())
                || CERRADO.equals(anterior.getNombre());
        if (requiereComentario && (comentario == null || comentario.isEmpty())) {
            throw ApiException.solicitudInvalida("Debe registrar un comentario para pasar a " + nuevo.getNombre());
        }

        r.setEstadoActual(nuevo);
        if (CERRADO.equals(nuevo.getNombre())) {
            r.setFechaCierre(Fechas.ahoraUtc());
        } else if (CERRADO.equals(anterior.getNombre())) {
            r.setFechaCierre(null); // reapertura
        }

        HistorialEstadoReporte h = new HistorialEstadoReporte();
        h.setReporte(r);
        h.setEstadoAnterior(anterior);
        h.setEstadoNuevo(nuevo);
        h.setUsuarioResponsable(usuarioRepo.getReferenceById(u.id()));
        h.setComentario(comentario == null || comentario.isEmpty() ? null : comentario);
        historialRepo.save(h);

        Map<String, Object> detalle = new LinkedHashMap<>();
        detalle.put("estadoAnterior", anterior.getNombre());
        detalle.put("estadoNuevo", nuevo.getNombre());
        if (h.getComentario() != null) detalle.put("comentario", h.getComentario());
        auditoria.registrar("Reporte", r.getId(), AuditoriaService.UPDATE, u.id(), detalle);
        log.info("Reporte {} cambia de {} a {} (usuario {})", r.getId(), anterior.getNombre(), nuevo.getNombre(), u.id());

        reporteRepo.flush();
        return detalle(id);
    }

    /** Estados a los que el usuario puede mover el reporte segun su rol. */
    private List<EstadoReporte> transiciones(Reporte r, UsuarioActual u) {
        String actual = r.getEstadoActual().getNombre();
        List<EstadoReporte> todos = estadoRepo.findAllByOrderByOrdenAsc();
        if (u.esAlguno(Roles.SSOMA, Roles.ADMINISTRADOR)) {
            return todos.stream()
                    .filter(e -> !e.getNombre().equals(actual) && !NUEVO.equals(e.getNombre()))
                    .toList();
        }
        if (u.esAlguno(Roles.SUPERVISOR) && !CERRADO.equals(actual)) {
            return todos.stream()
                    .filter(e -> (EN_PROCESO.equals(e.getNombre()) || SUBSANADO.equals(e.getNombre()))
                            && !e.getNombre().equals(actual))
                    .toList();
        }
        return List.of();
    }

    /* =====================================================================
       Evidencias
       ===================================================================== */

    /** RF09: evidencias adicionales (p.ej. fotos de la subsanacion). */
    @Transactional
    public ReporteDetalleDto agregarEvidencias(Integer id, List<MultipartFile> archivos) {
        UsuarioActual u = UsuarioActual.requerido();
        Reporte r = reporteRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        if (CERRADO.equals(r.getEstadoActual().getNombre())) {
            throw ApiException.solicitudInvalida("No se pueden agregar evidencias a un reporte cerrado");
        }
        List<ArchivoValidado> validados = almacenamiento.validar(archivos,
                evidenciaRepo.countByReporteIdAndTipoArchivo(id, AlmacenamientoService.FOTO),
                evidenciaRepo.countByReporteIdAndTipoArchivo(id, AlmacenamientoService.VIDEO));
        if (validados.isEmpty()) throw ApiException.solicitudInvalida("Adjunte al menos un archivo");
        guardarEvidencias(r, validados);
        auditoria.registrar("EvidenciaReporte", r.getId(), AuditoriaService.INSERT, u.id(),
                Map.of("archivos", validados.size()));
        evidenciaRepo.flush();
        return detalle(id);
    }

    public record ArchivoDescarga(Resource recurso, String contentType, String nombre) {}

    @Transactional(readOnly = true)
    public ArchivoDescarga archivoEvidencia(Integer idEvidencia) {
        UsuarioActual u = UsuarioActual.requerido();
        EvidenciaReporte e = evidenciaRepo.findById(idEvidencia).orElseThrow(() -> ApiException.noEncontrado("Evidencia"));
        obtenerVisible(e.getReporte().getId(), u);
        String ruta = e.getRutaArchivo();
        String nombre = "evidencia-" + e.getId() + ruta.substring(ruta.lastIndexOf('.'));
        return new ArchivoDescarga(almacenamiento.cargar(ruta), almacenamiento.contentType(ruta), nombre);
    }

    /* ===================================================================== */

    private Reporte obtenerVisible(Integer id, UsuarioActual u) {
        Reporte r = reporteRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
        boolean gestor = u.esAlguno(Roles.SSOMA, Roles.SUPERVISOR, Roles.GERENCIA, Roles.ADMINISTRADOR);
        boolean propio = r.getUsuarioReporta() != null && r.getUsuarioReporta().getId().equals(u.id());
        if (!gestor && !propio) throw ApiException.prohibido("No tiene acceso a este reporte");
        return r;
    }

    private EstadoReporte estado(String nombre) {
        return estadoRepo.findByNombre(nombre)
                .orElseThrow(() -> new IllegalStateException("Falta el estado " + nombre + " en EstadoReporte"));
    }

    /** Usado por otros servicios. */
    public Reporte obtener(Integer id) {
        return reporteRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Reporte"));
    }

    public static EstadoDto estadoDto(EstadoReporte e) {
        return Mapper.estado(e);
    }
}
