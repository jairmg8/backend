package pe.edu.utp.simap.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import pe.edu.utp.simap.TestDatos;
import pe.edu.utp.simap.dto.ReporteDtos.CambioEstadoRequest;
import pe.edu.utp.simap.entity.EstadoReporte;
import pe.edu.utp.simap.entity.HistorialEstadoReporte;
import pe.edu.utp.simap.entity.Reporte;
import pe.edu.utp.simap.entity.Usuario;
import pe.edu.utp.simap.exception.ApiException;
import pe.edu.utp.simap.repository.*;
import pe.edu.utp.simap.security.JwtService;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** RF08-RF10: reglas de cambio de estado por rol, con repositorios simulados (Mockito, sin BD). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("Cambio de estado del reporte")
class ReporteServiceCambioEstadoTest {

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

    private ReporteService service;
    private Reporte reporte;
    private final EstadoReporte nuevo = estado(1, EstadoReporte.NUEVO), revision = estado(2, EstadoReporte.EN_REVISION),
            proceso = estado(3, EstadoReporte.EN_PROCESO), subsanado = estado(4, EstadoReporte.SUBSANADO),
            cerrado = estado(5, EstadoReporte.CERRADO);

    private static EstadoReporte estado(int id, String nombre) {
        EstadoReporte e = new EstadoReporte();
        e.setId(id);
        e.setNombre(nombre);
        e.setOrden(id);
        return e;
    }

    @BeforeEach
    void preparar() {
        service = spy(new ReporteService(reporteRepo, tipoRepo, zonaRepo, equipoRepo, empresaRepo, usuarioRepo, estadoRepo,
                evidenciaRepo, historialRepo, multaRepo, suspensionRepo, almacenamiento, antiAbuso, auditoria, TestDatos.props()));
        doReturn(null).when(service).detalle(10); // la vista de detalle se prueba aparte
        reporte = new Reporte();
        reporte.setId(10);
        reporte.setEstadoActual(proceso);
        when(reporteRepo.findById(10)).thenReturn(Optional.of(reporte));
        when(estadoRepo.findAllByOrderByOrdenAsc()).thenReturn(List.of(nuevo, revision, proceso, subsanado, cerrado));
        for (EstadoReporte e : List.of(nuevo, revision, proceso, subsanado, cerrado)) {
            when(estadoRepo.findById(e.getId())).thenReturn(Optional.of(e));
        }
        when(usuarioRepo.getReferenceById(7)).thenReturn(new Usuario());
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    private static void sesionComo(String rol) {
        Jwt jwt = Jwt.withTokenValue("token").header("alg", "HS256").subject("7").claim(JwtService.CLAIM_ROL, rol).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private static HttpStatus estadoHttp(Throwable e) {
        return ((ApiException) e).getStatus();
    }

    @Test
    @DisplayName("el Supervisor no puede cerrar un reporte (403) y no se registra historial")
    void supervisorNoCierra() {
        sesionComo("Supervisor");
        assertThatThrownBy(() -> service.cambiarEstado(10, new CambioEstadoRequest(5, "Listo")))
                .satisfies(e -> assertThat(estadoHttp(e)).isEqualTo(HttpStatus.FORBIDDEN));
        assertThat(reporte.getEstadoActual()).isSameAs(proceso);
        verify(historialRepo, never()).save(any());
    }

    @Test
    @DisplayName("el Supervisor pasa de En proceso a Subsanado con comentario")
    void supervisorSubsana() {
        sesionComo("Supervisor");
        service.cambiarEstado(10, new CambioEstadoRequest(4, "Se colocó baranda en el muelle 2"));
        assertThat(reporte.getEstadoActual()).isSameAs(subsanado);
        verify(historialRepo).save(any(HistorialEstadoReporte.class));
    }

    @Test
    @DisplayName("SSOMA no puede cerrar sin comentario (400)")
    void cierreExigeComentario() {
        sesionComo("SSOMA");
        assertThatThrownBy(() -> service.cambiarEstado(10, new CambioEstadoRequest(5, "   ")))
                .satisfies(e -> assertThat(estadoHttp(e)).isEqualTo(HttpStatus.BAD_REQUEST));
        verify(historialRepo, never()).save(any());
    }

    @Test
    @DisplayName("SSOMA cierra: fija la fecha de cierre, guarda historial y auditoría")
    void ssomaCierra() {
        sesionComo("SSOMA");
        service.cambiarEstado(10, new CambioEstadoRequest(5, "Verificado en campo"));

        assertThat(reporte.getEstadoActual()).isSameAs(cerrado);
        assertThat(reporte.getFechaCierre()).isNotNull();
        ArgumentCaptor<HistorialEstadoReporte> h = ArgumentCaptor.forClass(HistorialEstadoReporte.class);
        verify(historialRepo).save(h.capture());
        assertThat(h.getValue().getEstadoAnterior()).isSameAs(proceso);
        assertThat(h.getValue().getEstadoNuevo()).isSameAs(cerrado);
        assertThat(h.getValue().getComentario()).isEqualTo("Verificado en campo");
        verify(auditoria).registrar(eq("Reporte"), eq(10), eq(AuditoriaService.UPDATE), eq(7), anyMap());
    }

    @Test
    @DisplayName("Gerencia solo consulta: cualquier cambio de estado responde 403")
    void gerenciaNoCambia() {
        sesionComo("Gerencia");
        assertThatThrownBy(() -> service.cambiarEstado(10, new CambioEstadoRequest(4, "x")))
                .satisfies(e -> assertThat(estadoHttp(e)).isEqualTo(HttpStatus.FORBIDDEN));
    }
}
