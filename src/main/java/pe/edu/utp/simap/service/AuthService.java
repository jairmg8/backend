package pe.edu.utp.simap.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.dto.AuthDtos.*;
import pe.edu.utp.simap.entity.Usuario;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.logging.EventosSeguridad;
import pe.edu.utp.simap.repository.UsuarioRepository;
import pe.edu.utp.simap.security.IntentosLoginService;
import pe.edu.utp.simap.security.JwtService;
import pe.edu.utp.simap.security.PoliticaPassword;
import pe.edu.utp.simap.security.UsuarioActual;

import java.time.ZoneOffset;
import java.util.Map;

/** RNF04: autenticacion de usuarios internos. */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SancionService sancionService;
    private final AuditoriaService auditoria;
    private final IntentosLoginService intentos;

    /** Hash ficticio para que el tiempo de respuesta sea similar exista o no el correo (evita enumerar usuarios). */
    private static final String HASH_FICTICIO = "$2a$10$THELDX8Jo.eempjvCVA41OdiPZ1NsFhHWgsZCiXfBOcWUmtmVCkd.";

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest req, String ip) {
        String email = req.email().trim();
        intentos.verificar(email, ip);

        Usuario u = usuarioRepo.findByEmailIgnoreCase(email).orElse(null);
        boolean ok = passwordEncoder.matches(req.password(), u != null ? u.getPasswordHash() : HASH_FICTICIO) && u != null;
        if (!ok) {
            intentos.fallo(email, ip);
            EventosSeguridad.loginFallido(email, ip, u == null ? "usuario inexistente" : "contrasena incorrecta");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email o contrasena incorrectos");
        }
        if (!Boolean.TRUE.equals(u.getActivo())) {
            EventosSeguridad.loginFallido(email, ip, "usuario inactivo");
            throw new ApiException(HttpStatus.FORBIDDEN, "El usuario esta inactivo");
        }
        if (sancionService.usuarioSuspendido(u.getId())) {
            EventosSeguridad.loginFallido(email, ip, "suspension vigente");
            throw new ApiException(HttpStatus.FORBIDDEN, "El usuario tiene una suspension de acceso vigente");
        }
        intentos.exito(email, ip);
        EventosSeguridad.loginExitoso(email, ip, u.getId(), u.getRol().getNombre());
        var token = jwtService.generar(u);
        return new LoginResponse(token.token(), token.expiraEn().atOffset(ZoneOffset.UTC), sesion(u));
    }

    @Transactional(readOnly = true)
    public UsuarioSesion yo() {
        Usuario u = usuarioRepo.findById(UsuarioActual.requerido().id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sesion invalida"));
        return sesion(u);
    }

    @Transactional
    public void cambiarPassword(CambioPasswordRequest req) {
        Usuario u = usuarioRepo.findById(UsuarioActual.requerido().id())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Sesion invalida"));
        if (!passwordEncoder.matches(req.actual(), u.getPasswordHash())) {
            throw ApiException.solicitudInvalida("La contrasena actual no es correcta");
        }
        PoliticaPassword.validar(req.nueva(), u.getEmail());
        if (passwordEncoder.matches(req.nueva(), u.getPasswordHash())) {
            throw ApiException.solicitudInvalida("La nueva contrasena debe ser distinta a la actual");
        }
        u.setPasswordHash(passwordEncoder.encode(req.nueva()));
        auditoria.registrar("Usuario", u.getId(), AuditoriaService.UPDATE, u.getId(), Map.of("passwordCambiado", true));
    }

    private static UsuarioSesion sesion(Usuario u) {
        return new UsuarioSesion(u.getId(), u.getNombres(), u.getApellidos(), u.getEmail(), u.getRol().getNombre());
    }
}
