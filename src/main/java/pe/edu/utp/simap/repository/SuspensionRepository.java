package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.Suspension;

import java.util.List;

public interface SuspensionRepository extends JpaRepository<Suspension, Integer> {
    List<Suspension> findAllByOrderByFechaInicioDesc();
    List<Suspension> findByActivoTrueOrderByFechaInicioDesc();
    List<Suspension> findByReporteIdOrderByFechaInicioDesc(Integer idReporte);
    long countByActivoTrue();
}
