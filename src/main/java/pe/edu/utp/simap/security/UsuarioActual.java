package pe.edu.utp.simap.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

/** Acceso al usuario autenticado a partir del JWT. */
public record UsuarioActual(Integer id, String rol) {

    public static Optional<UsuarioActual> obtener() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return Optional.of(new UsuarioActual(Integer.valueOf(jwt.getSubject()),
                    Roles.normalizar(jwt.getClaimAsString(JwtService.CLAIM_ROL))));
        }
        return Optional.empty();
    }

    public static UsuarioActual requerido() {
        return obtener().orElseThrow(() ->
                new pe.edu.utp.simap.exception.ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Sesion requerida"));
    }

    public boolean esAlguno(String... roles) {
        for (String r : roles) {
            if (r.equals(rol)) return true;
        }
        return false;
    }
}
