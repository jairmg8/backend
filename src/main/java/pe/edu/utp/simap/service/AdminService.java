package pe.edu.utp.simap.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.dto.AdminDtos.*;
import pe.edu.utp.simap.entity.*;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.repository.*;
import pe.edu.utp.simap.security.PoliticaPassword;
import pe.edu.utp.simap.security.UsuarioActual;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Mantenimiento de maestros: zonas (QR), equipos/estructuras, empresas y usuarios. */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final ZonaRepository zonaRepo;
    private final EquipoEstructuraRepository equipoRepo;
    private final EmpresaRepository empresaRepo;
    private final UsuarioRepository usuarioRepo;
    private final RolRepository rolRepo;
    private final AuditoriaService auditoria;
    private final PasswordEncoder passwordEncoder;

    /* ------------------------------ Zonas ------------------------------ */

    @Transactional(readOnly = true)
    public List<ZonaDto> zonas() {
        return zonaRepo.findAllByOrderByNombreAsc().stream().map(Mapper::zona).toList();
    }

    @Transactional
    public ZonaDto guardarZona(Integer id, ZonaRequest req) {
        Zona z = id == null ? new Zona() : zonaRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Zona"));
        String codigo = vacio(req.codigoQR()) ? (id == null ? generarCodigoQr() : z.getCodigoQR()) : req.codigoQR().trim().toUpperCase();
        boolean duplicado = id == null ? zonaRepo.existsByCodigoQR(codigo) : zonaRepo.existsByCodigoQRAndIdNot(codigo, id);
        if (duplicado) throw ApiException.conflicto("El codigo QR ya esta asignado a otra zona");

        z.setNombre(req.nombre().trim());
        z.setDescripcion(limpiar(req.descripcion()));
        z.setCodigoQR(codigo);
        z.setActivo(req.activo() == null || req.activo());
        zonaRepo.save(z);
        auditar("Zona", z.getId(), id == null, Map.of("nombre", z.getNombre(), "codigoQR", codigo, "activo", z.getActivo()));
        return Mapper.zona(z);
    }

    private String generarCodigoQr() {
        SecureRandom rnd = new SecureRandom();
        String alfabeto = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        for (int i = 0; i < 10; i++) {
            StringBuilder sb = new StringBuilder("ZONA-");
            for (int j = 0; j < 6; j++) sb.append(alfabeto.charAt(rnd.nextInt(alfabeto.length())));
            if (!zonaRepo.existsByCodigoQR(sb.toString())) return sb.toString();
        }
        throw new IllegalStateException("No se pudo generar un codigo QR unico");
    }

    /* --------------------------- Equipos ------------------------------- */

    @Transactional(readOnly = true)
    public List<EquipoDto> equipos(Integer idZona) {
        var lista = idZona == null ? equipoRepo.findAllByOrderByNombreAsc() : equipoRepo.findByZonaIdOrderByNombreAsc(idZona);
        return lista.stream().map(Mapper::equipo).toList();
    }

    @Transactional
    public EquipoDto guardarEquipo(Integer id, EquipoRequest req) {
        EquipoEstructura e = id == null ? new EquipoEstructura()
                : equipoRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Equipo"));
        Zona z = zonaRepo.findById(req.idZona()).orElseThrow(() -> ApiException.noEncontrado("Zona"));
        String estadoAnterior = e.getEstadoActual();
        e.setZona(z);
        e.setNombre(req.nombre().trim());
        e.setTipo(req.tipo());
        e.setEstadoActual(vacio(req.estadoActual()) ? "OPERATIVO" : req.estadoActual());
        equipoRepo.save(e);
        Map<String, Object> det = new LinkedHashMap<>();
        det.put("nombre", e.getNombre());
        det.put("zona", z.getNombre());
        det.put("estado", e.getEstadoActual());
        if (id != null && !Objects.equals(estadoAnterior, e.getEstadoActual())) det.put("estadoAnterior", estadoAnterior);
        auditar("EquipoEstructura", e.getId(), id == null, det);
        return Mapper.equipo(e);
    }

    /* --------------------------- Empresas ------------------------------ */

    @Transactional(readOnly = true)
    public List<EmpresaDto> empresas() {
        return empresaRepo.findAllByOrderByRazonSocialAsc().stream().map(Mapper::empresa).toList();
    }

    @Transactional
    public EmpresaDto guardarEmpresa(Integer id, EmpresaRequest req) {
        Empresa e = id == null ? new Empresa() : empresaRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Empresa"));
        String ruc = limpiar(req.ruc());
        if (ruc != null) {
            boolean dup = id == null ? empresaRepo.existsByRuc(ruc) : empresaRepo.existsByRucAndIdNot(ruc, id);
            if (dup) throw ApiException.conflicto("Ya existe una empresa con ese RUC");
        }
        e.setRazonSocial(req.razonSocial().trim());
        e.setRuc(ruc);
        e.setTipo(req.tipo());
        e.setContacto(limpiar(req.contacto()));
        e.setTelefono(limpiar(req.telefono()));
        e.setActivo(req.activo() == null || req.activo());
        empresaRepo.save(e);
        auditar("Empresa", e.getId(), id == null, Map.of("razonSocial", e.getRazonSocial(), "tipo", e.getTipo(), "activo", e.getActivo()));
        return Mapper.empresa(e);
    }

    /* --------------------------- Usuarios ------------------------------ */

    @Transactional(readOnly = true)
    public List<RolDto> roles() {
        return rolRepo.findAll().stream().map(Mapper::rol).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> usuarios() {
        return usuarioRepo.findAllByOrderByApellidosAsc().stream().map(Mapper::usuario).toList();
    }

    @Transactional
    public UsuarioDto guardarUsuario(Integer id, UsuarioRequest req) {
        Usuario u = id == null ? new Usuario() : usuarioRepo.findById(id).orElseThrow(() -> ApiException.noEncontrado("Usuario"));
        String email = req.email().trim().toLowerCase();
        boolean dup = id == null ? usuarioRepo.existsByEmailIgnoreCase(email) : usuarioRepo.existsByEmailIgnoreCaseAndIdNot(email, id);
        if (dup) throw ApiException.conflicto("Ya existe un usuario con ese email");

        Rol rol = rolRepo.findById(req.idRol()).orElseThrow(() -> ApiException.noEncontrado("Rol"));
        if (id == null && vacio(req.password())) throw ApiException.solicitudInvalida("La contrasena es obligatoria");
        if (!vacio(req.password())) {
            PoliticaPassword.validar(req.password(), email);
            u.setPasswordHash(passwordEncoder.encode(req.password()));
        }
        UsuarioActual actual = UsuarioActual.requerido();
        boolean activo = req.activo() == null || req.activo();
        if (id != null && id.equals(actual.id()) && !activo) {
            throw ApiException.solicitudInvalida("No puede desactivar su propio usuario");
        }
        u.setRol(rol);
        u.setNombres(req.nombres().trim());
        u.setApellidos(req.apellidos().trim());
        u.setEmail(email);
        u.setTelefono(limpiar(req.telefono()));
        u.setActivo(activo);
        usuarioRepo.save(u);
        // Nunca se audita el hash de la contrasena
        Map<String, Object> det = new LinkedHashMap<>();
        det.put("email", email);
        det.put("rol", rol.getNombre());
        det.put("activo", activo);
        if (id != null && !vacio(req.password())) det.put("passwordCambiado", true);
        auditar("Usuario", u.getId(), id == null, det);
        return Mapper.usuario(u);
    }

    /* ------------------------------------------------------------------- */

    private void auditar(String tabla, Integer idRegistro, boolean nuevo, Map<String, ?> detalle) {
        auditoria.registrar(tabla, idRegistro, nuevo ? AuditoriaService.INSERT : AuditoriaService.UPDATE,
                UsuarioActual.requerido().id(), detalle);
    }

    private static boolean vacio(String s) {
        return s == null || s.isBlank();
    }

    private static String limpiar(String s) {
        return vacio(s) ? null : s.trim();
    }
}
