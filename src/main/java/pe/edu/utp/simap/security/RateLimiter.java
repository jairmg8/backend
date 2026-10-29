package pe.edu.utp.simap.security;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting en memoria con algoritmo token bucket (una cubeta por IP y categoria).
 * Para varias instancias del backend se reemplazaria por Redis/Bucket4j; para una instancia es suficiente.
 */
@Component
public class RateLimiter {

    public record Resultado(boolean permitido, long restantes, long esperarSegundos) {}

    private static final class Cubeta {
        private final double capacidad;
        private final double recargaPorNano;
        private double tokens;
        private long ultimo;
        private volatile long ultimoUso;

        Cubeta(int porMinuto) {
            this.capacidad = porMinuto;
            this.recargaPorNano = porMinuto / 60_000_000_000d;
            this.tokens = porMinuto;
            this.ultimo = System.nanoTime();
            this.ultimoUso = System.currentTimeMillis();
        }

        synchronized Resultado consumir() {
            long ahora = System.nanoTime();
            tokens = Math.min(capacidad, tokens + (ahora - ultimo) * recargaPorNano);
            ultimo = ahora;
            ultimoUso = System.currentTimeMillis();
            if (tokens >= 1) {
                tokens -= 1;
                return new Resultado(true, (long) tokens, 0);
            }
            long espera = (long) Math.ceil((1 - tokens) / recargaPorNano / 1_000_000_000d);
            return new Resultado(false, 0, Math.max(1, espera));
        }
    }

    private final Map<String, Cubeta> cubetas = new ConcurrentHashMap<>();

    public Resultado consumir(String categoria, String clave, int porMinuto) {
        return cubetas.computeIfAbsent(categoria + "|" + clave, k -> new Cubeta(porMinuto)).consumir();
    }

    /** Libera memoria: elimina cubetas sin uso en los ultimos 10 minutos. */
    @Scheduled(fixedDelayString = "PT5M")
    public void limpiar() {
        long limite = System.currentTimeMillis() - 10 * 60_000L;
        cubetas.entrySet().removeIf(e -> e.getValue().ultimoUso < limite);
    }

    int tamanio() {
        return cubetas.size();
    }
}
