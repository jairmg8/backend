package pe.edu.utp.simap.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.edu.utp.simap.entity.Reporte;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReporteRepository extends JpaRepository<Reporte, Integer>, JpaSpecificationExecutor<Reporte> {

    Optional<Reporte> findByCodigoSeguimiento(String codigoSeguimiento);

    boolean existsByCodigoSeguimiento(String codigoSeguimiento);

    Page<Reporte> findByUsuarioReportaIdOrderByFechaReporteDesc(Integer idUsuario, Pageable pageable);

    /* ---------- Consultas para el dashboard (RF12) ---------- */

    @Query("""
           select r.estadoActual.nombre, count(r) from Reporte r
           where r.fechaReporte >= :desde and r.fechaReporte < :hasta
           group by r.estadoActual.nombre, r.estadoActual.orden
           order by r.estadoActual.orden
           """)
    List<Object[]> contarPorEstado(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
           select r.tipo.nombre, count(r) from Reporte r
           where r.fechaReporte >= :desde and r.fechaReporte < :hasta
           group by r.tipo.nombre
           order by count(r) desc
           """)
    List<Object[]> contarPorTipo(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
           select r.zona.nombre, count(r) from Reporte r
           where r.fechaReporte >= :desde and r.fechaReporte < :hasta
           group by r.zona.nombre
           order by count(r) desc
           """)
    List<Object[]> contarPorZona(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    /** RF13: reincidencias por empresa involucrada. */
    @Query("""
           select e.id, e.razonSocial, count(r) from Reporte r join r.empresaInvolucrada e
           where r.fechaReporte >= :desde and r.fechaReporte < :hasta
           group by e.id, e.razonSocial
           order by count(r) desc
           """)
    List<Object[]> contarPorEmpresa(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);

    @Query("""
           select r.fechaReporte, r.fechaCierre from Reporte r
           where r.fechaReporte >= :desde and r.fechaReporte < :hasta
           """)
    List<Object[]> fechasEnRango(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
