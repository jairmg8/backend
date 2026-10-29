package pe.edu.utp.simap.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.dto.AdminDtos.AuditoriaDto;
import pe.edu.utp.simap.dto.PaginaDto;
import pe.edu.utp.simap.entity.AuditoriaCambio;
import pe.edu.utp.simap.repository.AuditoriaCambioRepository;
import pe.edu.utp.simap.repository.UsuarioRepository;
import pe.edu.utp.simap.util.Fechas;

import java.util.Map;

/** RNF06: registra en AuditoriaCambio cada modificacion relevante. */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    public static final String INSERT = "INSERT";
    public static final String UPDATE = "UPDATE";
    public static final String DELETE = "DELETE";

    private final AuditoriaCambioRepository repo;
    private final UsuarioRepository usuarioRepo;
    private final ObjectMapper objectMapper;

    @Transactional
    public void registrar(String tabla, Integer idRegistro, String accion, Integer idUsuario, Map<String, ?> detalle) {
        AuditoriaCambio a = new AuditoriaCambio();
        a.setNombreTabla(tabla);
        a.setIdRegistro(idRegistro);
        a.setAccion(accion);
        if (idUsuario != null) {
            a.setUsuario(usuarioRepo.getReferenceById(idUsuario));
        }
        a.setDetalle(aJson(detalle));
        repo.save(a);
        // El detalle (comentarios, observaciones) queda solo en la BD; el log registra el hecho.
        log.info("AUDITORIA {} {} id={} usuario={}", accion, tabla, idRegistro, idUsuario == null ? "anonimo" : idUsuario);
    }

    private String aJson(Map<String, ?> detalle) {
        if (detalle == null || detalle.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(detalle);
        } catch (JsonProcessingException e) {
            log.warn("No se pudo serializar el detalle de auditoria", e);
            return detalle.toString();
        }
    }

    @Transactional(readOnly = true)
    public PaginaDto<AuditoriaDto> listar(String tabla, int pagina, int tamanio) {
        var pageable = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamanio, 1), 100));
        var page = (tabla == null || tabla.isBlank())
                ? repo.findAllByOrderByFechaHoraDesc(pageable)
                : repo.findByNombreTablaOrderByFechaHoraDesc(tabla, pageable);
        return PaginaDto.de(page, a -> new AuditoriaDto(a.getId(), a.getNombreTabla(), a.getIdRegistro(), a.getAccion(),
                a.getUsuario() == null ? null : a.getUsuario().getNombreCompleto(),
                a.getDetalle(), Fechas.aJson(a.getFechaHora())));
    }
}
