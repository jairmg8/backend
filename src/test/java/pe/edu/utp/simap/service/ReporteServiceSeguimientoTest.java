package pe.edu.utp.simap.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import pe.edu.utp.simap.config.SimapProperties;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.repository.*;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** TDD (3.er Avance): el seguimiento público valida el formato del código antes de ir a la BD. */
@ExtendWith(MockitoExtension.class)
@DisplayName("Seguimiento público por código")
class ReporteServiceSeguimientoTest {

    @Mock ReporteRepository reporteRepo;
    @Mock TipoReporteRepository tipoRepo;
    @Mock ZonaRepository zonaRepo;
    @Mock EquipoEstructuraRepository equipoRepo;
    @Mock EmpresaRepository empresaRepo;
    @Mock UsuarioRepository usuarioRepo;
    @Mock EstadoReporteRepository estadoRepo;
    @Mock EvidenciaReporteRepository evidenciaRepo;
    @Mock HistorialEstadoReporteRepository historialRepo;
    @Mock MultaRepository multaRepo;
    @Mock SuspensionRepository suspensionRepo;
    @Mock AlmacenamientoService almacenamiento;
    @Mock AntiAbusoService antiAbuso;
    @Mock AuditoriaService auditoria;
    @Mock SimapProperties props;
    @InjectMocks ReporteService service;

    @Test
    @DisplayName("un código mal formado responde 404 sin consultar la base de datos")
    void codigoInvalidoNoConsultaLaBd() {
        assertThatThrownBy(() -> service.seguimiento("SIM-' OR 1=1"))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        verifyNoInteractions(reporteRepo);
    }

    @Test
    @DisplayName("un código válido pero inexistente consulta la BD ya normalizado y responde 404")
    void codigoValidoInexistente() {
        when(reporteRepo.findByCodigoSeguimiento(anyString())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.seguimiento(" sim-abcd2345 "))
                .isInstanceOf(ApiException.class)
                .extracting(e -> ((ApiException) e).getStatus()).isEqualTo(HttpStatus.NOT_FOUND);
        verify(reporteRepo).findByCodigoSeguimiento("SIM-ABCD2345");
    }
}
