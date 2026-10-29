package pe.edu.utp.simap.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import pe.edu.utp.simap.config.SimapProperties;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Cifrado AES-256-GCM para datos personales en reposo (DNI). Ley N.° 29733 - Proteccion de Datos Personales.
 * Formato almacenado: "v1:" + Base64(IV[12] + texto cifrado + tag[16]).
 */
@Slf4j
@Component
public class CifradoDatos {

    private static final String PREFIJO = "v1:";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static volatile SecretKey clave;

    public CifradoDatos(SimapProperties props) {
        String b64 = props.seguridad().claveDatos();
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(b64);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("simap.seguridad.clave-datos debe estar en Base64", e);
        }
        if (bytes.length != 32) {
            throw new IllegalStateException("simap.seguridad.clave-datos debe ser Base64 de 32 bytes (AES-256)");
        }
        if (b64.startsWith("U0lNQVAt")) {
            log.warn("Se esta usando la clave de cifrado de DESARROLLO. Defina SIMAP_DATA_KEY en produccion.");
        }
        clave = new SecretKeySpec(bytes, "AES");
    }

    public static String cifrar(String texto) {
        if (texto == null) return null;
        try {
            byte[] iv = new byte[12];
            RANDOM.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, requerirClave(), new GCMParameterSpec(128, iv));
            byte[] cifrado = c.doFinal(texto.getBytes(StandardCharsets.UTF_8));
            return PREFIJO + Base64.getEncoder().encodeToString(ByteBuffer.allocate(iv.length + cifrado.length)
                    .put(iv).put(cifrado).array());
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo cifrar el dato", e);
        }
    }

    public static String descifrar(String almacenado) {
        if (almacenado == null) return null;
        if (!almacenado.startsWith(PREFIJO)) return almacenado; // dato legado sin cifrar
        try {
            byte[] todo = Base64.getDecoder().decode(almacenado.substring(PREFIJO.length()));
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, requerirClave(), new GCMParameterSpec(128, todo, 0, 12));
            return new String(c.doFinal(todo, 12, todo.length - 12), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo descifrar el dato", e);
        }
    }

    /** Enmascara un DNI dejando visibles los ultimos 3 digitos. */
    public static String enmascarar(String dni) {
        if (dni == null || dni.length() < 4) return dni == null ? null : "****";
        return "*".repeat(dni.length() - 3) + dni.substring(dni.length() - 3);
    }

    private static SecretKey requerirClave() {
        if (clave == null) throw new IllegalStateException("Clave de cifrado no inicializada");
        return clave;
    }
}
