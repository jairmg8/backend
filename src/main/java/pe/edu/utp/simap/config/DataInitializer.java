package pe.edu.utp.simap.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.utp.simap.entity.Usuario;
import pe.edu.utp.simap.repository.RolRepository;
import pe.edu.utp.simap.repository.UsuarioRepository;

/**
 * Crea el usuario Administrador inicial si aun no existe ningun Administrador
 * (el script bd.sql solo carga catalogos).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final UsuarioRepository usuarioRepo;
    private final RolRepository rolRepo;
    private final PasswordEncoder passwordEncoder;
    private final SimapProperties props;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepo.existsByRolNombre("Administrador")
                || usuarioRepo.existsByEmailIgnoreCase(props.adminInicial().email())) {
            return;
        }
        var rol = rolRepo.findByNombre("Administrador").orElse(null);
        if (rol == null) {
            log.warn("No existe el rol 'Administrador'. Ejecute database/01_schema.sql antes de iniciar.");
            return;
        }
        Usuario admin = new Usuario();
        admin.setRol(rol);
        admin.setNombres("Administrador");
        admin.setApellidos("SIMAP");
        admin.setEmail(props.adminInicial().email());
        admin.setPasswordHash(passwordEncoder.encode(props.adminInicial().password()));
        admin.setActivo(true);
        usuarioRepo.save(admin);
        log.info("Usuario administrador inicial creado: {} (cambie la contrasena)", admin.getEmail());
    }
}
