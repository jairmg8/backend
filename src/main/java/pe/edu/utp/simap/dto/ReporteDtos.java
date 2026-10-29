package pe.edu.utp.simap.dto;

import jakarta.validation.constraints.*;
import pe.edu.utp.simap.dto.CatalogoDtos.EstadoDto;
import pe.edu.utp.simap.dto.CatalogoDtos.ItemDto;
import pe.edu.utp.simap.dto.SancionDtos.MultaDto;
import pe.edu.utp.simap.dto.SancionDtos.SuspensionDto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public final class ReporteDtos {
    private ReporteDtos() {}

    /** Datos del formulario de reporte (parte JSON "datos" del multipart). */
    public record NuevoReporteRequest(
            @NotNull Integer idTipoReporte,
            @NotNull Integer idZona,
            Integer idEquipo,
            Integer idEmpresaInvolucrada,
            @NotBlank @Size(max = 1000) String descripcion,
            @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitud,
            @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitud,
            /** Opcional. Si se envia, el reporte deja de ser anonimo y debe aceptarse la politica de datos. */
            @Pattern(regexp = "^$|^\\d{8}$", message = "el DNI debe tener 8 digitos") String dni,
            boolean aceptaPolitica,
            /** Milisegundos que tardo en completarse el formulario (los bots envian al instante). RNF10 */
            Long tiempoLlenadoMs,
            /** Campo trampa (honeypot) para bots: debe venir vacio. RNF10 */
            @Size(max = 200) String website) {}

    public record ReporteCreadoDto(Integer idReporte, String codigoSeguimiento, OffsetDateTime fechaReporte) {}

    public record ReporteResumenDto(Integer id,
                                    String codigoSeguimiento,
                                    String tipo,
                                    String zona,
                                    String equipo,
                                    String empresa,
                                    EstadoDto estado,
                                    boolean esAnonimo,
                                    String descripcion,
                                    OffsetDateTime fechaReporte,
                                    OffsetDateTime fechaCierre,
                                    /** null si el reportante no dejo DNI */
                                    String estadoDni) {}

    public record EvidenciaDto(Integer id, String tipoArchivo, OffsetDateTime fechaCarga) {}

    public record HistorialDto(Integer id,
                               String estadoAnterior,
                               String estadoNuevo,
                               String responsable,
                               String comentario,
                               OffsetDateTime fechaCambio) {}

    public record ReporteDetalleDto(Integer id,
                                    String codigoSeguimiento,
                                    ItemDto tipo,
                                    ItemDto zona,
                                    ItemDto equipo,
                                    ItemDto empresa,
                                    boolean esAnonimo,
                                    /** null si es anonimo (RNF01) */
                                    String reportante,
                                    /** Datos que el reportante decidio dejar (DNI); null si es anonimo */
                                    DatosReportanteDto datosReportante,
                                    String descripcion,
                                    BigDecimal latitud,
                                    BigDecimal longitud,
                                    EstadoDto estado,
                                    OffsetDateTime fechaReporte,
                                    OffsetDateTime fechaCierre,
                                    List<EvidenciaDto> evidencias,
                                    List<HistorialDto> historial,
                                    List<MultaDto> multas,
                                    List<SuspensionDto> suspensiones,
                                    /** Estados a los que el usuario actual puede mover el reporte */
                                    List<EstadoDto> transicionesPermitidas) {}

    /** El DNI completo solo lo ve el Administrador; los demas roles lo ven enmascarado. */
    public record DatosReportanteDto(String dni,
                                     boolean dniCompleto,
                                     String estadoDni,
                                     boolean aceptaPolitica,
                                     String versionPolitica,
                                     OffsetDateTime fechaAceptaPolitica,
                                     String validadoPor,
                                     OffsetDateTime fechaValidacion,
                                     String observacion,
                                     boolean puedeValidar) {}

    public record ValidarDniRequest(@NotBlank @Pattern(regexp = "VALIDADO|RECHAZADO") String estado,
                                    @Size(max = 300) String observacion) {}

    /** Fila de la bandeja de validacion de DNI del administrador. */
    public record DniReporteDto(Integer idReporte,
                                String codigoSeguimiento,
                                OffsetDateTime fechaReporte,
                                String tipo,
                                String zona,
                                String dni,
                                String estadoDni,
                                String versionPolitica,
                                OffsetDateTime fechaAceptaPolitica,
                                String validadoPor,
                                OffsetDateTime fechaValidacion,
                                String observacion) {}

    public record CambioEstadoRequest(@NotNull Integer idEstadoNuevo, @Size(max = 500) String comentario) {}

    /** Vista publica del avance: no expone la identidad del reportante ni del responsable. */
    public record SeguimientoHistorialDto(String estado, String comentario, OffsetDateTime fecha) {}

    public record SeguimientoPublicoDto(String codigoSeguimiento,
                                        String tipo,
                                        String zona,
                                        String estado,
                                        OffsetDateTime fechaReporte,
                                        OffsetDateTime fechaCierre,
                                        List<SeguimientoHistorialDto> historial) {}
}
