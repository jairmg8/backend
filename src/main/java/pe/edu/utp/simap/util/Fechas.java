package pe.edu.utp.simap.util;

import java.time.*;

/**
 * La BD guarda fechas en UTC (SYSUTCDATETIME). Estas utilidades centralizan la conversion.
 */
public final class Fechas {
    private Fechas() {}

    public static LocalDateTime ahoraUtc() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }

    /** Convierte un LocalDateTime UTC de la BD a OffsetDateTime (se serializa como ISO con 'Z'). */
    public static OffsetDateTime aJson(LocalDateTime utc) {
        return utc == null ? null : utc.atOffset(ZoneOffset.UTC);
    }

    /** Inicio del dia local (ej. America/Lima) expresado en UTC. */
    public static LocalDateTime inicioDiaUtc(LocalDate fecha, ZoneId zona) {
        return fecha.atStartOfDay(zona).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
    }

    /** Inicio del dia siguiente local expresado en UTC (limite exclusivo). */
    public static LocalDateTime finDiaUtcExclusivo(LocalDate fecha, ZoneId zona) {
        return inicioDiaUtc(fecha.plusDays(1), zona);
    }

    public static LocalDateTime utcALocal(LocalDateTime utc, ZoneId zona) {
        return utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(zona).toLocalDateTime();
    }
}
