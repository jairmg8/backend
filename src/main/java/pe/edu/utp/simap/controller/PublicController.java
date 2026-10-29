package pe.edu.utp.simap.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.utp.simap.dto.CatalogoDtos.*;
import pe.edu.utp.simap.dto.ReporteDtos.*;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.security.ClienteIp;
import pe.edu.utp.simap.service.CatalogoService;
import pe.edu.utp.simap.service.ReporteService;

import java.util.List;

/**
 * Endpoints publicos (sin login): acceso por QR, formulario de reporte y seguimiento por codigo.
 * Si el usuario envia su token, el reporte puede quedar identificado (RF02).
 */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final CatalogoService catalogoService;
    private final ReporteService reporteService;
    private final SimapProperties props;

    @GetMapping("/politica-datos")
    public java.util.Map<String, String> politica() {
        return java.util.Map.of("version", props.seguridad().versionPolitica());
    }

    @GetMapping("/catalogos")
    public CatalogosDto catalogos() {
        return catalogoService.catalogos();
    }

    @GetMapping("/zonas/qr/{codigo}")
    public ZonaPublicaDto zonaPorQr(@PathVariable String codigo) {
        return catalogoService.zonaPorQr(codigo);
    }

    @GetMapping("/zonas/{idZona}/equipos")
    public List<EquipoPublicoDto> equipos(@PathVariable Integer idZona) {
        return catalogoService.equiposDeZona(idZona);
    }

    @PostMapping(value = "/reportes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ReporteCreadoDto crear(@Valid @RequestPart("datos") NuevoReporteRequest datos,
                                  @RequestPart(value = "archivos", required = false) List<MultipartFile> archivos,
                                  HttpServletRequest request) {
        return reporteService.crear(datos, archivos, ClienteIp.de(request, props.seguridad().confiarProxy()));
    }

    @GetMapping("/seguimiento/{codigo}")
    public SeguimientoPublicoDto seguimiento(@PathVariable String codigo) {
        return reporteService.seguimiento(codigo);
    }
}
