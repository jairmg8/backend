package pe.edu.utp.simap.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "TipoReporte")
@Getter @Setter @NoArgsConstructor
public class TipoReporte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "IdTipoReporte")
    private Integer id;

    /** MALA_PRACTICA, INCIDENTE, FALLA_EQUIPO */
    @Column(name = "Nombre", nullable = false, length = 50)
    private String nombre;
}
