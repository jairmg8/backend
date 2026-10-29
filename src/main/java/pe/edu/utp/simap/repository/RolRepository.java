package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.Rol;

import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Integer> {
    Optional<Rol> findByNombre(String nombre);
}
