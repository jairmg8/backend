package pe.edu.utp.simap.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import pe.edu.utp.simap.TestDatos;
import pe.edu.utp.simap.exception.ApiException;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Anti-abuso del formulario público (RNF10)")
class AntiAbusoServiceTest {

    private final AntiAbusoService anti = new AntiAbusoService(TestDatos.props());
    private static final String DESC = "Personal trabajando sin arnés en altura cerca de la grúa";

    private static HttpStatus estado(Throwable e) {
        return ((ApiException) e).getStatus();
    }

    @Test
    @DisplayName("rechaza si un bot llenó el campo trampa (honeypot)")
    void honeypot() {
        assertThatThrownBy(() -> anti.validar("ip1", DESC, "http://spam", 5000L)).isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("rechaza un formulario completado en menos de 2,5 s")
    void demasiadoRapido() {
        assertThatThrownBy(() -> anti.validar("ip1", DESC, null, 800L)).isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("exige una descripción de al menos 15 caracteres")
    void descripcionCorta() {
        assertThatThrownBy(() -> anti.validar("ip1", "fuga", null, 5000L)).hasMessageContaining("15");
    }

    @Test
    @DisplayName("rechaza la misma descripción repetida desde el mismo origen (409)")
    void duplicado() {
        anti.validar("ip1", DESC, null, 5000L);
        anti.confirmar("ip1", DESC);
        assertThatThrownBy(() -> anti.validar("ip1", "  " + DESC.toUpperCase() + " ", null, 5000L))
                .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @DisplayName("permite 5 reportes por origen en 10 minutos y bloquea el 6.º (429)")
    void limitePorOrigen() {
        for (int i = 1; i <= 5; i++) anti.confirmar("ip2", DESC + " #" + i);
        assertThatThrownBy(() -> anti.validar("ip2", DESC + " #6", null, 5000L))
                .satisfies(e -> assertThat(estado(e)).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        assertThatCode(() -> anti.validar("ip3", DESC, null, 5000L)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("validar no consume cupo: solo un reporte guardado (confirmar) cuenta")
    void validarNoConsume() {
        for (int i = 0; i < 10; i++) anti.validar("ip4", DESC, null, 5000L);
        assertThatCode(() -> anti.validar("ip4", DESC, null, 5000L)).doesNotThrowAnyException();
    }
}
