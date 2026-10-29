package pe.edu.utp.simap.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pe.edu.utp.simap.TestDatos;
import pe.edu.utp.simap.exception.ApiException;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Protección contra fuerza bruta en el login")
class IntentosLoginServiceTest {

    private final IntentosLoginService intentos = new IntentosLoginService(TestDatos.props());

    @Test
    @DisplayName("bloquea la cuenta desde esa IP al 5.º intento fallido (HTTP 429)")
    void bloqueaTrasCincoFallos() {
        for (int i = 0; i < 4; i++) intentos.fallo("ssoma@simap.pe", "10.0.0.1");
        assertThatCode(() -> intentos.verificar("ssoma@simap.pe", "10.0.0.1")).doesNotThrowAnyException();
        intentos.fallo("ssoma@simap.pe", "10.0.0.1");
        assertThatThrownBy(() -> intentos.verificar("SSOMA@simap.pe ", "10.0.0.1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
    }

    @Test
    @DisplayName("el bloqueo por cuenta+IP no afecta a la misma cuenta desde otra IP")
    void otraIpNoQuedaBloqueada() {
        for (int i = 0; i < 5; i++) intentos.fallo("ssoma@simap.pe", "10.0.0.1");
        assertThatCode(() -> intentos.verificar("ssoma@simap.pe", "10.0.0.9")).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("bloquea la cuenta tras 20 fallos desde distintas IP (ataque distribuido)")
    void bloqueoDistribuido() {
        for (int i = 0; i < 20; i++) intentos.fallo("ssoma@simap.pe", "10.0.1." + i);
        assertThatThrownBy(() -> intentos.verificar("ssoma@simap.pe", "10.0.2.1")).isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("un login exitoso reinicia el contador")
    void exitoReinicia() {
        for (int i = 0; i < 4; i++) intentos.fallo("ssoma@simap.pe", "10.0.0.1");
        intentos.exito("ssoma@simap.pe", "10.0.0.1");
        for (int i = 0; i < 4; i++) intentos.fallo("ssoma@simap.pe", "10.0.0.1");
        assertThatCode(() -> intentos.verificar("ssoma@simap.pe", "10.0.0.1")).doesNotThrowAnyException();
    }
}
