package pe.edu.utp.simap;

import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.config.SimapProperties.*;

/** Configuracion de prueba equivalente a application.yml (sin levantar Spring). */
public final class TestDatos {
    private TestDatos() {}

    /** Clave AES-256 solo para pruebas (Base64 de 32 bytes). */
    public static final String CLAVE_PRUEBA = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    public static SimapProperties props() {
        return new SimapProperties("America/Lima",
                new Jwt("clave-jwt-de-pruebas-con-mas-de-32-caracteres", 480),
                null,
                new Storage("uploads-test", 5, 2, 10, 50),
                new AntiAbuso(5, 10, 15, 2500),
                new Seguridad(false, CLAVE_PRUEBA, "v1.0-2026", new RateLimit(true, 10, 10, 120, 300), new Login(5, 20, 15)),
                null);
    }
}
