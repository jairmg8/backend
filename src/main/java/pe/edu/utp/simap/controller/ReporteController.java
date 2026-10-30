package pe.edu.utp.simap.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pe.edu.utp.simap.dto.PaginaDto;
import pe.edu.utp.simap.dto.ReporteDtos.*;
import pe.edu.utp.simap.service.ExcelService;
import pe.edu.utp.simap.service.ReporteService;
import pe.edu.utp.simap.service.ReporteService.Filtros;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ContentDisposition;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
public class ReporteController {

    private final ReporteService reporteService;
    private final ExcelService excelService;

    /** R5: listado de reportes en Excel (.xlsx) con los mismos filtros del panel (Apache POI). */
    @GetMapping("/exportar")
    @PreAuthorize("hasAnyRole('SSOMA','SUPERVISOR','GERENCIA','ADMINISTRADOR')")
    public ResponseEntity<byte[]> exportar(
            @RequestParam(required = false) Integer idEstado,
            @RequestParam(required = false) Integer idTipo,
            @RequestParam(required = false) Integer idZona,
            @RequestParam(required = false) Integer idEmpresa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Boolean anonimo,
            @RequestParam(required = false) String estadoDni) {
        var filas = reporteService.paraExportar(new Filtros(idEstado, idTipo, idZona, idEmpresa, desde, hasta, texto, anonimo, estadoDni));
        log.info("Exportacion Excel de reportes: {} filas", filas.size());
        return excel(excelService.reportes(filas), "simap-reportes-" + LocalDate.now() + ".xlsx");
    }

    static ResponseEntity<byte[]> excel(byte[] contenido, String nombre) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(ExcelService.TIPO_XLSX))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(contenido);
    }

    /** RF07: SSOMA (y roles de gestion) visualizan todos los reportes. */
    @GetMapping
    @PreAuthorize("hasAnyRole('SSOMA','SUPERVISOR','GERENCIA','ADMINISTRADOR')")
    public PaginaDto<ReporteResumenDto> listar(
            @RequestParam(required = false) Integer idEstado,
            @RequestParam(required = false) Integer idTipo,
            @RequestParam(required = false) Integer idZona,
            @RequestParam(required = false) Integer idEmpresa,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) Boolean anonimo,
            @RequestParam(required = false) String estadoDni,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanio) {
        return reporteService.listar(new Filtros(idEstado, idTipo, idZona, idEmpresa, desde, hasta, texto, anonimo, estadoDni),
                pagina, tamanio);
    }

    @GetMapping("/{id}")
    public ReporteDetalleDto detalle(@PathVariable Integer id) {
        return reporteService.detalle(id);
    }

    /** RF08/RF09/RF10: actualizar estado, registrar subsanacion y cerrar. */
    @PutMapping("/{id}/estado")
    @PreAuthorize("hasAnyRole('SSOMA','SUPERVISOR','ADMINISTRADOR')")
    public ReporteDetalleDto cambiarEstado(@PathVariable Integer id, @Valid @RequestBody CambioEstadoRequest req) {
        return reporteService.cambiarEstado(id, req);
    }

    /** Validacion interna del DNI dejado por el reportante (solo Administrador). */
    @PutMapping("/{id}/dni")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ReporteDetalleDto validarDni(@PathVariable Integer id, @Valid @RequestBody ValidarDniRequest req) {
        return reporteService.validarDni(id, req);
    }

    @GetMapping("/dni")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PaginaDto<DniReporteDto> bandejaDni(@RequestParam(required = false) String estado,
                                               @RequestParam(defaultValue = "0") int pagina,
                                               @RequestParam(defaultValue = "20") int tamanio) {
        return reporteService.bandejaDni(estado, pagina, tamanio);
    }

    @PostMapping(value = "/{id}/evidencias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('SSOMA','SUPERVISOR','ADMINISTRADOR')")
    public ReporteDetalleDto agregarEvidencias(@PathVariable Integer id,
                                               @RequestPart("archivos") List<MultipartFile> archivos) {
        return reporteService.agregarEvidencias(id, archivos);
    }

    @GetMapping("/evidencias/{idEvidencia}/archivo")
    public ResponseEntity<Resource> archivo(@PathVariable Integer idEvidencia) {
        var a = reporteService.archivoEvidencia(idEvidencia);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(a.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + a.nombre() + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(a.recurso());
    }
}
