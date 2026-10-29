package pe.edu.utp.simap.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.exception.ApiException;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * RF03/RF04 - Guarda fotos y videos en disco (simap.storage.ruta) y devuelve la ruta relativa
 * que se registra en EvidenciaReporte.RutaArchivo.
 */
@Slf4j
@Service
public class AlmacenamientoService {

    public static final String FOTO = "FOTO";
    public static final String VIDEO = "VIDEO";

    private static final Map<String, String> EXT_FOTO = Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/webp", "webp", "image/heic", "heic", "image/heif", "heif");
    private static final Map<String, String> EXT_VIDEO = Map.of(
            "video/mp4", "mp4", "video/quicktime", "mov", "video/webm", "webm", "video/3gpp", "3gp");

    private final Path raiz;
    private final SimapProperties.Storage cfg;

    public AlmacenamientoService(SimapProperties props) throws IOException {
        this.cfg = props.storage();
        this.raiz = Path.of(cfg.ruta()).toAbsolutePath().normalize();
        Files.createDirectories(raiz);
        log.info("Evidencias se almacenan en {}", raiz);
    }

    public record ArchivoValidado(MultipartFile archivo, String tipo, String extension) {}

    /** Valida tipo, tamano y cantidad antes de persistir nada. */
    public List<ArchivoValidado> validar(List<MultipartFile> archivos, long fotosExistentes, long videosExistentes) {
        if (archivos == null) return List.of();
        List<ArchivoValidado> validados = archivos.stream()
                .filter(a -> a != null && !a.isEmpty())
                .map(this::validarUno)
                .toList();
        long fotos = fotosExistentes + validados.stream().filter(v -> FOTO.equals(v.tipo())).count();
        long videos = videosExistentes + validados.stream().filter(v -> VIDEO.equals(v.tipo())).count();
        if (fotos > cfg.maxFotos()) {
            throw ApiException.solicitudInvalida("Maximo " + cfg.maxFotos() + " fotos por reporte");
        }
        if (videos > cfg.maxVideos()) {
            throw ApiException.solicitudInvalida("Maximo " + cfg.maxVideos() + " videos por reporte");
        }
        return validados;
    }

    private ArchivoValidado validarUno(MultipartFile archivo) {
        String declarado = archivo.getContentType() == null ? "" : archivo.getContentType().toLowerCase(Locale.ROOT);
        // RNF05/RNF10: no se confia en el Content-Type ni en la extension: se inspeccionan los "magic bytes".
        String real = FirmaArchivo.detectar(archivo);
        if (real == null) {
            throw ApiException.solicitudInvalida("Archivo no permitido o danado: " + nombreSeguro(archivo));
        }
        boolean esFoto = EXT_FOTO.containsKey(real);
        boolean declaradoFoto = declarado.startsWith("image/");
        boolean declaradoVideo = declarado.startsWith("video/");
        if ((esFoto && declaradoVideo) || (!esFoto && declaradoFoto)) {
            throw ApiException.solicitudInvalida("El contenido del archivo no coincide con su tipo: " + nombreSeguro(archivo));
        }
        if (esFoto) {
            if (archivo.getSize() > cfg.maxMbFoto() * 1024L * 1024L) {
                throw ApiException.solicitudInvalida("Cada foto debe pesar como maximo " + cfg.maxMbFoto() + " MB");
            }
            return new ArchivoValidado(archivo, FOTO, EXT_FOTO.get(real));
        }
        if (archivo.getSize() > cfg.maxMbVideo() * 1024L * 1024L) {
            throw ApiException.solicitudInvalida("Cada video debe pesar como maximo " + cfg.maxMbVideo() + " MB");
        }
        return new ArchivoValidado(archivo, VIDEO, EXT_VIDEO.get(real));
    }

    private static String nombreSeguro(MultipartFile f) {
        String n = f.getOriginalFilename() == null ? "archivo" : f.getOriginalFilename();
        n = n.replaceAll("[^A-Za-z0-9._ -]", "_");
        return n.length() > 60 ? n.substring(0, 60) : n;
    }

    /**
     * Guarda el archivo en reportes/{idReporte}/{uuid}.{ext} (nombre generado, nunca el del usuario)
     * y devuelve la ruta relativa. A las fotos JPEG/PNG se les quitan los metadatos (EXIF/GPS/modelo
     * del equipo) para proteger la identidad del reportante (RNF01).
     */
    public String guardar(Integer idReporte, ArchivoValidado v) {
        String relativa = "reportes/" + idReporte + "/" + UUID.randomUUID() + "." + v.extension();
        Path destino = resolver(relativa);
        try {
            Files.createDirectories(destino.getParent());
            if (FOTO.equals(v.tipo())) {
                byte[] datos = v.archivo().getBytes();
                datos = switch (v.extension()) {
                    case "jpg" -> FirmaArchivo.jpegSinMetadatos(datos);
                    case "png" -> FirmaArchivo.pngSinMetadatos(datos);
                    default -> datos;
                };
                Files.write(destino, datos);
            } else {
                try (InputStream in = v.archivo().getInputStream()) {
                    Files.copy(in, destino, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar la evidencia", e);
        }
        return relativa;
    }

    public void eliminarSilencioso(String relativa) {
        try {
            Files.deleteIfExists(resolver(relativa));
        } catch (Exception e) {
            log.warn("No se pudo eliminar {}", relativa);
        }
    }

    public Resource cargar(String relativa) {
        Path p = resolver(relativa);
        if (!Files.exists(p)) throw ApiException.noEncontrado("Archivo");
        try {
            return new UrlResource(p.toUri());
        } catch (MalformedURLException e) {
            throw ApiException.noEncontrado("Archivo");
        }
    }

    public String contentType(String relativa) {
        String ext = relativa.substring(relativa.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return EXT_FOTO.entrySet().stream().filter(e -> e.getValue().equals(ext)).map(Map.Entry::getKey).findFirst()
                .orElseGet(() -> EXT_VIDEO.entrySet().stream().filter(e -> e.getValue().equals(ext))
                        .map(Map.Entry::getKey).findFirst().orElse("application/octet-stream"));
    }

    private Path resolver(String relativa) {
        Path p = raiz.resolve(relativa).normalize();
        if (!p.startsWith(raiz)) throw ApiException.prohibido("Ruta invalida");
        return p;
    }
}
