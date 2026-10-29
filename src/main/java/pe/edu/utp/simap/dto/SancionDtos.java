package pe.edu.utp.simap.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public final class SancionDtos {
    private SancionDtos() {}

    public record MultaDto(Integer id,
                           Integer idReporte,
                           String codigoSeguimiento,
                           Integer idEmpresa,
                           String empresa,
                           BigDecimal monto,
                           String motivo,
                           String estado,
                           OffsetDateTime fechaEmision) {}

    public record NuevaMultaRequest(@NotNull Integer idReporte,
                                    @NotNull Integer idEmpresa,
                                    @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal monto,
                                    @NotBlank @Size(max = 300) String motivo) {}

    public record CambioEstadoMultaRequest(@NotBlank @Pattern(regexp = "PENDIENTE|PAGADA|ANULADA") String estado) {}

    public record SuspensionDto(Integer id,
                                Integer idReporte,
                                String codigoSeguimiento,
                                Integer idEmpresa,
                                String empresa,
                                Integer idUsuario,
                                String usuario,
                                String motivo,
                                OffsetDateTime fechaInicio,
                                OffsetDateTime fechaFin,
                                boolean activo) {}

    /** Debe indicarse idEmpresa O idUsuario (no ambos). */
    public record NuevaSuspensionRequest(@NotNull Integer idReporte,
                                         Integer idEmpresa,
                                         Integer idUsuario,
                                         @NotBlank @Size(max = 300) String motivo,
                                         LocalDate fechaFin) {}
}
