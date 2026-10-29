package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Integer id);
    List<Usuario> findAllByOrderByApellidosAsc();
    boolean existsByRolNombre(String nombreRol);
}
