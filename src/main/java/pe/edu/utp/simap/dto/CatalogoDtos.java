package pe.edu.utp.simap.dto;

import java.util.List;

public final class CatalogoDtos {
    private CatalogoDtos() {}

    public record ItemDto(Integer id, String nombre) {}

    public record EstadoDto(Integer id, String nombre, Integer orden) {}

    public record ZonaPublicaDto(Integer id, String nombre, String descripcion, String codigoQR) {}

    public record EquipoPublicoDto(Integer id, String nombre, String tipo, String estadoActual) {}

    /** Catalogos que necesita el formulario publico de reporte. */
    public record CatalogosDto(List<ItemDto> tipos,
                               List<EstadoDto> estados,
                               List<ZonaPublicaDto> zonas,
                               List<ItemDto> empresas) {}
}
