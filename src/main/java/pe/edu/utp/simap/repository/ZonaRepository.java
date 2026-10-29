package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.Zona;

import java.util.List;
import java.util.Optional;

public interface ZonaRepository extends JpaRepository<Zona, Integer> {
    Optional<Zona> findByCodigoQRAndActivoTrue(String codigoQR);
    boolean existsByCodigoQR(String codigoQR);
    boolean existsByCodigoQRAndIdNot(String codigoQR, Integer id);
    List<Zona> findByActivoTrueOrderByNombreAsc();
    List<Zona> findAllByOrderByNombreAsc();
}
