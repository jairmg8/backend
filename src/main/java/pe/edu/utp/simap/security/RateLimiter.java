package pe.edu.utp.simap.security;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Rate limiting en memoria con algoritmo token bucket (una cubeta por IP y categoria).
 * Las cubetas viven en una cache de Guava con tamano maximo y expiracion por inactividad: aunque un atacante
 * use miles de IP distintas, la memoria queda acotada y las cubetas sin uso se eliminan solas.
 * Para varias instancias del backend se reemplazaria por Redis/Bucket4j; para una instancia es suficiente.
 */
@Component
public class RateLimiter {

    /** Maximo de cubetas simultaneas en memoria (cada una ocupa unos pocos bytes). */
    static final long MAX_CUBETAS = 100_000;
    static final Duration INACTIVIDAD = Duration.ofMinutes(10);

    public record Resultado(boolean permitido, long restantes, long esperarSegundos) {}

    private static final class Cubeta {
        private final double capacidad;
        private final double recargaPorNano;
        private double tokens;
        private long ultimo;

        Cubeta(int porMinuto) {
            this.capacidad = porMinuto;
            this.recargaPorNano = porMinuto / 60_000_000_000d;
            this.tokens = porMinuto;
            this.ultimo = System.nanoTime();
        }

        synchronized Resultado consumir() {
            long ahora = System.nanoTime();
            tokens = Math.min(capacidad, tokens + (ahora - ultimo) * recargaPorNano);
            ultimo = ahora;
            if (tokens >= 1) {
                tokens -= 1;
                return new Resultado(true, (long) tokens, 0);
            }
            long espera = (long) Math.ceil((1 - tokens) / recargaPorNano / 1_000_000_000d);
            return new Resultado(false, 0, Math.max(1, espera));
        }
    }

    private final Cache<String, Cubeta> cubetas;

    public RateLimiter() {
        this(MAX_CUBETAS, INACTIVIDAD);
    }

    RateLimiter(long maximo, Duration inactividad) {
        this.cubetas = CacheBuilder.newBuilder()
                .maximumSize(maximo)
                .expireAfterAccess(inactividad)
                .build();
    }

    public Resultado consumir(String categoria, String clave, int porMinuto) {
        return cubetas.asMap().computeIfAbsent(categoria + "|" + clave, k -> new Cubeta(porMinuto)).consumir();
    }

    long tamanio() {
        cubetas.cleanUp();
        return cubetas.size();
    }
}
