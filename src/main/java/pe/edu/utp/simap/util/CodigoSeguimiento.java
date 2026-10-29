package pe.edu.utp.simap.util;

import java.util.Locale;
import java.util.Optional;
import java.util.random.RandomGenerator;
import java.util.regex.Pattern;

/**
 * Codigo publico de seguimiento de un reporte: "SIM-" + 8 caracteres.
 * El alfabeto excluye O/0 e I/1 para que el reportante no los confunda al escribirlos.
 * Desarrollado con TDD (ver CodigoSeguimientoTest).
 */
public final class CodigoSeguimiento {
    private CodigoSeguimiento() {}

    public static final String PREFIJO = "SIM-";
    static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int LARGO = 8;
    private static final Pattern FORMATO = Pattern.compile("^SIM-[" + ALFABETO + "]{" + LARGO + "}$");

    /** Genera un codigo nuevo con el generador recibido (en produccion, SecureRandom). */
    public static String generar(RandomGenerator random) {
        StringBuilder sb = new StringBuilder(PREFIJO.length() + LARGO).append(PREFIJO);
        for (int i = 0; i < LARGO; i++) {
            sb.append(ALFABETO.charAt(random.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }

    /**
     * Normaliza lo que escribe el usuario (espacios, minusculas) y valida el formato.
     * Devuelve vacio si no es un codigo valido, para no consultar la BD con entradas arbitrarias.
     */
    public static Optional<String> normalizar(String entrada) {
        if (entrada == null) return Optional.empty();
        String codigo = entrada.trim().toUpperCase(Locale.ROOT);
        return FORMATO.matcher(codigo).matches() ? Optional.of(codigo) : Optional.empty();
    }
}
