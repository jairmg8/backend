package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import pe.edu.utp.simap.entity.Multa;

import java.math.BigDecimal;
import java.util.List;

public interface MultaRepository extends JpaRepository<Multa, Integer> {
    List<Multa> findAllByOrderByFechaEmisionDesc();
    List<Multa> findByEstadoOrderByFechaEmisionDesc(String estado);
    List<Multa> findByEmpresaIdOrderByFechaEmisionDesc(Integer idEmpresa);
    List<Multa> findByReporteIdOrderByFechaEmisionDesc(Integer idReporte);

    @Query("select coalesce(sum(m.monto), 0) from Multa m where m.estado = 'PENDIENTE'")
    BigDecimal totalPendiente();

    long countByEstado(String estado);
}
