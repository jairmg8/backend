package pe.edu.utp.simap.dto;

import jakarta.validation.constraints.*;

import java.time.OffsetDateTime;

public final class AdminDtos {
    private AdminDtos() {}

    public record ZonaDto(Integer id, String nombre, String descripcion, String codigoQR, boolean activo) {}

    public record ZonaRequest(@NotBlank @Size(max = 100) String nombre,
                              @Size(max = 300) String descripcion,
                              /** Si se deja vacio, se genera automaticamente */
                              @Size(max = 100) @Pattern(regexp = "^$|^[A-Za-z0-9_-]+$",
                                      message = "solo letras, numeros, guion y guion bajo") String codigoQR,
                              Boolean activo) {}

    public record EquipoDto(Integer id, Integer idZona, String zona, String nombre, String tipo,
                            String estadoActual, OffsetDateTime fechaRegistro) {}

    public record EquipoRequest(@NotNull Integer idZona,
                                @NotBlank @Size(max = 150) String nombre,
                                @NotBlank @Pattern(regexp = "EQUIPO|ESTRUCTURA") String tipo,
                                @Pattern(regexp = "OPERATIVO|EN_MANTENIMIENTO|FUERA_DE_SERVICIO") String estadoActual) {}

    public record EmpresaDto(Integer id, String razonSocial, String ruc, String tipo, String contacto,
                             String telefono, boolean activo) {}

    public record EmpresaRequest(@NotBlank @Size(max = 200) String razonSocial,
                                 @Size(max = 20) @Pattern(regexp = "^$|^\\d{11}$", message = "el RUC debe tener 11 digitos") String ruc,
                                 @NotBlank @Pattern(regexp = "PORTUARIA|LOGISTICA|TERCERA|OTRA") String tipo,
                                 @Size(max = 150) String contacto,
                                 @Size(max = 20) String telefono,
                                 Boolean activo) {}

    public record RolDto(Integer id, String nombre, String descripcion) {}

    public record UsuarioDto(Integer id, Integer idRol, String rol, String nombres, String apellidos,
                             String email, String telefono, boolean activo, OffsetDateTime fechaCreacion) {}

    public record UsuarioRequest(@NotNull Integer idRol,
                                 @NotBlank @Size(max = 100) String nombres,
                                 @NotBlank @Size(max = 100) String apellidos,
                                 @NotBlank @Email @Size(max = 150) String email,
                                 /** Obligatorio al crear; opcional al editar (vacio = no cambia) */
                                 @Size(max = 100) String password,
                                 @Size(max = 20) String telefono,
                                 Boolean activo) {}

    public record AuditoriaDto(Long id, String tabla, Integer idRegistro, String accion, String usuario,
                               String detalle, OffsetDateTime fechaHora) {}
}
