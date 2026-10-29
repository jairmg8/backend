package pe.edu.utp.simap.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "simap")
public record SimapProperties(String zonaHoraria,
                              Jwt jwt,
                              Cors cors,
                              Storage storage,
                              AntiAbuso antiAbuso,
                              Seguridad seguridad,
                              AdminInicial adminInicial) {

    public record Jwt(String secret, long expiracionMinutos) {}

    public record Cors(List<String> origenes) {}

    public record Storage(String ruta, int maxFotos, int maxVideos, int maxMbFoto, int maxMbVideo) {}

    public record AntiAbuso(int maxReportes, int ventanaMinutos, int minCaracteresDescripcion, long minTiempoLlenadoMs) {}

    /**
     * @param confiarProxy     true solo si el backend esta detras de un proxy/balanceador propio que fija X-Forwarded-For
     * @param claveDatos       clave AES-256 (Base64 de 32 bytes) para cifrar datos personales (DNI)
     * @param versionPolitica  version vigente de la politica de tratamiento de datos personales
     */
    public record Seguridad(boolean confiarProxy,
                            String claveDatos,
                            String versionPolitica,
                            RateLimit rateLimit,
                            Login login) {}

    /** Peticiones por minuto permitidas por IP, segun el tipo de endpoint. */
    public record RateLimit(boolean habilitado, int loginPorMinuto, int publicoEscrituraPorMinuto,
                            int publicoLecturaPorMinuto, int apiPorMinuto) {}

    /** Proteccion contra fuerza bruta en el login. */
    public record Login(int maxIntentos, int maxIntentosPorCuenta, int bloqueoMinutos) {}

    public record AdminInicial(String email, String password) {}
}
