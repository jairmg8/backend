package pe.edu.utp.simap.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/** Deteccion del tipo real de archivo por su firma binaria y limpieza de metadatos de imagenes. */
final class FirmaArchivo {
    private FirmaArchivo() {}

    private static final Set<String> MARCAS_HEIC = Set.of("heic", "heix", "hevc", "hevx", "heim", "heis", "mif1", "msf1");

    /** Devuelve el MIME real (image/jpeg, image/png, image/webp, image/heic, video/mp4, video/quicktime, video/3gpp, video/webm) o null. */
    static String detectar(MultipartFile archivo) {
        byte[] h = new byte[16];
        int n;
        try (InputStream in = archivo.getInputStream()) {
            n = in.readNBytes(h, 0, h.length);
        } catch (IOException e) {
            return null;
        }
        if (n >= 3 && u(h[0]) == 0xFF && u(h[1]) == 0xD8 && u(h[2]) == 0xFF) return "image/jpeg";
        if (n >= 8 && u(h[0]) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && u(h[4]) == 0x0D && u(h[5]) == 0x0A && u(h[6]) == 0x1A && u(h[7]) == 0x0A) return "image/png";
        if (n >= 12 && ascii(h, 0, 4).equals("RIFF") && ascii(h, 8, 4).equals("WEBP")) return "image/webp";
        if (n >= 12 && ascii(h, 4, 4).equals("ftyp")) {
            String marca = ascii(h, 8, 4);
            if (MARCAS_HEIC.contains(marca)) return "image/heic";
            if (marca.equals("qt  ")) return "video/quicktime";
            if (marca.startsWith("3g")) return "video/3gpp";
            if (marca.startsWith("avif") || marca.startsWith("avis")) return null;
            return "video/mp4";
        }
        if (n >= 4 && u(h[0]) == 0x1A && u(h[1]) == 0x45 && u(h[2]) == 0xDF && u(h[3]) == 0xA3) return "video/webm";
        return null;
    }

    /**
     * Elimina de un JPEG los segmentos APP1..APP15 (EXIF, XMP, IPTC, GPS...) y comentarios, sin recomprimir.
     * Se conservan APP0 (JFIF) y APP14 (Adobe, necesario para los colores).
     */
    static byte[] jpegSinMetadatos(byte[] d) {
        if (d.length < 4 || u(d[0]) != 0xFF || u(d[1]) != 0xD8) return d;
        ByteArrayOutputStream out = new ByteArrayOutputStream(d.length);
        out.write(0xFF);
        out.write(0xD8);
        int i = 2;
        while (i + 4 <= d.length) {
            if (u(d[i]) != 0xFF) break;
            int marca = u(d[i + 1]);
            if (marca == 0xDA) break; // inicio de los datos de imagen: se copia el resto tal cual
            if (marca == 0x01 || (marca >= 0xD0 && marca <= 0xD8)) {
                out.write(d, i, 2);
                i += 2;
                continue;
            }
            int largo = (u(d[i + 2]) << 8) | u(d[i + 3]);
            if (largo < 2 || i + 2 + largo > d.length) break;
            boolean quitar = (marca >= 0xE1 && marca <= 0xEF && marca != 0xEE) || marca == 0xFE;
            if (!quitar) out.write(d, i, 2 + largo);
            i += 2 + largo;
        }
        out.write(d, i, d.length - i);
        return out.toByteArray();
    }

    /** Elimina de un PNG los bloques de texto, fecha y EXIF (tEXt, zTXt, iTXt, tIME, eXIf). */
    static byte[] pngSinMetadatos(byte[] d) {
        if (d.length < 8) return d;
        Set<String> quitar = Set.of("tEXt", "zTXt", "iTXt", "tIME", "eXIf");
        ByteArrayOutputStream out = new ByteArrayOutputStream(d.length);
        out.write(d, 0, 8);
        int i = 8;
        while (i + 12 <= d.length) {
            long largo = ((long) u(d[i]) << 24) | (u(d[i + 1]) << 16) | (u(d[i + 2]) << 8) | u(d[i + 3]);
            long total = 12 + largo;
            if (largo < 0 || i + total > d.length) break;
            String tipo = ascii(d, i + 4, 4);
            if (!quitar.contains(tipo)) out.write(d, i, (int) total);
            i += (int) total;
        }
        if (i < d.length) out.write(d, i, d.length - i);
        return out.toByteArray();
    }

    private static int u(byte b) {
        return b & 0xFF;
    }

    private static String ascii(byte[] b, int desde, int n) {
        return new String(b, desde, n, StandardCharsets.ISO_8859_1);
    }
}
