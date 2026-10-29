package pe.edu.utp.simap.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import pe.edu.utp.simap.dto.AuthDtos.*;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.security.ClienteIp;
import pe.edu.utp.simap.service.AuthService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final SimapProperties props;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest request) {
        return authService.login(req, ClienteIp.de(request, props.seguridad().confiarProxy()));
    }

    @GetMapping("/me")
    public UsuarioSesion yo() {
        return authService.yo();
    }

    @PutMapping("/password")
    public ResponseEntity<Void> cambiarPassword(@Valid @RequestBody CambioPasswordRequest req) {
        authService.cambiarPassword(req);
        return ResponseEntity.noContent().build();
    }
}
