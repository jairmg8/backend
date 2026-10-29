package pe.edu.utp.simap.logging;

import ch.qos.logback.classic.Level;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Log de acceso y requestId por petición")
class RegistroPeticionesFilterTest {

    private final RegistroPeticionesFilter filtro = new RegistroPeticionesFilter(false);
    private CapturaLog captura;

    @BeforeEach
    void capturar() {
        captura = new CapturaLog(RegistroPeticionesFilter.LOGGER);
    }

    @AfterEach
    void soltar() {
        captura.close();
    }

    private static MockHttpServletRequest peticion(String metodo, String uri) {
        MockHttpServletRequest r = new MockHttpServletRequest(metodo, uri);
        r.setRemoteAddr("10.1.2.3");
        return r;
    }

    private static FilterChain responde(int status) {
        return (req, res) -> ((HttpServletResponse) res).setStatus(status);
    }

    @Test
    @DisplayName("asigna un requestId, lo devuelve en X-Request-Id, lo pone en el MDC y lo limpia al terminar")
    void asignaRequestId() throws Exception {
        AtomicReference<String> enMdc = new AtomicReference<>();
        MockHttpServletResponse res = new MockHttpServletResponse();
        filtro.doFilter(peticion("GET", "/api/reportes"), res, (req, r) -> enMdc.set(MDC.get(RegistroPeticionesFilter.MDC_REQUEST_ID)));
        String id = res.getHeader(RegistroPeticionesFilter.CABECERA);
        assertThat(id).matches("[0-9a-f]{12}");
        assertThat(enMdc.get()).isEqualTo(id);
        assertThat(MDC.get(RegistroPeticionesFilter.MDC_REQUEST_ID)).isNull();
    }

    @Test
    @DisplayName("reutiliza un X-Request-Id válido enviado por el frontend")
    void reutilizaIdValido() throws Exception {
        MockHttpServletRequest req = peticion("GET", "/api/reportes");
        req.addHeader(RegistroPeticionesFilter.CABECERA, "front-1234abcd");
        MockHttpServletResponse res = new MockHttpServletResponse();
        filtro.doFilter(req, res, responde(200));
        assertThat(res.getHeader(RegistroPeticionesFilter.CABECERA)).isEqualTo("front-1234abcd");
    }

    @Test
    @DisplayName("descarta un X-Request-Id malicioso (con salto de línea) y genera uno nuevo")
    void rechazaIdMalicioso() {
        assertThat(RegistroPeticionesFilter.idDe("abc12345\nERROR falso")).matches("[0-9a-f]{12}");
    }

    @Test
    @DisplayName("registra método, ruta, estado, duración, usuario e IP; sin la cadena de consulta")
    void registraAcceso() throws Exception {
        MockHttpServletRequest req = peticion("GET", "/api/reportes");
        req.setQueryString("texto=Juan%20Perez");
        filtro.doFilter(req, new MockHttpServletResponse(), responde(200));
        assertThat(captura.ultimo()).contains("GET /api/reportes -> 200", "usuario=anonimo", "ip=10.1.2.3")
                .doesNotContain("Juan");
        assertThat(captura.eventos().get(0).getLevel()).isEqualTo(Level.INFO);
    }

    @Test
    @DisplayName("en endpoints públicos no registra la IP ni el usuario (anonimato del reportante)")
    void publicoOcultaIp() throws Exception {
        filtro.doFilter(peticion("POST", "/api/public/reportes"), new MockHttpServletResponse(), responde(201));
        assertThat(captura.ultimo()).contains("POST /api/public/reportes -> 201", "ip=oculta", "usuario=-")
                .doesNotContain("10.1.2.3");
    }

    @Test
    @DisplayName("si la petición termina en excepción, registra un 500 con nivel ERROR")
    void excepcionEs500() {
        assertThatThrownBy(() -> filtro.doFilter(peticion("PUT", "/api/reportes/1/estado"), new MockHttpServletResponse(),
                (req, res) -> { throw new IllegalStateException("falla"); })).isInstanceOf(IllegalStateException.class);
        assertThat(captura.ultimo()).contains("-> 500");
        assertThat(captura.eventos().get(0).getLevel()).isEqualTo(Level.ERROR);
        assertThat(MDC.get(RegistroPeticionesFilter.MDC_REQUEST_ID)).isNull();
    }
}
