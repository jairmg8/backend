package pe.edu.utp.simap.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.simap.dto.SancionDtos.*;
import pe.edu.utp.simap.service.ExcelService;
import pe.edu.utp.simap.service.SancionService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sanciones")
@RequiredArgsConstructor
public class SancionController {

    private final SancionService sancionService;
    private final ExcelService excelService;

    /** R6: multas y suspensiones en un Excel con dos hojas (Apache POI). */
    @GetMapping("/exportar")
    @PreAuthorize("hasAnyRole('SSOMA','GERENCIA','ADMINISTRADOR')")
    public ResponseEntity<byte[]> exportar() {
        byte[] xlsx = excelService.sanciones(sancionService.multas(null, null), sancionService.suspensiones(false));
        return ReporteController.excel(xlsx, "simap-sanciones-" + LocalDate.now() + ".xlsx");
    }

    @GetMapping("/multas")
    @PreAuthorize("hasAnyRole('SSOMA','GERENCIA','ADMINISTRADOR')")
    public List<MultaDto> multas(@RequestParam(required = false) String estado,
                                 @RequestParam(required = false) Integer idEmpresa) {
        return sancionService.multas(estado, idEmpresa);
    }

    @PostMapping("/multas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public MultaDto crearMulta(@Valid @RequestBody NuevaMultaRequest req) {
        return sancionService.crearMulta(req);
    }

    @PutMapping("/multas/{id}/estado")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public MultaDto cambiarEstadoMulta(@PathVariable Integer id, @Valid @RequestBody CambioEstadoMultaRequest req) {
        return sancionService.cambiarEstadoMulta(id, req);
    }

    @GetMapping("/suspensiones")
    @PreAuthorize("hasAnyRole('SSOMA','GERENCIA','ADMINISTRADOR')")
    public List<SuspensionDto> suspensiones(@RequestParam(defaultValue = "false") boolean soloActivas) {
        return sancionService.suspensiones(soloActivas);
    }

    @PostMapping("/suspensiones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public SuspensionDto crearSuspension(@Valid @RequestBody NuevaSuspensionRequest req) {
        return sancionService.crearSuspension(req);
    }

    @PutMapping("/suspensiones/{id}/finalizar")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public SuspensionDto finalizar(@PathVariable Integer id) {
        return sancionService.finalizarSuspension(id);
    }
}
