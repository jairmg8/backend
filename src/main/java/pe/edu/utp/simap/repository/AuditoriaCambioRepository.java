package pe.edu.utp.simap.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.AuditoriaCambio;

public interface AuditoriaCambioRepository extends JpaRepository<AuditoriaCambio, Long> {
    Page<AuditoriaCambio> findAllByOrderByFechaHoraDesc(Pageable pageable);
    Page<AuditoriaCambio> findByNombreTablaOrderByFechaHoraDesc(String nombreTabla, Pageable pageable);
}
