package pe.edu.utp.simap.security;

import com.google.common.net.InetAddresses;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Obtiene la IP del cliente. X-Forwarded-For solo se usa si el backend esta detras de un proxy
 * de confianza; de lo contrario cualquiera podria falsificarla para evadir el rate limiting.
 */
public final class ClienteIp {
    private ClienteIp() {}

    public static String de(HttpServletRequest request, boolean confiarProxy) {
        if (confiarProxy) {
            String xff = request.getHeader("X-Forwarded-For");
            if (xff != null && !xff.isBlank()) {
                String ip = xff.split(",")[0].trim();
                // Guava valida que sea una IPv4/IPv6 literal (sin resolver DNS); cualquier otro texto se descarta
                if (ip.length() <= 45 && InetAddresses.isInetAddress(ip)) return ip;
            }
        }
        return request.getRemoteAddr();
    }
}
