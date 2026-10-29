package pe.edu.utp.simap.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record UsuarioSesion(Integer id, String nombres, String apellidos, String email, String rol) {}

    public record LoginResponse(String token, OffsetDateTime expiraEn, UsuarioSesion usuario) {}

    public record CambioPasswordRequest(@NotBlank String actual,
                                        @NotBlank @Size(min = 8, max = 100) String nueva) {}
}
