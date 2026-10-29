package pe.edu.utp.simap.logging;

import ch.qos.logback.classic.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Eventos de seguridad en el log")
class EventosSeguridadTest {

    private CapturaLog captura;

    @BeforeEach
    void capturar() {
        captura = new CapturaLog(EventosSeguridad.LOGGER);
    }

    @AfterEach
    void soltar() {
        captura.close();
    }

    @Test
    @DisplayName("LOGIN_FALLIDO enmascara el correo y es WARN")
    void loginFallido() {
        EventosSeguridad.loginFallido("ssoma@simap.pe", "10.0.0.5", "contrasena incorrecta");
        assertThat(captura.ultimo()).startsWith("LOGIN_FALLIDO").contains("ss***@simap.pe", "contrasena incorrecta", "10.0.0.5")
                .doesNotContain("ssoma@");
        assertThat(captura.eventos().get(0).getLevel()).isEqualTo(Level.WARN);
    }

    @Test
    @DisplayName("un correo con salto de línea no puede inventar una línea LOGIN_OK")
    void sinInyeccion() {
        EventosSeguridad.loginFallido("x@y.pe\nLOGIN_OK usuario=admin", "10.0.0.5", "contrasena incorrecta");
        assertThat(captura.ultimo()).doesNotContain("\n");
    }

    @Test
    @DisplayName("LIMITE_EXCEDIDO enmascara la IP en endpoints públicos y la deja completa en la API interna")
    void limiteExcedido() {
        EventosSeguridad.limiteExcedido("publico-escritura", "190.42.15.8", "/api/public/reportes");
        assertThat(captura.ultimo()).contains("190.42.*.*").doesNotContain("190.42.15.8");
        EventosSeguridad.limiteExcedido("api", "10.0.0.5", "/api/reportes");
        assertThat(captura.ultimo()).contains("ip=10.0.0.5");
    }

    @Test
    @DisplayName("LOGIN_BLOQUEADO indica alcance y minutos; DATO_PERSONAL registra quién vio un DNI sin el número")
    void bloqueoYDatoPersonal() {
        EventosSeguridad.loginBloqueado("ssoma@simap.pe", "10.0.0.5", "cuenta+ip", 15);
        assertThat(captura.ultimo()).contains("LOGIN_BLOQUEADO", "alcance=cuenta+ip", "minutos=15");
        EventosSeguridad.datoPersonal(1, 85, "DNI_VISUALIZADO");
        assertThat(captura.ultimo()).isEqualTo("DATO_PERSONAL accion=DNI_VISUALIZADO reporte=85 usuario=1");
    }
}
