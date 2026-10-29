package pe.edu.utp.simap.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pe.edu.utp.simap.exception.ApiException;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Política de contraseñas")
class PoliticaPasswordTest {

    @Test
    @DisplayName("acepta una contraseña de 8+ caracteres con letras y números")
    void aceptaValida() {
        assertThatCode(() -> PoliticaPassword.validar("Puerto2026", "ssoma@simap.pe")).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "rechaza \"{0}\"")
    @ValueSource(strings = {"abc12", "soloLetras", "12345678"})
    @DisplayName("rechaza contraseñas cortas, sin números o sin letras")
    void rechazaDebiles(String clave) {
        assertThatThrownBy(() -> PoliticaPassword.validar(clave, "ssoma@simap.pe")).isInstanceOf(ApiException.class);
    }

    @Test
    @DisplayName("rechaza una contraseña que contiene el usuario del correo")
    void rechazaConUsuario() {
        assertThatThrownBy(() -> PoliticaPassword.validar("Ssoma2026x", "ssoma@simap.pe"))
                .isInstanceOf(ApiException.class).hasMessageContaining("usuario");
    }
}
