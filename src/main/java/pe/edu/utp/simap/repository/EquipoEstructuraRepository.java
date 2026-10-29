package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.EquipoEstructura;

import java.util.List;

public interface EquipoEstructuraRepository extends JpaRepository<EquipoEstructura, Integer> {
    List<EquipoEstructura> findByZonaIdOrderByNombreAsc(Integer idZona);
    List<EquipoEstructura> findAllByOrderByNombreAsc();
}
