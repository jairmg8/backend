package pe.edu.utp.simap.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.MDC;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.logging.EventosSeguridad;
import pe.edu.utp.simap.logging.RegistroPeticionesFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;

/**
 * Limita la cantidad de peticiones por IP y por tipo de endpoint. Responde 429 con Retry-After.
 * Se registra dentro de la cadena de Spring Security (antes de validar el JWT), no como bean de servlet.
 */
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter limiter;
    private final SimapProperties.RateLimit cfg;
    private final boolean confiarProxy;

    public RateLimitFilter(RateLimiter limiter, SimapProperties props) {
        this.limiter = limiter;
        this.cfg = props.seguridad().rateLimit();
        this.confiarProxy = props.seguridad().confiarProxy();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !cfg.habilitado() || "OPTIONS".equalsIgnoreCase(request.getMethod())
                || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        String metodo = request.getMethod();
        String categoria;
        int limite;
        if (uri.equals("/api/auth/login")) {
            categoria = "login";
            limite = cfg.loginPorMinuto();
        } else if (uri.startsWith("/api/public/")) {
            boolean lectura = "GET".equalsIgnoreCase(metodo);
            categoria = lectura ? "publico-lectura" : "publico-escritura";
            limite = lectura ? cfg.publicoLecturaPorMinuto() : cfg.publicoEscrituraPorMinuto();
        } else {
            categoria = "api";
            limite = cfg.apiPorMinuto();
        }

        String ip = ClienteIp.de(request, confiarProxy);
        RateLimiter.Resultado r = limiter.consumir(categoria, ip, limite);
        response.setHeader("X-RateLimit-Limit", String.valueOf(limite));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(r.restantes()));
        if (!r.permitido()) {
            EventosSeguridad.limiteExcedido(categoria, ip, uri);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(r.esperarSegundos()));
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"fecha\":\"" + OffsetDateTime.now() + "\",\"status\":429,"
                    + "\"error\":\"Too Many Requests\",\"mensaje\":\"Demasiadas solicitudes. Intente nuevamente en "
                    + r.esperarSegundos() + " segundos\",\"requestId\":\"" + MDC.get(RegistroPeticionesFilter.MDC_REQUEST_ID) + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
