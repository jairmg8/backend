package pe.edu.utp.simap.service;

import com.google.common.cache.CacheBuilder;
import org.springframework.stereotype.Service;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.exception.ApiException;

import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;

/**
 * RNF10 - Controles para reducir reportes malintencionados:
 *  - limite de reportes por IP en una ventana de tiempo (solo en memoria, no se persiste la IP: RNF01)
 *  - rechazo de descripciones duplicadas desde el mismo origen
 *  - longitud minima de la descripcion
 */
@Service
public class AntiAbusoService {

    private record Registro(Instant instante, int huellaDescripcion) {}

    /** Maximo de origenes en memoria: acota el consumo aunque lleguen reportes desde muchas IP distintas. */
    static final long MAX_ORIGENES = 100_000;

    private final Map<String, Deque<Registro>> porOrigen;
    private final SimapProperties.AntiAbuso cfg;

    public AntiAbusoService(SimapProperties props) {
        this.cfg = props.antiAbuso();
        // Cache de Guava: un origen sin reportes durante la ventana se elimina solo.
        this.porOrigen = CacheBuilder.newBuilder()
                .maximumSize(MAX_ORIGENES)
                .expireAfterAccess(Duration.ofMinutes(cfg.ventanaMinutos()))
                .<String, Deque<Registro>>build()
                .asMap();
    }

    /** Verifica los controles antes de registrar el reporte (no consume cupo). */
    public void validar(String origen, String descripcion, String honeypot, Long tiempoLlenadoMs) {
        if (honeypot != null && !honeypot.isBlank()) {
            throw ApiException.solicitudInvalida("No se pudo registrar el reporte");
        }
        if (tiempoLlenadoMs != null && tiempoLlenadoMs < cfg.minTiempoLlenadoMs()) {
            throw ApiException.solicitudInvalida("No se pudo registrar el reporte. Revise los datos e intente nuevamente");
        }
        String desc = descripcion == null ? "" : descripcion.trim();
        if (desc.length() < cfg.minCaracteresDescripcion()) {
            throw ApiException.solicitudInvalida("La descripcion debe tener al menos "
                    + cfg.minCaracteresDescripcion() + " caracteres");
        }
        int huella = huella(desc);
        Deque<Registro> cola = porOrigen.computeIfAbsent(origen, k -> new ArrayDeque<>());
        synchronized (cola) {
            purgar(cola);
            if (cola.size() >= cfg.maxReportes()) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Se alcanzo el limite de reportes. Intente nuevamente en unos minutos");
            }
            if (cola.stream().anyMatch(r -> r.huellaDescripcion() == huella)) {
                throw ApiException.conflicto("Ya se registro un reporte con la misma descripcion hace poco");
            }
        }
    }

    /** Registra el reporte ya guardado para los controles siguientes. */
    public void confirmar(String origen, String descripcion) {
        Deque<Registro> cola = porOrigen.computeIfAbsent(origen, k -> new ArrayDeque<>());
        synchronized (cola) {
            purgar(cola);
            cola.addLast(new Registro(Instant.now(), huella(descripcion == null ? "" : descripcion.trim())));
        }
    }

    private void purgar(Deque<Registro> cola) {
        Instant limite = Instant.now().minus(Duration.ofMinutes(cfg.ventanaMinutos()));
        while (!cola.isEmpty() && cola.peekFirst().instante().isBefore(limite)) {
            cola.pollFirst();
        }
    }

    private static int huella(String desc) {
        return desc.toLowerCase().replaceAll("\\s+", " ").hashCode();
    }
}
