package pe.edu.utp.simap.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.edu.utp.simap.security.ClienteIp;
import pe.edu.utp.simap.util.LogSeguro;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Registra cada peticion HTTP en logs/simap-acceso.log (metodo, ruta, estado, duracion, usuario e IP)
 * y le asigna un identificador (requestId) que aparece en todas las lineas de log de esa peticion (MDC),
 * en la cabecera X-Request-Id y en los errores JSON, para poder rastrearla de punta a punta.
 * <p>
 * No registra el cuerpo, la cadena de consulta, el token ni datos personales.
 * En los endpoints publicos no registra la IP ni el usuario (RNF01: anonimato del reportante).
 */
public class RegistroPeticionesFilter extends OncePerRequestFilter {

    public static final String LOGGER = "pe.edu.utp.simap.ACCESO";
    public static final String CABECERA = "X-Request-Id";
    public static final String MDC_REQUEST_ID = "requestId";
    static final long UMBRAL_LENTO_MS = 2000;
    private static final Pattern ID_VALIDO = Pattern.compile("^[A-Za-z0-9._-]{8,64}$");
    private static final Logger log = LoggerFactory.getLogger(LOGGER);

    private final boolean confiarProxy;

    public RegistroPeticionesFilter(boolean confiarProxy) {
        this.confiarProxy = confiarProxy;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String requestId = idDe(request.getHeader(CABECERA));
        MDC.put(MDC_REQUEST_ID, requestId);
        response.setHeader(CABECERA, requestId);
        long inicio = System.nanoTime();
        int status = HttpServletResponse.SC_INTERNAL_SERVER_ERROR; // si sale una excepcion sin controlar
        try {
            chain.doFilter(request, response);
            status = response.getStatus();
        } finally {
            registrar(request, status, (System.nanoTime() - inicio) / 1_000_000);
            MDC.remove(MDC_REQUEST_ID);
        }
    }

    /** Usa el X-Request-Id recibido solo si tiene un formato seguro; si no, genera uno nuevo. */
    static String idDe(String entrante) {
        if (entrante != null && ID_VALIDO.matcher(entrante).matches()) return entrante;
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private void registrar(HttpServletRequest request, int status, long ms) {
        String uri = request.getRequestURI();
        boolean publico = uri != null && uri.startsWith("/api/public/");
        String usuario = publico ? "-" : EventosSeguridad.usuarioActual();
        String ip = publico ? "oculta" : LogSeguro.texto(ClienteIp.de(request, confiarProxy));
        String metodo = LogSeguro.texto(request.getMethod());
        String linea = "{} {} -> {} en {} ms | usuario={} ip={}";
        Object[] args = {metodo, LogSeguro.texto(uri), status, ms, usuario, ip};
        if ("OPTIONS".equals(metodo)) {
            log.debug(linea, args);
        } else if (status >= 500) {
            log.error(linea, args);
        } else if (ms >= UMBRAL_LENTO_MS) {
            log.warn(linea + " LENTA", args);
        } else {
            log.info(linea, args);
        }
    }
}
