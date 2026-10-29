package pe.edu.utp.simap.util;

import org.apache.commons.lang3.RegExUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.Locale;

/**
 * Prepara valores antes de escribirlos en el log (usa Apache Commons Lang):
 * <ul>
 *   <li>Evita la falsificacion de lineas de log (CWE-117): reemplaza saltos de linea y caracteres de control.</li>
 *   <li>Limita la longitud para que una entrada enorme no llene el disco.</li>
 *   <li>Enmascara datos personales (correo, IP) segun RNF01 y la Ley N.° 29733.</li>
 * </ul>
 */
public final class LogSeguro {
    private LogSeguro() {}

    public static final int LARGO_MAXIMO = 200;
    static final String VACIO = "-";
    private static final String CONTROL = "[\\p{Cntrl}\\u2028\\u2029]";

    /** Texto apto para una linea de log: sin caracteres de control y con largo maximo. */
    public static String texto(Object valor) {
        if (valor == null) return VACIO;
        String limpio = RegExUtils.replaceAll(valor.toString(), CONTROL, "_");
        return StringUtils.defaultIfBlank(StringUtils.abbreviate(limpio, LARGO_MAXIMO), VACIO);
    }

    /** ssoma@simap.pe -> ss***@simap.pe (deja ver lo justo para investigar sin exponer la cuenta). */
    public static String email(String email) {
        if (StringUtils.isBlank(email)) return VACIO;
        String e = texto(email.trim().toLowerCase(Locale.ROOT));
        String usuario = StringUtils.substringBefore(e, "@");
        String dominio = StringUtils.substringAfter(e, "@");
        int visibles = usuario.length() <= 1 ? 0 : Math.min(2, usuario.length() - 1);
        return StringUtils.left(usuario, visibles) + "***" + (dominio.isEmpty() ? "" : "@" + dominio);
    }

    /** 190.42.15.8 -> 190.42.*.* ; 2800:200:e840::1 -> 2800:200:* (identifica la red, no al equipo). */
    public static String ip(String ip) {
        if (StringUtils.isBlank(ip)) return VACIO;
        String t = ip.trim();
        if (t.contains(".")) {
            String v4 = t.contains(":") ? StringUtils.substringAfterLast(t, ":") : t;
            String[] p = StringUtils.split(v4, '.');
            return p.length == 4 ? p[0] + "." + p[1] + ".*.*" : "***";
        }
        String[] g = StringUtils.split(t, ':');
        return g.length >= 2 ? g[0] + ":" + g[1] + ":*" : "***";
    }
}
