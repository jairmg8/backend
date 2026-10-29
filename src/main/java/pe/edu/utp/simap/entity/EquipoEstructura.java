package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.edu.utp.simap.util.Fechas;

import java.time.LocalDateTime;

@Entity
@Table(name = "EquipoEstructura")
@Getter @Setter @NoArgsConstructor
public class EquipoEstructura {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdEquipo")
    private Integer id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "IdZona", nullable = false)
    private Zona zona;

    @Column(name = "Nombre", nullable = false, length = 150)
    private String nombre;

    /** EQUIPO, ESTRUCTURA */
    @Column(name = "Tipo", nullable = false, length = 50)
    private String tipo;

    /** OPERATIVO, EN_MANTENIMIENTO, FUERA_DE_SERVICIO */
    @Column(name = "EstadoActual", nullable = false, length = 30)
    private String estadoActual = "OPERATIVO";

    @Column(name = "FechaRegistro", nullable = false, updatable = false)
    private LocalDateTime fechaRegistro;

    @PrePersist
    void prePersist() {
        if (fechaRegistro == null) fechaRegistro = Fechas.ahoraUtc();
        if (estadoActual == null) estadoActual = "OPERATIVO";
    }
}
