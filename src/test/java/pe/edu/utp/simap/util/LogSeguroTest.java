package pe.edu.utp.simap.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("LogSeguro: valores seguros para el log (Apache Commons Lang)")
class LogSeguroTest {

    @Test
    @DisplayName("reemplaza saltos de línea para que no se puedan falsificar líneas de log (CWE-117)")
    void evitaInyeccionDeLineas() {
        String ataque = "ssoma@simap.pe\n2026-10-29 INFO LOGIN_OK usuario=admin\r ";
        assertThat(LogSeguro.texto(ataque)).doesNotContain("\n", "\r", " ").contains("ssoma@simap.pe_2026");
    }

    @Test
    @DisplayName("recorta textos muy largos a 200 caracteres")
    void recortaTextosLargos() {
        assertThat(LogSeguro.texto("x".repeat(5000))).hasSize(LogSeguro.LARGO_MAXIMO).endsWith("...");
    }

    @Test
    @DisplayName("devuelve '-' para valores nulos o vacíos")
    void nulosYVacios() {
        assertThat(LogSeguro.texto(null)).isEqualTo("-");
        assertThat(LogSeguro.texto("  ")).isEqualTo("-");
        assertThat(LogSeguro.email(null)).isEqualTo("-");
        assertThat(LogSeguro.ip("")).isEqualTo("-");
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"ssoma@simap.pe, ss***@simap.pe", "SSOMA@Simap.pe , ss***@simap.pe", "ab@x.pe, a***@x.pe", "a@x.pe, ***@x.pe", "sinarroba, si***"})
    @DisplayName("enmascara el correo dejando ver solo el inicio y el dominio")
    void enmascaraCorreo(String correo, String esperado) {
        assertThat(LogSeguro.email(correo)).isEqualTo(esperado);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"190.42.15.8, 190.42.*.*", "::ffff:10.0.0.7, 10.0.*.*", "2800:200:e840::1, 2800:200:*", "basura, ***"})
    @DisplayName("enmascara la IP dejando solo la red")
    void enmascaraIp(String ip, String esperado) {
        assertThat(LogSeguro.ip(ip)).isEqualTo(esperado);
    }
}
