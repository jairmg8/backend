package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.HistorialEstadoReporte;

import java.util.List;

public interface HistorialEstadoReporteRepository extends JpaRepository<HistorialEstadoReporte, Integer> {
    List<HistorialEstadoReporte> findByReporteIdOrderByFechaCambioAsc(Integer idReporte);
}
