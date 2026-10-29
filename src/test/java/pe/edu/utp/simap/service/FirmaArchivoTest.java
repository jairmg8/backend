package pe.edu.utp.simap.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Validación de archivos por firma binaria (magic bytes)")
class FirmaArchivoTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1};
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13, 'I', 'H', 'D', 'R'};
    private static final byte[] MP4 = {0, 0, 0, 24, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm', 0, 0, 2, 0};
    private static final byte[] EXE = {'M', 'Z', (byte) 0x90, 0, 3, 0, 0, 0, 4, 0, 0, 0, (byte) 0xFF, (byte) 0xFF, 0, 0};

    private static MockMultipartFile archivo(String nombre, String mime, byte[] contenido) {
        return new MockMultipartFile("archivos", nombre, mime, contenido);
    }

    @Test
    @DisplayName("reconoce JPEG, PNG y MP4 por su contenido")
    void reconoceFormatos() {
        assertThat(FirmaArchivo.detectar(archivo("a.jpg", "image/jpeg", JPEG))).isEqualTo("image/jpeg");
        assertThat(FirmaArchivo.detectar(archivo("a.png", "image/png", PNG))).isEqualTo("image/png");
        assertThat(FirmaArchivo.detectar(archivo("a.mp4", "video/mp4", MP4))).isEqualTo("video/mp4");
    }

    @Test
    @DisplayName("rechaza un ejecutable renombrado a .jpg aunque declare image/jpeg")
    void rechazaEjecutableDisfrazado() {
        assertThat(FirmaArchivo.detectar(archivo("foto.jpg", "image/jpeg", EXE))).isNull();
    }

    @Test
    @DisplayName("quita el bloque EXIF (GPS, modelo del celular) de un JPEG sin recomprimirlo")
    void quitaExif() {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        b.write(0xFF); b.write(0xD8);                                   // SOI
        byte[] exif = "Exif\0\0GPS-LAT-5.0894".getBytes(StandardCharsets.ISO_8859_1);
        b.write(0xFF); b.write(0xE1); b.write(0); b.write(exif.length + 2); b.writeBytes(exif); // APP1 EXIF
        b.write(0xFF); b.write(0xDA); b.writeBytes(new byte[]{0, 2, 1, 2, 3}); // SOS + datos
        b.write(0xFF); b.write(0xD9);                                   // EOI
        byte[] limpio = FirmaArchivo.jpegSinMetadatos(b.toByteArray());
        String texto = new String(limpio, StandardCharsets.ISO_8859_1);
        assertThat(texto).doesNotContain("Exif").doesNotContain("GPS");
        assertThat(limpio.length).isLessThan(b.size());
        assertThat(FirmaArchivo.detectar(archivo("x.jpg", "image/jpeg", limpio))).isEqualTo("image/jpeg");
    }
}
