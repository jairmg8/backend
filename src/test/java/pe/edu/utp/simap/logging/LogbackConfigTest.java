package pe.edu.utp.simap.logging;

import ch.qos.logback.classic.LoggerContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.logging.LoggingInitializationContext;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Carga el logback-spring.xml real (como lo hace Spring Boot) y verifica a qué archivo va cada log. */
@DisplayName("Configuración de Logback (logback-spring.xml)")
class LogbackConfigTest {

    private LoggingSystem sistema;

    @AfterEach
    void restaurar() {
        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        sistema.cleanUp();
        ctx.reset(); // deja Logback limpio para las demas pruebas
    }

    @Test
    @DisplayName("separa los logs en simap, acceso, seguridad y errores, con el requestId en cada línea")
    void archivosSeparados(@TempDir Path dir) throws Exception {
        sistema = LoggingSystem.get(getClass().getClassLoader());
        sistema.beforeInitialize();
        MockEnvironment env = new MockEnvironment().withProperty("logging.file.path", dir.toString());
        sistema.initialize(new LoggingInitializationContext(env), "classpath:logback-spring.xml", null);

        MDC.put(RegistroPeticionesFilter.MDC_REQUEST_ID, "prueba123456");
        LoggerFactory.getLogger("pe.edu.utp.simap.service.ReporteService").info("Reporte 10 cambia de EN_PROCESO a CERRADO");
        LoggerFactory.getLogger(RegistroPeticionesFilter.LOGGER).info("GET /api/reportes -> 200 en 12 ms");
        EventosSeguridad.loginFallido("ssoma@simap.pe", "10.0.0.5", "contrasena incorrecta");
        LoggerFactory.getLogger("pe.edu.utp.simap.exception.GlobalExceptionHandler").error("Error no controlado");
        MDC.clear();
        ((LoggerContext) LoggerFactory.getILoggerFactory()).stop(); // vacia las colas asincronas

        String general = Files.readString(dir.resolve("simap.log"));
        String acceso = Files.readString(dir.resolve("simap-acceso.log"));
        String seguridad = Files.readString(dir.resolve("simap-seguridad.log"));
        String errores = Files.readString(dir.resolve("simap-errores.log"));

        assertThat(general).contains("[prueba123456]", "Reporte 10 cambia", "LOGIN_FALLIDO").doesNotContain("GET /api/reportes");
        assertThat(acceso).contains("GET /api/reportes -> 200").doesNotContain("LOGIN_FALLIDO");
        assertThat(seguridad).contains("WARN", "LOGIN_FALLIDO usuario=ss***@simap.pe").doesNotContain("Reporte 10");
        assertThat(errores).contains("ERROR", "Error no controlado").doesNotContain("Reporte 10");
    }
}
