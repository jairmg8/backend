package pe.edu.utp.simap.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pe.edu.utp.simap.entity.Empresa;

import java.util.List;

public interface EmpresaRepository extends JpaRepository<Empresa, Integer> {
    List<Empresa> findByActivoTrueOrderByRazonSocialAsc();
    List<Empresa> findAllByOrderByRazonSocialAsc();
    boolean existsByRuc(String ruc);
    boolean existsByRucAndIdNot(String ruc, Integer id);
}
