package pe.edu.utp.simap.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.logging.EventosSeguridad;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proteccion contra fuerza bruta:
 *  - bloqueo por combinacion cuenta+IP tras N intentos fallidos
 *  - bloqueo de la cuenta tras M intentos fallidos desde cualquier IP (ataques distribuidos)
 */
@Slf4j
@Service
public class IntentosLoginService {

    private static final class Registro {
        int fallos;
        Instant bloqueadoHasta;
        Instant ultimo = Instant.now();
    }

    private final Map<String, Registro> porCuentaIp = new ConcurrentHashMap<>();
    private final Map<String, Registro> porCuenta = new ConcurrentHashMap<>();
    private final SimapProperties.Login cfg;

    public IntentosLoginService(SimapProperties props) {
        this.cfg = props.seguridad().login();
    }

    public void verificar(String email, String ip) {
        Instant ahora = Instant.now();
        for (Registro r : new Registro[]{porCuentaIp.get(clave(email, ip)), porCuenta.get(normal(email))}) {
            if (r != null && r.bloqueadoHasta != null && r.bloqueadoHasta.isAfter(ahora)) {
                long min = Math.max(1, Duration.between(ahora, r.bloqueadoHasta).toMinutes() + 1);
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "Demasiados intentos fallidos. Intente nuevamente en " + min + " minuto(s)");
            }
        }
    }

    public void fallo(String email, String ip) {
        if (registrarFallo(porCuentaIp, clave(email, ip), cfg.maxIntentos())) {
            EventosSeguridad.loginBloqueado(email, ip, "cuenta+ip", cfg.bloqueoMinutos());
        }
        if (registrarFallo(porCuenta, normal(email), cfg.maxIntentosPorCuenta())) {
            EventosSeguridad.loginBloqueado(email, ip, "cuenta", cfg.bloqueoMinutos());
        }
    }

    public void exito(String email, String ip) {
        porCuentaIp.remove(clave(email, ip));
        porCuenta.remove(normal(email));
    }

    /** @return true si este fallo dejo bloqueada la clave */
    private boolean registrarFallo(Map<String, Registro> mapa, String clave, int max) {
        Registro r = mapa.computeIfAbsent(clave, k -> new Registro());
        synchronized (r) {
            if (r.bloqueadoHasta != null && r.bloqueadoHasta.isBefore(Instant.now())) {
                r.fallos = 0;
                r.bloqueadoHasta = null;
            }
            r.fallos++;
            r.ultimo = Instant.now();
            if (r.fallos >= max) {
                r.bloqueadoHasta = Instant.now().plus(Duration.ofMinutes(cfg.bloqueoMinutos()));
                return true;
            }
            return false;
        }
    }

    @Scheduled(fixedDelayString = "PT10M")
    public void limpiar() {
        Instant limite = Instant.now().minus(Duration.ofMinutes(Math.max(30, cfg.bloqueoMinutos() * 2L)));
        porCuentaIp.entrySet().removeIf(e -> e.getValue().ultimo.isBefore(limite));
        porCuenta.entrySet().removeIf(e -> e.getValue().ultimo.isBefore(limite));
    }

    private static String normal(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private static String clave(String email, String ip) {
        return normal(email) + "|" + ip;
    }
}
