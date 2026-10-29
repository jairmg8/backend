package pe.edu.utp.simap.security;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pe.edu.utp.simap.TestDatos;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.config.SimapProperties.Seguridad;

import java.util.Base64;

import static org.assertj.core.api.Assertions.*;

@DisplayName("Cifrado AES-256-GCM del DNI")
class CifradoDatosTest {

    @BeforeAll
    static void inicializarClave() {
        new CifradoDatos(TestDatos.props());
    }

    @Test
    @DisplayName("cifra y descifra el DNI sin perder información")
    void idaYVuelta() {
        String guardado = CifradoDatos.cifrar("45871236");
        assertThat(guardado).startsWith("v1:").doesNotContain("45871236");
        assertThat(CifradoDatos.descifrar(guardado)).isEqualTo("45871236");
    }

    @Test
    @DisplayName("el mismo DNI produce textos cifrados distintos (IV aleatorio)")
    void ivAleatorio() {
        assertThat(CifradoDatos.cifrar("45871236")).isNotEqualTo(CifradoDatos.cifrar("45871236"));
    }

    @Test
    @DisplayName("detecta un dato alterado en la BD (etiqueta GCM)")
    void detectaAlteracion() {
        byte[] b = Base64.getDecoder().decode(CifradoDatos.cifrar("45871236").substring(3));
        b[b.length - 1] ^= 1;
        String alterado = "v1:" + Base64.getEncoder().encodeToString(b);
        assertThatThrownBy(() -> CifradoDatos.descifrar(alterado)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("enmascara el DNI dejando visibles solo los 3 últimos dígitos")
    void enmascara() {
        assertThat(CifradoDatos.enmascarar("45871236")).isEqualTo("*****236");
    }

    @Test
    @DisplayName("no arranca con una clave que no tenga 32 bytes")
    void claveInvalida() {
        SimapProperties p = TestDatos.props();
        SimapProperties mala = new SimapProperties(p.zonaHoraria(), p.jwt(), p.cors(), p.storage(), p.antiAbuso(),
                new Seguridad(false, Base64.getEncoder().encodeToString(new byte[16]), "v1", null, p.seguridad().login()), null);
        assertThatThrownBy(() -> new CifradoDatos(mala)).isInstanceOf(IllegalStateException.class);
        new CifradoDatos(TestDatos.props()); // deja la clave valida para las demas pruebas
    }
}
