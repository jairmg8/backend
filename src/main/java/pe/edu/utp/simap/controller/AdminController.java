package pe.edu.utp.simap.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.simap.dto.AdminDtos.*;
import pe.edu.utp.simap.dto.PaginaDto;
import pe.edu.utp.simap.service.AdminService;
import pe.edu.utp.simap.service.AuditoriaService;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final AuditoriaService auditoriaService;

    /* Zonas (con codigo QR) */
    @GetMapping("/zonas")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR','SUPERVISOR','GERENCIA')")
    public List<ZonaDto> zonas() { return adminService.zonas(); }

    @PostMapping("/zonas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public ZonaDto crearZona(@Valid @RequestBody ZonaRequest req) { return adminService.guardarZona(null, req); }

    @PutMapping("/zonas/{id}")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public ZonaDto editarZona(@PathVariable Integer id, @Valid @RequestBody ZonaRequest req) {
        return adminService.guardarZona(id, req);
    }

    /* Equipos / estructuras */
    @GetMapping("/equipos")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR','SUPERVISOR','GERENCIA')")
    public List<EquipoDto> equipos(@RequestParam(required = false) Integer idZona) { return adminService.equipos(idZona); }

    @PostMapping("/equipos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR','SUPERVISOR')")
    public EquipoDto crearEquipo(@Valid @RequestBody EquipoRequest req) { return adminService.guardarEquipo(null, req); }

    @PutMapping("/equipos/{id}")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR','SUPERVISOR')")
    public EquipoDto editarEquipo(@PathVariable Integer id, @Valid @RequestBody EquipoRequest req) {
        return adminService.guardarEquipo(id, req);
    }

    /* Empresas */
    @GetMapping("/empresas")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR','GERENCIA')")
    public List<EmpresaDto> empresas() { return adminService.empresas(); }

    @PostMapping("/empresas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public EmpresaDto crearEmpresa(@Valid @RequestBody EmpresaRequest req) { return adminService.guardarEmpresa(null, req); }

    @PutMapping("/empresas/{id}")
    @PreAuthorize("hasAnyRole('SSOMA','ADMINISTRADOR')")
    public EmpresaDto editarEmpresa(@PathVariable Integer id, @Valid @RequestBody EmpresaRequest req) {
        return adminService.guardarEmpresa(id, req);
    }

    /* Usuarios y roles (solo Administrador; SSOMA puede listar para suspensiones) */
    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RolDto> roles() { return adminService.roles(); }

    @GetMapping("/usuarios")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SSOMA')")
    public List<UsuarioDto> usuarios() { return adminService.usuarios(); }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UsuarioDto crearUsuario(@Valid @RequestBody UsuarioRequest req) { return adminService.guardarUsuario(null, req); }

    @PutMapping("/usuarios/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public UsuarioDto editarUsuario(@PathVariable Integer id, @Valid @RequestBody UsuarioRequest req) {
        return adminService.guardarUsuario(id, req);
    }

    /* RNF06: auditoria */
    @GetMapping("/auditoria")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SSOMA')")
    public PaginaDto<AuditoriaDto> auditoria(@RequestParam(required = false) String tabla,
                                             @RequestParam(defaultValue = "0") int pagina,
                                             @RequestParam(defaultValue = "30") int tamanio) {
        return auditoriaService.listar(tabla, pagina, tamanio);
    }
}
