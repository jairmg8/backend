package pe.edu.utp.simap.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.dto.CatalogoDtos.*;
import pe.edu.utp.simap.entity.Zona;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.repository.*;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CatalogoService {

    private final TipoReporteRepository tipoRepo;
    private final EstadoReporteRepository estadoRepo;
    private final ZonaRepository zonaRepo;
    private final EmpresaRepository empresaRepo;
    private final EquipoEstructuraRepository equipoRepo;

    @Transactional(readOnly = true)
    public CatalogosDto catalogos() {
        return new CatalogosDto(
                tipoRepo.findAll().stream().map(t -> new ItemDto(t.getId(), t.getNombre())).toList(),
                estadoRepo.findAllByOrderByOrdenAsc().stream().map(Mapper::estado).toList(),
                zonaRepo.findByActivoTrueOrderByNombreAsc().stream().map(CatalogoService::zonaPublica).toList(),
                empresaRepo.findByActivoTrueOrderByRazonSocialAsc().stream()
                        .map(e -> new ItemDto(e.getId(), e.getRazonSocial())).toList());
    }

    /** RF06/RF17: acceso al formulario desde el QR de la zona. */
    @Transactional(readOnly = true)
    public ZonaPublicaDto zonaPorQr(String codigoQR) {
        return zonaRepo.findByCodigoQRAndActivoTrue(codigoQR)
                .map(CatalogoService::zonaPublica)
                .orElseThrow(() -> ApiException.noEncontrado("Zona"));
    }

    @Transactional(readOnly = true)
    public List<EquipoPublicoDto> equiposDeZona(Integer idZona) {
        return equipoRepo.findByZonaIdOrderByNombreAsc(idZona).stream()
                .map(e -> new EquipoPublicoDto(e.getId(), e.getNombre(), e.getTipo(), e.getEstadoActual()))
                .toList();
    }

    private static ZonaPublicaDto zonaPublica(Zona z) {
        return new ZonaPublicaDto(z.getId(), z.getNombre(), z.getDescripcion(), z.getCodigoQR());
    }
}
