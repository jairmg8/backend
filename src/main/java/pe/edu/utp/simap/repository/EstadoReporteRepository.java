package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.EstadoReporte;

import java.util.List;
import java.util.Optional;

public interface EstadoReporteRepository extends JpaRepository<EstadoReporte, Integer> {
    Optional<EstadoReporte> findByNombre(String nombre);
    List<EstadoReporte> findAllByOrderByOrdenAsc();
}
