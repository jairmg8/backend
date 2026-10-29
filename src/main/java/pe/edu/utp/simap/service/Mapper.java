package pe.edu.utp.simap.service;

import pe.edu.utp.simap.dto.AdminDtos.*;
import pe.edu.utp.simap.dto.CatalogoDtos.EstadoDto;
import pe.edu.utp.simap.dto.CatalogoDtos.ItemDto;
import pe.edu.utp.simap.dto.ReporteDtos.EvidenciaDto;
import pe.edu.utp.simap.dto.ReporteDtos.HistorialDto;
import pe.edu.utp.simap.dto.ReporteDtos.ReporteResumenDto;
import pe.edu.utp.simap.dto.SancionDtos.MultaDto;
import pe.edu.utp.simap.dto.SancionDtos.SuspensionDto;
import pe.edu.utp.simap.entity.*;

import static pe.edu.utp.simap.util.Fechas.aJson;

/** Conversion entidad -> DTO. */
public final class Mapper {
    private Mapper() {}

    public static EstadoDto estado(EstadoReporte e) {
        return e == null ? null : new EstadoDto(e.getId(), e.getNombre(), e.getOrden());
    }

    public static ReporteResumenDto resumen(Reporte r) {
        String desc = r.getDescripcion();
        if (desc != null && desc.length() > 160) desc = desc.substring(0, 157) + "...";
        return new ReporteResumenDto(r.getId(), r.getCodigoSeguimiento(),
                r.getTipo().getNombre(), r.getZona().getNombre(),
                r.getEquipo() == null ? null : r.getEquipo().getNombre(),
                r.getEmpresaInvolucrada() == null ? null : r.getEmpresaInvolucrada().getRazonSocial(),
                estado(r.getEstadoActual()), Boolean.TRUE.equals(r.getEsAnonimo()), desc,
                aJson(r.getFechaReporte()), aJson(r.getFechaCierre()), r.getEstadoDni());
    }

    public static EvidenciaDto evidencia(EvidenciaReporte e) {
        return new EvidenciaDto(e.getId(), e.getTipoArchivo(), aJson(e.getFechaCarga()));
    }

    public static HistorialDto historial(HistorialEstadoReporte h) {
        return new HistorialDto(h.getId(),
                h.getEstadoAnterior() == null ? null : h.getEstadoAnterior().getNombre(),
                h.getEstadoNuevo().getNombre(),
                h.getUsuarioResponsable().getNombreCompleto(),
                h.getComentario(), aJson(h.getFechaCambio()));
    }

    public static MultaDto multa(Multa m) {
        return new MultaDto(m.getId(), m.getReporte().getId(), m.getReporte().getCodigoSeguimiento(),
                m.getEmpresa().getId(), m.getEmpresa().getRazonSocial(), m.getMonto(), m.getMotivo(),
                m.getEstado(), aJson(m.getFechaEmision()));
    }

    public static SuspensionDto suspension(Suspension s) {
        return new SuspensionDto(s.getId(), s.getReporte().getId(), s.getReporte().getCodigoSeguimiento(),
                s.getEmpresa() == null ? null : s.getEmpresa().getId(),
                s.getEmpresa() == null ? null : s.getEmpresa().getRazonSocial(),
                s.getUsuario() == null ? null : s.getUsuario().getId(),
                s.getUsuario() == null ? null : s.getUsuario().getNombreCompleto(),
                s.getMotivo(), aJson(s.getFechaInicio()), aJson(s.getFechaFin()), Boolean.TRUE.equals(s.getActivo()));
    }

    public static ItemDto item(Integer id, String nombre) {
        return id == null ? null : new ItemDto(id, nombre);
    }

    public static ZonaDto zona(Zona z) {
        return new ZonaDto(z.getId(), z.getNombre(), z.getDescripcion(), z.getCodigoQR(), Boolean.TRUE.equals(z.getActivo()));
    }

    public static EquipoDto equipo(EquipoEstructura e) {
        return new EquipoDto(e.getId(), e.getZona().getId(), e.getZona().getNombre(), e.getNombre(), e.getTipo(),
                e.getEstadoActual(), aJson(e.getFechaRegistro()));
    }

    public static EmpresaDto empresa(Empresa e) {
        return new EmpresaDto(e.getId(), e.getRazonSocial(), e.getRuc(), e.getTipo(), e.getContacto(),
                e.getTelefono(), Boolean.TRUE.equals(e.getActivo()));
    }

    public static UsuarioDto usuario(Usuario u) {
        return new UsuarioDto(u.getId(), u.getRol().getId(), u.getRol().getNombre(), u.getNombres(), u.getApellidos(),
                u.getEmail(), u.getTelefono(), Boolean.TRUE.equals(u.getActivo()), aJson(u.getFechaCreacion()));
    }

    public static RolDto rol(Rol r) {
        return new RolDto(r.getId(), r.getNombre(), r.getDescripcion());
    }
}
