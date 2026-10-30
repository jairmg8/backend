package pe.edu.utp.simap.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("IP del cliente (validación con Guava InetAddresses)")
class ClienteIpTest {

    private static MockHttpServletRequest peticion(String xff) {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setRemoteAddr("10.9.9.9");
        if (xff != null) r.addHeader("X-Forwarded-For", xff);
        return r;
    }

    @Test
    @DisplayName("sin proxy de confianza ignora X-Forwarded-For (no se puede falsificar la IP)")
    void ignoraCabeceraSinProxy() {
        assertThat(ClienteIp.de(peticion("1.2.3.4"), false)).isEqualTo("10.9.9.9");
    }

    @ParameterizedTest(name = "acepta {0}")
    @ValueSource(strings = {"190.42.15.8", "2800:200:e840::1", "190.42.15.8, 10.0.0.1"})
    @DisplayName("con proxy de confianza usa la primera IP válida (IPv4 o IPv6)")
    void aceptaIpValida(String xff) {
        assertThat(ClienteIp.de(peticion(xff), true)).isEqualTo(xff.split(",")[0].trim());
    }

    @ParameterizedTest(name = "rechaza {0}")
    @ValueSource(strings = {"999.1.1.1", "1.2.3", "abc::xyz", "1.2.3.4<script>", "localhost"})
    @DisplayName("descarta valores que no son una IP literal y usa la del socket")
    void rechazaIpInvalida(String xff) {
        assertThat(ClienteIp.de(peticion(xff), true)).isEqualTo("10.9.9.9");
    }
}
