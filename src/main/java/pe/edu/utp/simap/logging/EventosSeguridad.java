package pe.edu.utp.simap.logging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pe.edu.utp.simap.security.UsuarioActual;
import pe.edu.utp.simap.util.LogSeguro;

/**
 * Eventos de seguridad en un log propio (logs/simap-seguridad.log), con un codigo fijo al inicio
 * para poder buscarlos o generar alertas: LOGIN_OK, LOGIN_FALLIDO, LOGIN_BLOQUEADO, ACCESO_DENEGADO,
 * LIMITE_EXCEDIDO y DATO_PERSONAL. Nunca registra contrasenas, tokens ni el numero de DNI.
 */
public final class EventosSeguridad {
    private EventosSeguridad() {}

    public static final String LOGGER = "pe.edu.utp.simap.SEGURIDAD";
    private static final Logger log = LoggerFactory.getLogger(LOGGER);

    public static void loginExitoso(String email, String ip, Integer idUsuario, String rol) {
        log.info("LOGIN_OK usuario={} id={} rol={} ip={}", LogSeguro.email(email), idUsuario, LogSeguro.texto(rol), LogSeguro.texto(ip));
    }

    public static void loginFallido(String email, String ip, String motivo) {
        log.warn("LOGIN_FALLIDO usuario={} motivo={} ip={}", LogSeguro.email(email), LogSeguro.texto(motivo), LogSeguro.texto(ip));
    }

    /** @param alcance "cuenta+ip" (fuerza bruta desde un equipo) o "cuenta" (ataque distribuido) */
    public static void loginBloqueado(String email, String ip, String alcance, int minutos) {
        log.warn("LOGIN_BLOQUEADO usuario={} alcance={} minutos={} ip={}", LogSeguro.email(email), alcance, minutos, LogSeguro.texto(ip));
    }

    public static void accesoDenegado(int status, String metodo, String uri, String detalle) {
        log.warn("ACCESO_DENEGADO status={} {} {} usuario={} detalle={}", status, LogSeguro.texto(metodo), LogSeguro.texto(uri),
                usuarioActual(), LogSeguro.texto(detalle));
    }

    /** En los endpoints publicos la IP se enmascara para no identificar al reportante (RNF01). */
    public static void limiteExcedido(String categoria, String ip, String uri) {
        String ipLog = categoria != null && categoria.startsWith("publico") ? LogSeguro.ip(ip) : LogSeguro.texto(ip);
        log.warn("LIMITE_EXCEDIDO categoria={} ip={} uri={}", LogSeguro.texto(categoria), ipLog, LogSeguro.texto(uri));
    }

    /** Acceso a datos personales (Ley N.° 29733): quien vio o valido un DNI. Nunca incluye el numero. */
    public static void datoPersonal(Integer idUsuario, Integer idReporte, String accion) {
        log.info("DATO_PERSONAL accion={} reporte={} usuario={}", LogSeguro.texto(accion),
                idReporte == null ? "-" : idReporte, idUsuario == null ? "-" : idUsuario);
    }

    static String usuarioActual() {
        try {
            return UsuarioActual.obtener().map(u -> String.valueOf(u.id())).orElse("anonimo");
        } catch (RuntimeException e) {
            return "desconocido";
        }
    }
}
