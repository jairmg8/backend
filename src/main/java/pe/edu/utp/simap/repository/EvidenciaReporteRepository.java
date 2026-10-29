package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.EvidenciaReporte;

import java.util.List;

public interface EvidenciaReporteRepository extends JpaRepository<EvidenciaReporte, Integer> {
    List<EvidenciaReporte> findByReporteIdOrderByFechaCargaAsc(Integer idReporte);
    long countByReporteIdAndTipoArchivo(Integer idReporte, String tipoArchivo);
}
