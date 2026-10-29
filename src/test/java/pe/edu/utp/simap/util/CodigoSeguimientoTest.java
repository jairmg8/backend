package pe.edu.utp.simap.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.security.SecureRandom;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TDD (3.er Avance): estas pruebas se escribieron ANTES que la clase CodigoSeguimiento.
 * Ciclo: rojo (no compila / falla) -> verde (implementacion minima) -> refactor (ReporteService la usa).
 */
@DisplayName("Código de seguimiento SIM-XXXXXXXX")
class CodigoSeguimientoTest {

    private final SecureRandom random = new SecureRandom();

    @RepeatedTest(50)
    @DisplayName("genera SIM- seguido de 8 caracteres del alfabeto sin ambigüedades")
    void generaFormatoValido() {
        String codigo = CodigoSeguimiento.generar(random);
        assertThat(codigo).matches("^SIM-[ABCDEFGHJKLMNPQRSTUVWXYZ23456789]{8}$");
        assertThat(codigo.substring(4)).doesNotContain("O", "0", "I", "1");
    }

    @Test
    @DisplayName("un código generado siempre pasa su propia validación")
    void generadoEsValido() {
        String codigo = CodigoSeguimiento.generar(random);
        assertThat(CodigoSeguimiento.normalizar(codigo)).contains(codigo);
    }

    @Test
    @DisplayName("normaliza espacios y minúsculas que escribe el usuario")
    void normalizaEntradaDelUsuario() {
        assertThat(CodigoSeguimiento.normalizar("  sim-abcd2345 ")).contains("SIM-ABCD2345");
    }

    @ParameterizedTest(name = "rechaza \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "SIM-ABC", "SIM-ABCD23456", "ABC-ABCD2345", "SIMABCD2345", "SIM-ABCD234O",
            "SIM-ABCD2341", "SIM-' OR 1=1", "SIM-ÁBCD2345", "SIM-ABCD2345;DROP"})
    @DisplayName("rechaza entradas con formato inválido antes de consultar la BD")
    void rechazaFormatoInvalido(String entrada) {
        assertThat(CodigoSeguimiento.normalizar(entrada)).isEmpty();
    }
}
